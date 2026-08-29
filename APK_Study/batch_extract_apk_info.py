#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Batch extract APK metadata and call graph

Walk all APKs under data/downloaded_apks; for each APK:
1. Extract basic info (package name, AndroidManifest.xml, backup rules, etc.)
2. Extract call graph (timeout 600s)
3. Log elapsed time per step

Results under results/<apk_name_without_ext>/ (APK basename without .apk)
Main log: extraction_log.txt
"""



import os
import sys
import signal
import subprocess
import time
import threading
from pathlib import Path
from datetime import datetime
from contextlib import contextmanager
from typing import Tuple
from concurrent.futures import ThreadPoolExecutor, as_completed


# Add script dir to path for local imports
script_dir = Path(__file__).parent
sys.path.insert(0, str(script_dir))

from get_apk_info import get_package_name, get_Android_Manifest, extract_rules_from_apk, get_target_sdk_version


class Logger:
    """Logger: file only unless print_to_console."""
    def __init__(self, log_file_path, lock=None, print_to_console=False):
        self.log_file_path = log_file_path
        self.log_file = open(log_file_path, 'w', encoding='utf-8')
        self.start_time = datetime.now()
        self.lock = lock  # Lock for multithreaded logging
        self.print_to_console = print_to_console  # Mirror to console if True
        self.log(f"=== Batch extract start: {self.start_time.strftime('%Y-%m-%d %H:%M:%S')} ===\n")
    
    def log(self, message, end='\n'):
        """Append log line (file; optionally console)."""
        timestamp = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
        log_message = f"[{timestamp}] {message}{end}"
        
        # Serialize writes when lock is set
        if self.lock:
            with self.lock:
                if self.print_to_console:
                    print(log_message, end='')
                self.log_file.write(log_message)
                self.log_file.flush()
        else:
            if self.print_to_console:
                print(log_message, end='')
            self.log_file.write(log_message)
            self.log_file.flush()
    
    def close(self):
        """Close log file."""
        end_time = datetime.now()
        total_time = (end_time - self.start_time).total_seconds()
        self.log(f"\n=== Batch extract end: {end_time.strftime('%Y-%m-%d %H:%M:%S')} ===")
        self.log(f"Total elapsed: {self.format_time(total_time)}")
        self.log_file.close()
    
    @staticmethod
    def format_time(seconds):
        """Format seconds as human-readable duration."""
        if seconds < 60:
            return f"{seconds:.3f}s"
        elif seconds < 3600:
            minutes = int(seconds // 60)
            secs = seconds % 60
            return f"{minutes}m {secs:.3f}s"
        else:
            hours = int(seconds // 3600)
            minutes = int((seconds % 3600) // 60)
            secs = seconds % 60
            return f"{hours}h {minutes}m {secs:.3f}s"


@contextmanager
def timer(step_name, logger):
    """Context manager: log step elapsed time."""
    start_time = time.time()
    try:
        yield
    finally:
        elapsed_time = time.time() - start_time
        logger.log(f"    [{step_name}] elapsed: {logger.format_time(elapsed_time)}")


def extract_apk_basic_info(apk_path: str, output_dir: str, logger: 'Logger') -> Tuple[str, str]:
    """
    Extract basic APK metadata.

    Args:
        apk_path: str - Path to APK
        output_dir: str - Output root
        logger: Logger - Logger
        
    Returns:
        tuple[str, str] - (package_name, package_dir)
    """
    try:
        with timer("extract_basic_info", logger):
            # Package name
            package_name = get_package_name(apk_path)
            if not package_name:
                raise RuntimeError(f"Could not read package name from APK: {apk_path}")
            
            # Folder name = APK basename without .apk
            apk_basename = os.path.basename(apk_path)
            apk_name_without_ext = os.path.splitext(apk_basename)[0]
            package_dir = os.path.join(output_dir, apk_name_without_ext)
            os.makedirs(package_dir, exist_ok=True)
            
            # Write package_name.txt
            package_name_file = os.path.join(package_dir, 'package_name.txt')
            with open(package_name_file, 'w', encoding='utf-8') as f:
                f.write(package_name)
            
            # Write targetSDKversion.txt
            target_sdk = get_target_sdk_version(apk_path)
            target_sdk_file = os.path.join(package_dir, 'targetSDKversion.txt')
            with open(target_sdk_file, 'w', encoding='utf-8') as f:
                f.write(str(target_sdk) if target_sdk is not None else '')
            
            # Extract AndroidManifest.xml
            manifest_path = os.path.join(package_dir, 'AndroidManifest.xml')
            get_Android_Manifest(apk_path, manifest_path)
            
            # Extract backup rules
            extract_rules_from_apk(apk_path, package_dir)
            
            return package_name, package_dir
            
    except Exception as e:
        logger.log(f"    ERROR: basic info extraction failed - {str(e)}")
        raise


def extract_call_graph(apk_path: str, package_dir: str, android_sdk_path: str, logger: Logger, timeout: int = 600) -> str:
    """
    Extract call graph.

    Args:
        apk_path: str - Path to APK
        package_dir: str - Per-APK result directory
        android_sdk_path: str - Android SDK root
        logger: Logger - Logger
        timeout: int - Timeout in seconds (default 600)
        
    Returns:
        str - Path to call_graph.csv, or None on failure
    """
    # extract_callgraph.sh lives next to this script
    script_dir = Path(__file__).parent
    extract_script = Path(__file__).resolve().parent / 'extract_callgraph.sh'

    
    if not extract_script.exists():
        logger.log(f"    WARN: extract_callgraph.sh not found: {extract_script}")
        return None
    
    os.chmod(extract_script, 0o755)
    call_graph_path = os.path.join(package_dir, 'call_graph.csv')
    
    env = os.environ.copy()
    if android_sdk_path:
        env['ANDROID_SDK'] = android_sdk_path
    
    # JVM opts to reduce C2 compiler crashes
    env['JAVA_OPTS'] = "-Xms2g -Xmx8g -XX:+UseG1GC -XX:MaxGCPauseMillis=500 -XX:TieredStopAtLevel=1"
    
    try:
        with timer(f"extract_call_graph (timeout {timeout}s)", logger):
            # Log command
            extract_script_abs = str(extract_script.resolve())
            logger.log(f"    CMD: {extract_script_abs} {apk_path} {call_graph_path}")
            logger.log(f"    CWD: {script_dir}")
            logger.log(f"    Android SDK: {android_sdk_path}")
            
            # Popen + process group kill on timeout (Java children)
            run_kw = dict(
                cwd=str(script_dir),
                env=env,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
            )
            if sys.platform != 'win32':
                run_kw['start_new_session'] = True
            
            proc = subprocess.Popen(
                [extract_script_abs, apk_path, call_graph_path],
                **run_kw
            )
            try:
                stdout, stderr = proc.communicate(timeout=timeout)
            except subprocess.TimeoutExpired:
                # Timeout: kill process group
                logger.log(f"    WARN: call graph timed out ({timeout}s), killing process group...")
                try:
                    if sys.platform != 'win32':
                        os.killpg(os.getpgid(proc.pid), signal.SIGKILL)
                    else:
                        proc.kill()
                except (ProcessLookupError, OSError):
                    pass
                proc.wait()
                # Marker file on timeout
                timeout_marker = os.path.join(package_dir, 'timeout.txt')
                with open(timeout_marker, 'w', encoding='utf-8'):
                    pass
                logger.log(f"    WARN: call graph timed out ({timeout}s), terminated")
                return None
            
            # Log stdout/stderr regardless of exit code
            logger.log(f"    exit code: {proc.returncode}")
            if stdout:
                logger.log(f"    stdout:")
                for line in stdout.split('\n'):
                    logger.log(f"      {line}")
            if stderr:
                logger.log(f"    stderr:")
                for line in stderr.split('\n'):
                    logger.log(f"      {line}")
            
            if proc.returncode != 0:
                logger.log(f"    WARN: call graph failed (exit {proc.returncode})")
                return None
            
            if not os.path.exists(call_graph_path):
                logger.log(f"    WARN: call_graph.csv not created: {call_graph_path}")
                return None
            
            return call_graph_path
            
    except subprocess.TimeoutExpired:
        # On timeout: create empty timeout.txt marker in result dir
        timeout_marker = os.path.join(package_dir, 'timeout.txt')
        try:
            with open(timeout_marker, 'w', encoding='utf-8'):
                pass
        except OSError:
            pass
        logger.log(f"    WARN: call graph timed out ({timeout}s), terminated")
        return None
    except Exception as e:
        logger.log(f"    ERROR: call graph exception - {str(e)}")
        return None


def process_single_apk(apk_path: str, output_dir: str, android_sdk_path: str, main_logger: Logger, timeout: int = 600) -> str:
    """
    Process one APK.

    Args:
        apk_path: str - Path to APK
        output_dir: str - Output root
        android_sdk_path: str - Android SDK root
        main_logger: Logger - Main batch logger
        timeout: int - Call graph timeout (seconds)
        
    Returns:
        str - Status: success | partial_success_call_graph | failed
    """
    apk_name = os.path.basename(apk_path)
    apk_start_time = time.time()
    package_name = None
    package_dir = None
    status = "unknown"
    apk_logger = None
    
    try:
        # Step 1: basic info (per-APK log path known after makedirs)
        main_logger.log(f"\nAPK: {apk_name}")
        main_logger.log("-" * 80)
        
        # Ensure result dir exists early
        apk_basename = os.path.basename(apk_path)
        apk_name_without_ext = os.path.splitext(apk_basename)[0]
        package_dir = os.path.join(output_dir, apk_name_without_ext)
        os.makedirs(package_dir, exist_ok=True)
        
        # Per-APK extraction_log.txt
        apk_log_file = os.path.join(package_dir, 'extraction_log.txt')
        apk_logger = Logger(apk_log_file)
        apk_logger.log(f"APK file: {apk_name}")
        apk_logger.log(f"Start: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
        apk_logger.log("=" * 80)
        
        try:
            # Extract basic info
            # Log via main_logger
            package_name, package_dir = extract_apk_basic_info(apk_path, output_dir, main_logger)
            main_logger.log(f"    package: {package_name}")
            main_logger.log(f"    dir: {package_dir}")
            
            # Mirror to apk log
            apk_logger.log(f"package: {package_name}")
            
        except Exception as e:
            error_msg = str(e)
            import traceback
            error_detail = traceback.format_exc()
            main_logger.log(f"    ✗ step1 failed: {error_msg}")
            apk_logger.log(f"  [step1] basic info extraction failed")
            apk_logger.log(f"    error: {error_msg}")
            apk_logger.log(f"    traceback: {error_detail}")
            apk_elapsed_time = time.time() - apk_start_time
            apk_logger.log("=" * 80)
            apk_logger.log(f"status: failed")
            apk_logger.log(f"elapsed: {apk_logger.format_time(apk_elapsed_time)}")
            apk_logger.log(f"end: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
            apk_logger.close()
            main_logger.log(f"  [elapsed] {main_logger.format_time(apk_elapsed_time)}")
            main_logger.log(f"  ✗ failed: {apk_name}")
            main_logger.log(f"    error: {error_msg}")
            main_logger.log(f"    log: {apk_log_file}")
            return "failed"
        
        # Step 2: call graph
        apk_logger.log("  [step1] basic info...")
        apk_logger.log(f"    package: {package_name}")
        apk_logger.log(f"    dir: {package_dir}")
        apk_logger.log("  [step2] call graph...")
        
        call_graph_path = extract_call_graph(apk_path, package_dir, android_sdk_path, apk_logger, timeout)
        
        # Check call_graph.csv
        call_graph_file = os.path.join(package_dir, 'call_graph.csv')
        if call_graph_path and os.path.exists(call_graph_file):
            apk_logger.log(f"    call graph: {call_graph_path}")
            status = "success"
            main_logger.log(f"    ✓ call graph OK")
        else:
            apk_logger.log("    call graph failed or timed out")
            status = "partial_success_call_graph"
            main_logger.log(f"    ✗ call graph failed")
            
            # On call graph failure, delete source APK
            try:
                if os.path.exists(apk_path):
                    os.remove(apk_path)
                    apk_logger.log(f"    removed APK: {apk_path}")
                    main_logger.log(f"    removed APK: {apk_path}")
                else:
                    apk_logger.log(f"    WARN: APK missing, cannot delete: {apk_path}")
            except Exception as e:
                apk_logger.log(f"    ERROR: delete APK failed - {str(e)}")
                main_logger.log(f"    ERROR: delete APK failed - {str(e)}")
        
        # Total time
        apk_elapsed_time = time.time() - apk_start_time
        apk_logger.log("=" * 80)
        apk_logger.log(f"status: {status}")
        apk_logger.log(f"elapsed: {apk_logger.format_time(apk_elapsed_time)}")
        apk_logger.log(f"end: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
        
        main_logger.log(f"  [elapsed] {main_logger.format_time(apk_elapsed_time)}")
        main_logger.log(f"  ✓ {status}: {apk_name}")
        main_logger.log(f"    log: {apk_log_file}")
        
        return status
        
    except Exception as e:
        apk_elapsed_time = time.time() - apk_start_time
        if apk_logger:
            apk_logger.log("=" * 80)
            apk_logger.log(f"status: failed")
            apk_logger.log(f"error: {str(e)}")
            import traceback
            apk_logger.log(f"traceback: {traceback.format_exc()}")
            apk_logger.log(f"elapsed: {apk_logger.format_time(apk_elapsed_time)}")
            apk_logger.log(f"end: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
            apk_logger.close()
        
        main_logger.log(f"  [elapsed] {main_logger.format_time(apk_elapsed_time)}")
        main_logger.log(f"  ✗ failed: {apk_name}")
        main_logger.log(f"    error: {str(e)}")
        return "failed"
    finally:
        # Close per-APK log
        if apk_logger:
            apk_logger.close()


def main():
    """CLI entry."""
    import argparse
    
    # CLI
    parser = argparse.ArgumentParser(description='Batch extract APK metadata and call graph')
    parser.add_argument('--single', type=str, help='Process a single APK path')
    parser.add_argument('--threads', type=int, default=1, help='Parallel worker threads (default 1)')
    args = parser.parse_args()
    
    # Paths
    script_dir = Path(__file__).parent
    project_root = script_dir.parent
    # APK dir: data/downloaded_apks under repo
    apk_dir = Path(__file__).resolve().parent / 'data/downloaded_apks'




    # Debug print
    print(apk_dir)

    # Exists check
    if not apk_dir.exists():
        print(f"ERROR: APK dir missing: {apk_dir}")
        sys.exit(1)
    output_dir = script_dir / 'results'
    log_file = script_dir / 'extraction_log.txt'
    
    # ANDROID_SDK env or ./platforms
    android_sdk_path = os.environ.get('ANDROID_SDK', str(script_dir / 'platforms'))
    
    # Call graph timeout (s)
    call_graph_timeout = 600
    
    # Exists check
    if not apk_dir.exists():
        print(f"ERROR: APK dir missing: {apk_dir}")
        sys.exit(1)
    
    # Create output directory
    output_dir.mkdir(parents=True, exist_ok=True)
    
    # Main logger
    logger = Logger(log_file)
    try:
        logger.log(f"APK dir: {apk_dir}")
        logger.log(f"output: {output_dir}")
        logger.log(f"Android SDK: {android_sdk_path}")
        logger.log(f"call graph timeout: {call_graph_timeout}s")
        logger.log("=" * 80)
        
        # --single: one APK
        if args.single:
            single_apk = Path(args.single)
            if not single_apk.exists():
                print(f"ERROR: APK not found: {single_apk}")
                logger.log(f"ERROR: APK not found: {single_apk}")
                sys.exit(1)
            apk_files = [single_apk]
            logger.log(f"single mode: {single_apk}")
            print(f"single mode: {single_apk}")
        else:
            # Glob *.apk
            apk_files = sorted([f for f in apk_dir.glob('*.apk')])
        
        if not apk_files:
            logger.log("no APK files")
            return
        
        logger.log(f"found {len(apk_files)} APK(s)")
        
        # Thread count
        num_threads = 1 if args.single else args.threads
        if num_threads > 1:
            logger.log(f"threads: {num_threads}")
            print(f"threads: {num_threads}")
        else:
            logger.log("sequential (1 thread)")
        logger.log("=" * 80)
        
        # Stats
        class Stats:
            def __init__(self):
                self.success_count = 0
                self.partial_success_count = 0
                self.failed_count = 0
                self.completed_count = 0
                self.lock = threading.Lock()
        
        stats = Stats()
        
        # Skip if already done or timed out before
        apk_files_to_process = []
        skipped_count = 0
        
        for apk_path in apk_files:
            apk_basename = os.path.basename(apk_path)
            apk_name_without_ext = os.path.splitext(apk_basename)[0]
            result_subdir = output_dir / apk_name_without_ext
            call_graph_file = result_subdir / 'call_graph.csv'
            timeout_file = result_subdir / 'timeout.txt'
            extraction_log_file = result_subdir / 'extraction_log.txt'
            if call_graph_file.exists():
                # Done
                skipped_count += 1
                logger.log(f"skip (has call_graph): {apk_basename} -> {result_subdir}")
                print(f"skip: {apk_basename} (has call_graph.csv)")
            elif timeout_file.exists():
                # skip prior timeout
                skipped_count += 1
                logger.log(f"skip (timeout marker): {apk_basename} -> {result_subdir}")
                print(f"skip: {apk_basename} (timeout.txt)")
            elif extraction_log_file.exists():
                # Prior run failed; skip
                skipped_count += 1
                logger.log(f"skip (incomplete prior run): {apk_basename} -> {result_subdir}")
                print(f"skip: {apk_basename} (incomplete)")
            else:
                # queue
                apk_files_to_process.append(apk_path)
        
        if skipped_count > 0:
            logger.log(f"skipped {skipped_count} APK(s)")
            print(f"skipped {skipped_count} APK(s)")
        
        if not apk_files_to_process:
            logger.log("nothing to do")
            print("nothing to do")
            return
        
        logger.log(f"to process: {len(apk_files_to_process)} APK(s)")
        print(f"to process: {len(apk_files_to_process)} APK(s)")
        
        # Lock main logger
        if num_threads > 1:
            logger.lock = threading.Lock()
        
        # Worker wrapper
        def process_apk_wrapper(apk_path):
            """Thread worker."""
            apk_name = os.path.basename(apk_path)
            try:
                status = process_single_apk(
                    str(apk_path), 
                    str(output_dir), 
                    android_sdk_path, 
                    logger, 
                    call_graph_timeout
                )
                
                # Update stats
                with stats.lock:
                    stats.completed_count += 1
                    if status == "success":
                        stats.success_count += 1
                    elif status == "partial_success_call_graph":
                        stats.partial_success_count += 1
                    else:
                        stats.failed_count += 1
                    current_count = stats.completed_count
                
                # Log progress
                logger.log(f"\n[{current_count}/{len(apk_files_to_process)}] {apk_name} - {status}")
                # Console progress
                print(f"[{current_count}/{len(apk_files_to_process)}] {apk_name} - {status}")
                
                return apk_name, status, None
                
            except Exception as e:
                # Update stats
                with stats.lock:
                    stats.completed_count += 1
                    stats.failed_count += 1
                    current_count = stats.completed_count
                
                # Log exception (thread-safe)
                logger.log(f"\n[{current_count}/{len(apk_files_to_process)}] {apk_name} - error: {str(e)}")
                # Console progress
                print(f"[{current_count}/{len(apk_files_to_process)}] {apk_name} - error: {str(e)}")
                
                return apk_name, "error", str(e)
        
        # Run pool or sequential
        if num_threads > 1:
            # Thread pool
            with ThreadPoolExecutor(max_workers=num_threads) as executor:
                # Submit
                future_to_apk = {
                    executor.submit(process_apk_wrapper, apk_path): apk_path 
                    for apk_path in apk_files_to_process
                }
                
                # Drain futures
                for future in as_completed(future_to_apk):
                    try:
                        future.result()  # propagate
                    except Exception as e:
                        # handled in wrapper
                        pass
        else:
            # Sequential
            for idx, apk_path in enumerate(apk_files_to_process, 1):
                process_apk_wrapper(apk_path)
        
        # Summary
        logger.log("\n" + "=" * 80)
        logger.log("batch complete")
        logger.log("=" * 80)
        logger.log(f"total APKs: {len(apk_files)} (skipped prior: {skipped_count})")
        logger.log(f"success: {stats.success_count} (basic + call graph)")
        logger.log(f"partial (call graph failed): {stats.partial_success_count}")
        logger.log(f"failed (basic info): {stats.failed_count}")
        logger.log(f"\nresults: {output_dir}")
        logger.log(f"main log: {log_file}")
        
        # Console summary
        print("\n" + "=" * 80)
        print("batch complete")
        print("=" * 80)
        print(f"total APKs: {len(apk_files)} (skipped: {skipped_count})")
        print(f"success: {stats.success_count}")
        print(f"partial: {stats.partial_success_count}")
        print(f"failed: {stats.failed_count}")
        print(f"\nresults: {output_dir}")
        print(f"log: {log_file}")
    finally:
        # Close main log
        logger.close()


if __name__ == '__main__':
    main()


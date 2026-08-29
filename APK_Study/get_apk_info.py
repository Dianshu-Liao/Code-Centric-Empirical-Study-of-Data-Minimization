import subprocess
import re
from pathlib import Path
import os
import sys
import zipfile
import glob

from androguard.core.bytecodes.axml import AXMLPrinter
import xml.etree.ElementTree as ET


def find_aapt_path():
    """
    Resolve path to aapt
    
    Precedence:
    1. AAPT_PATH env var
    2. build-tools/<version>/aapt next to this script
    3. aapt on PATH
    
    Returns:
        str - Full path to aapt
    """
    # 1. Env var
    aapt_path = os.environ.get('AAPT_PATH')
    if aapt_path and Path(aapt_path).exists():
        return aapt_path
    
    # 2. build-tools under script dir
    script_dir = Path(__file__).parent
    build_tools_dir = script_dir / 'build-tools'
    
    if build_tools_dir.exists():
        # All aapt under build-tools/*
        aapt_candidates = list(build_tools_dir.glob('*/aapt'))
        if aapt_candidates:
            # Prefer highest version
            aapt_candidates.sort(reverse=True)
            aapt_path = str(aapt_candidates[0])
            if os.access(aapt_path, os.X_OK):
                return aapt_path
    
    # 3. PATH
    result = subprocess.run(['which', 'aapt'], capture_output=True, text=True)
    if result.returncode == 0:
        aapt_path = result.stdout.strip()
        if aapt_path:
            return aapt_path
    
    # Else None
    return None

def get_target_sdk_version(apk_path: str) -> int:

    apk_path = Path(apk_path)
    if not apk_path.exists():
        raise FileNotFoundError(f"APK not found: {apk_path}")
    
    # Resolve aapt
    aapt_path = find_aapt_path()
    if not aapt_path:
        raise RuntimeError("aapt not found. Set AAPT_PATH, place build-tools/<ver>/aapt beside this script, or install aapt on PATH.")
    
    # Run aapt
    cmd = [aapt_path, 'dump', 'badging', str(apk_path)]
    result = subprocess.run(cmd, capture_output=True, text=True)
    
    if result.returncode != 0:
        raise RuntimeError(f"aapt failed: {result.stderr}")
    
    # Parse targetSdkVersion
    grep_result = subprocess.run(['grep', 'targetSdkVersion'], 
                                input=result.stdout, 
                                capture_output=True, 
                                text=True)
    
    if grep_result.returncode != 0:
        # Fallback: search stdout
        match = re.search(r"targetSdkVersion:'(\d+)'", result.stdout)
        if match:
            return int(match.group(1))
        return None
    
    # Parse match
    match = re.search(r"targetSdkVersion:'(\d+)'", grep_result.stdout)
    if match:
        return int(match.group(1))
    
    return None


def get_package_name(apk_path: str) -> str:
    apk_path = Path(apk_path)
    if not apk_path.exists():
        raise FileNotFoundError(f"APK not found: {apk_path}")
    
    # Resolve aapt
    aapt_path = find_aapt_path()
    if not aapt_path:
        raise RuntimeError("aapt not found. Set AAPT_PATH, place build-tools/<ver>/aapt beside this script, or install aapt on PATH.")
    
    cmd = [aapt_path, 'dump', 'badging', str(apk_path)]
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        raise RuntimeError(f"aapt failed: {result.stderr}")
    
    # package: name='...'
    match = re.search(r"package: name='([^']+)'", result.stdout)
    if match:
        return match.group(1)
    return None

def get_Android_Manifest(apk_path: str, output_path: str = None) -> str:
    """
    Extract AndroidManifest.xml as XML via apktool.
    
    Args:
        apk_path: path to APK
        output_path: optional save path; if None return content only
        
    Returns:
        Manifest XML string
        
    Raises:
        FileNotFoundError: APK missing
        RuntimeError: apktool failed
    """
    import tempfile
    import shutil
    
    apk_path = Path(apk_path)
    if not apk_path.exists():
        raise FileNotFoundError(f"APK not found: {apk_path}")
    
    # Temp dir for apktool
    temp_dir = tempfile.mkdtemp(prefix='apktool_manifest_')
    
    try:
        # apktool decode -f
        cmd = ['apktool', 'd', str(apk_path), '-o', temp_dir, '-f']
        result = subprocess.run(cmd, capture_output=True, text=True)
        
        if result.returncode != 0:
            raise RuntimeError(f"apktool failed: {result.stderr}")
        
        # Read decoded manifest
        manifest_path = Path(temp_dir) / 'AndroidManifest.xml'
        if not manifest_path.exists():
            raise FileNotFoundError("AndroidManifest.xml missing after decode")
        
        # Read content
        manifest_content = manifest_path.read_text(encoding='utf-8')
        
        # Optional save
        if output_path is not None:
            output_path = Path(output_path)
            # mkdir -p
            output_path.parent.mkdir(parents=True, exist_ok=True)
            # Write
            output_path.write_text(manifest_content, encoding='utf-8')
        
        return manifest_content
        
    finally:
        # Cleanup temp
        shutil.rmtree(temp_dir, ignore_errors=True)


def extract_rules_from_apk(apk_path: str, out_dir: str = "extracted_rules"):
    """
    Given an APK:
    - Walk all .xml entries (including AAPT2-renamed res/??.xml)
    - Parse binary AXML with Androguard
    - Find roots full-backup-content / data-extraction-rules
    - Save decoded XML (*.xml)
    """
    apk_basename = os.path.basename(apk_path)
    apk_id = os.path.splitext(apk_basename)[0]

    if not os.path.isfile(apk_path):
        print(f"[!] APK not found: {apk_path}")
        return

    os.makedirs(out_dir, exist_ok=True)

    print(f"===> Processing {apk_path}")

    with zipfile.ZipFile(apk_path, "r") as z:
        # All .xml resources
        xml_files = [name for name in z.namelist() if name.lower().endswith(".xml")]

        found_backup = False
        found_data_extraction = False

        for name in xml_files:
            try:
                data = z.read(name)
            except KeyError:
                continue

            # Try Androguard AXML parser
            # Binary AXML magic
            is_axml_binary = False
            if len(data) >= 8:
                # Typical AXML header
                if data[:2] == b'\x03\x00' or (data[0] == 0x03 and data[1] == 0x00):
                    is_axml_binary = True
            
            xml_str = None
            if is_axml_binary:
                # Try Androguard AXML parser
                try:
                    # Suppress AXMLPrinter stderr
                    import io
                    import contextlib
                    with contextlib.redirect_stderr(io.StringIO()):
                        axml = AXMLPrinter(data)
                        xml_bytes = axml.get_xml()  # bytes
                        try:
                            xml_str = xml_bytes.decode("utf-8", errors="replace")
                        except Exception:
                            # Fallback latin-1
                            xml_str = xml_bytes.decode("latin-1", errors="replace")
                except Exception:
                    # Treat as text XML
                    is_axml_binary = False
            
            if not is_axml_binary or xml_str is None:
                # Plain text XML
                try:
                    xml_str = data.decode("utf-8", errors="replace")
                except Exception:
                    continue

            # Parse root tag
            try:
                root = ET.fromstring(xml_str)
            except Exception:
                # Namespaces may vary
                continue

            tag = root.tag
            # Strip NS from tag
            if "}" in tag:
                tag = tag.split("}", 1)[1]

            # Rule file kind
            if tag == "full-backup-content":
                # backup_rules
                found_backup = True
                base_out = os.path.join(out_dir, f"backup_rules")
                xml_path = base_out + ".xml"

                # Write decoded XML
                with open(xml_path, "w", encoding="utf-8") as f:
                    f.write(xml_str)

            elif tag == "data-extraction-rules":
                # data_extraction_rules
                found_data_extraction = True
                base_out = os.path.join(out_dir, f"data_extraction_rules")

                xml_path = base_out + ".xml"
                # Write decoded XML
                with open(xml_path, "w", encoding="utf-8") as f:
                    f.write(xml_str)

        if not (found_backup or found_data_extraction):
            print("  [-] No backup_rules or data_extraction_rules found.")

if __name__ == '__main__':
    _repo = Path(__file__).resolve().parent
    # Example: _repo / 'data/downloaded_apks' / 'example.apk'
    apk_path = str(_repo / 'data/downloaded_apks' / 'com.dimtion.shaarlier_33.apk')
    saved_dir = str(_repo / 'data/saved_data')
    package_name = get_package_name(apk_path)

    # create a directory for the package name, use '_' to replace '.'
    package_name_dir = package_name.replace('.', '_')
    package_name_dir = os.path.join(saved_dir, package_name_dir)
    os.makedirs(package_name_dir, exist_ok=True)

    target_sdk = get_target_sdk_version(apk_path)

    get_Android_Manifest(apk_path, package_name_dir+'/AndroidManifest.xml')

    extract_rules_from_apk(apk_path, package_name_dir)




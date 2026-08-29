import os
import re
import sys
import pandas as pd
import tqdm
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from utils import Utils

# Keep only APIs that truly encrypt data; exclude decryption. Matching is whole-token, case-insensitive.
HIGH_CONFIDENCE_ENCRYPTION_TOKENS = frozenset({
    "encrypt", "cipher", "crypto", "cipherinputstream", "cipheroutputstream",
    "encryptedfile", "encrypted", "aes", "rsa"
})
# Exclude: decrypt and d/de/decrypt/un-related tokens; keystore/key material; digest/sha/md5 hashing, etc.
# Any token containing d, de, decrypt, or un is excluded (encryption only, not decryption).
DECRYPT_INDICATOR_TOKENS = frozenset({"d", "de", "decrypt", "un"})

# Getter/setter/accessor-style tokens: names containing these are often reads, stores, conversions, or container ops, not real encrypt/decrypt APIs.
GETTER_SETTER_TOKENS = frozenset({
    "get", "set", "is", "has",           # common getters/setters
    "put", "to", "from", "with", "of",   # stores, conversions, builders, static factories
    "add", "remove", "clear", "contains", # container/collection ops
    'assert', 'read', 'save'
})

# Configuration-only, no actual crypto: names with these tokens often configure TLS/cipher suites, not encrypt/decrypt data (e.g. cipherSuites, tlsVersions).
CONFIG_ONLY_INDICATOR_TOKENS = frozenset({"suites", "versions", "spec"})

# Exclude names containing these: often wrappers/delegates/adapters, not real crypto APIs (e.g. AFKeystoreWrapper, CipherAdapter).
WRAPPER_INDICATOR_TOKENS = frozenset({
    "wrapper",
    "adapter",
    "delegate",
    "proxy",
    "holder",
    "decorator",
})

# Key format conversion only: convert key from one representation to another, not encrypt/decrypt data (e.g. JWKtoRSAPublicKey, parsePublicKey).
KEY_CONVERSION_INDICATOR_TOKENS = frozenset({"jwk", "parse"})

# Not encrypting payload data: create/generate/hash/sign/verify/delete/etc., exclude.
NOT_ENCRYPTING_DATA_TOKENS = frozenset({
    "create", "generate", "init", "initialize", "compute", "calculate",  # create Cipher/keys, compute params
    "verify", "sign",                                                     # verify, sign
    "sha1", "md5", "sha256", "sha384", "sha512", "encode",               # hashing, encoding
    "delete", "handle", "request", "should", "dummy", "process", "load", "store",  # delete/handle/request/stub/load/store keys
    "attack", "detection", "increment", "decrement", "split",             # detection, pointer maintenance, splitting
    'dec', 'module', 'decrypte', 'load'
})


def _split_camel_case(s: str):
    """Split camelCase / PascalCase into tokens for word-wise matching (avoids matching `if` inside `notification`)."""
    if not s:
        return []
    parts = re.findall(r"[A-Z]?[a-z]+|[A-Z]+(?=[A-Z][a-z]|\d|\W|$)|[0-9]+", s)
    return [p for p in parts if p]


def _tokens_from_method_name(method_name: str):
    """Split on `$`, then camelCase-split each segment."""
    tokens = []
    for segment in (method_name or "").replace("$", " ").split():
        tokens.extend(_split_camel_case(segment))
    return tokens


def analyze_encryption_related_apis_usage(results_dir, output_csv_path):
    all_sub_dirs = Utils.get_sub_directories(results_dir)
    all_encryption_related_apis_usage = []
    for sub_dir in tqdm.tqdm(all_sub_dirs):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue
        package_name = Utils.get_package_name(sub_dir)
        try:
            call_graph = pd.read_csv(os.path.join(sub_dir, 'call_graph.csv'), low_memory=False)
        except pd.errors.ParserError:
            continue  # Corrupt or truncated CSV; skip this APK
        except Exception:
            continue

        app_or_dummy = (
        call_graph['srcSignature'].str.startswith(package_name, na=False) |
        call_graph['srcSignature'].str.startswith('dummyMainClass.', na=False)
        )
        call_graph = call_graph[app_or_dummy]


        all_signatures = call_graph['tgtSignature'].unique()
        for signature in all_signatures:
            # Extract parameters from signature; edge cases:
            # 1. No '(' -> IndexError on split('(')[1]
            # 2. Generics like List<String> -> split on first ')' only gives wrong result
            params = _get_params_from_signature(signature)
            if params == '':
                continue
            method_name = get_method_name_from_signature(signature)
            tokens = _tokens_from_method_name(method_name.strip())
            # Collect only when method name contains a high-confidence encryption token
            if not _has_encryption_token(tokens):
                continue
            # Exclude getter/setter style: get/set/is/has are often accessors, not real crypto APIs
            if _has_getter_setter_token(tokens):
                continue
            # Exclude config-only: cipherSuites, tlsVersions, etc.
            if _has_config_only_indicator(tokens):
                continue
            # Exclude wrapper/adapter names
            if _has_wrapper_indicator(tokens):
                continue
            # Exclude key format conversion (JWK/parse), not payload encryption
            if _has_key_conversion_indicator(tokens):
                continue
            # No decryption: tokens with d, de, decrypt, un are excluded
            if _has_decrypt_indicator(tokens):
                continue
            # Exclude non-payload-encryption: create/generate/init, hash/sign/verify, delete/handle/load/store, etc.
            if _has_not_encrypting_data_indicator(tokens):
                continue
            # Collect this signature
            all_encryption_related_apis_usage.append({
                'apk_folder_name': sub_dir.split('/')[-1],
                'package_name': package_name,
                'method_name': method_name,
                'params': params,
                'signature': signature,
            })
    pd.DataFrame(all_encryption_related_apis_usage).to_csv(output_csv_path, index=False)
    print(f"Analysis complete. Results saved to {output_csv_path}")

def _has_encryption_token(tokens):
    """True if any token (lowercased) is in the high-confidence encryption word set."""
    if not tokens:
        return False
    return any(t.lower() in HIGH_CONFIDENCE_ENCRYPTION_TOKENS for t in tokens)


def _has_getter_setter_token(tokens):
    """True if tokens suggest getter/setter style, not real encrypt/decrypt execution."""
    if not tokens:
        return False
    return any(t.lower() in GETTER_SETTER_TOKENS for t in tokens)


def _has_config_only_indicator(tokens):
    """True if tokens suggest config-only APIs (cipherSuites, tlsVersions), not payload crypto."""
    if not tokens:
        return False
    return any(t.lower() in CONFIG_ONLY_INDICATOR_TOKENS for t in tokens)


def _has_wrapper_indicator(tokens):
    """True if tokens suggest wrapper/adapter/delegate/proxy/holder/decorator layers."""
    if not tokens:
        return False
    return any(t.lower() in WRAPPER_INDICATOR_TOKENS for t in tokens)


def _has_key_conversion_indicator(tokens):
    """True if tokens suggest key format conversion (JWKtoRSAPublicKey, parsePublicKey), not payload crypto."""
    if not tokens:
        return False
    return any(t.lower() in KEY_CONVERSION_INDICATOR_TOKENS for t in tokens)


def _has_decrypt_indicator(tokens):
    """Tokens with d, de, decrypt, or un are excluded (encryption only)."""
    if not tokens:
        return False
    return any(t.lower() in DECRYPT_INDICATOR_TOKENS for t in tokens)


def _has_not_encrypting_data_indicator(tokens):
    """Names with create/generate/init, hash/sign/verify, delete/handle/load/store, etc. are not counted as encrypting data."""
    if not tokens:
        return False
    return any(t.lower() in NOT_ENCRYPTING_DATA_TOKENS for t in tokens)


def _get_params_from_signature(signature):
    """
    Extract the parameter list from a method signature, e.g.
    "com.x.Cls.method(int,java.lang.String)void" -> "int,java.lang.String".
    Returns '' on missing parens or bad format; uses first '(' through last ')' for generics.
    """
    if signature is None or (isinstance(signature, float) and pd.isna(signature)):
        return ''
    s = str(signature).strip()
    if '(' not in s:
        return ''
    try:
        # Content between first '(' and last ')' (generics may contain extra ')')
        start = s.index('(') + 1
        end = s.rindex(')')
        if end <= start:
            return ''
        return s[start:end]
    except (ValueError, IndexError):
        return ''



def get_method_name_from_signature(signature_line: str) -> str:
    """
    Format: ClassName.methodName(params)returnType or ClassName.methodName$lambda-0(params)
    Rule: take the segment after the last '.' or '$' before '(', up to '(';
    if that segment contains '$', take the identifier after the last '$'.
    """
    s = signature_line.strip()
    idx_paren = s.find("(")
    if idx_paren == -1:
        return s
    left = s[:idx_paren]
    idx_dot = left.rfind(".")
    if idx_dot == -1:
        segment = left
    else:
        segment = left[idx_dot + 1 :].strip()
    idx_dollar = segment.rfind("$")
    if idx_dollar != -1:
        segment = segment[idx_dollar + 1 :].strip()
    return segment


def obtain_all_method_names_from_output_csv(output_csv_path):
    df = pd.read_csv(output_csv_path)
    method_names = df['method_name'].unique()
    for method_name in method_names:
        print(method_name)

if __name__ == '__main__':
    _root = Path(__file__).resolve().parent.parent
    results_dir = _root / 'results'
    out_dir = _root / 'statistic_experiment/statistic_results'
    if out_dir.exists():
        print(f"Output directory exists: {out_dir}")
    out_dir.mkdir(parents=True, exist_ok=True)
    output_csv_path = out_dir / 'encryption_related_apis_usage.csv'
    analyze_encryption_related_apis_usage(results_dir, output_csv_path)
    obtain_all_method_names_from_output_csv(output_csv_path)

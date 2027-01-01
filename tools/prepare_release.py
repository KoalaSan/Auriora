#!/usr/bin/env python3
"""Create the verified updater metadata for a signed Auriora APK; never signs or uploads files."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess

EXPECTED_PACKAGE = 'es.koalasan.auriora'
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('apk',type=Path)
parser.add_argument('--build-tools',type=Path,required=True,help='Android SDK build-tools/<version> directory')
parser.add_argument('--expected-cert',required=True,help='SHA-256 certificate fingerprint from the authorized release signing key')
parser.add_argument('--previous-version-code',type=int,required=True,help='Version code of the previously published Auriora APK (zero for first release)')
parser.add_argument('--out',type=Path,required=True,help='Directory for update.json')
args=parser.parse_args()
if args.previous_version_code < 0: parser.error('previous-version-code cannot be negative')
if not args.apk.is_file(): parser.error('APK does not exist')
if not re.fullmatch(r'[A-Za-z0-9._-]+\.apk',args.apk.name): parser.error('APK filename is unsafe')
expected=args.expected_cert.replace(':','').lower()
if not re.fullmatch(r'[0-9a-f]{64}',expected): parser.error('Expected certificate must be a SHA-256 digest')
verification=subprocess.run([str(args.build_tools/'apksigner'),'verify','--verbose','--print-certs',str(args.apk)],check=True,text=True,capture_output=True).stdout
# SDK 37 describes signers by scheme (e.g. V3.0 Signer), while older SDKs
# use numbered signers. Require the exact singleton set of public digests.
certificates={c.lower() for c in re.findall(r'certificate SHA-256 digest:[ \t]*([0-9a-fA-F]{64})[ \t]*$',verification,re.I|re.M)}
subjects=re.findall(r'certificate DN:[ \t]*(.*)$',verification,re.I|re.M)
print('Verified APK certificate SHA-256 digest(s): '+(', '.join(sorted(certificates)) or '(none)'))
for subject in subjects: print('Verified APK public certificate subject: '+subject)
if certificates != {expected}: raise SystemExit('APK is not signed by the specified single authorized release certificate')
if re.search(r'CN\s*=\s*Android Debug',verification,re.I): raise SystemExit('APK uses an Android debug certificate')
if not re.search(r'^Verified using v[23](?:\.1)? scheme .*: true$',verification,re.M): raise SystemExit('APK lacks signature scheme v2 or v3')
badging=subprocess.run([str(args.build_tools/'aapt'),'dump','badging',str(args.apk)],check=True,text=True,capture_output=True).stdout
identity=re.search(r"^package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'",badging,re.M)
if identity is None: raise SystemExit('Cannot read APK identity; nothing generated')
pkg,code,name=identity.group(1),int(identity.group(2)),identity.group(3)
if pkg != EXPECTED_PACKAGE: raise SystemExit('Wrong APK package; refusing metadata')
if not re.fullmatch(r'\d+\.\d+\.\d+',name): raise SystemExit('Release must use an exact stable semantic version')
if code <= args.previous_version_code: raise SystemExit('Version code is not newer than the last published release')
if re.search(r'^application-debuggable',badging,re.M): raise SystemExit('Debuggable APK is not a release')
with args.apk.open('rb') as apk_file:
    digest=hashlib.file_digest(apk_file,'sha256').hexdigest()
metadata={'packageName':pkg,'versionCode':code,'versionName':name,'apkName':args.apk.name,'sha256':digest}
args.out.mkdir(parents=True,exist_ok=True)
(args.out/'update.json').write_text(json.dumps(metadata,indent=2)+'\n')
print(f'Verified {pkg} {name} ({code}), authorized signing certificate. Prepare GitHub tag v{name} with both assets.')

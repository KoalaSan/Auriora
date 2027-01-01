#!/usr/bin/env python3
"""Exercise metadata guardrails using fake SDK command output; no APK signature claim is made."""
from pathlib import Path
import hashlib, json, os, subprocess, sys, tempfile

PREPARE=Path(__file__).with_name('prepare_release.py').resolve()
CERT='a'*64
with tempfile.TemporaryDirectory() as d:
    directory=Path(d); apk=directory/'Auriora.apk'; apk.write_bytes(b'fake apk input for metadata tests')
    out=directory/'out'
    def command(name,content):
        path=directory/name; path.write_text('#!/bin/sh\n'+content); path.chmod(0o700)
    def signer(cert,debug=False,v2=True,extra=''):
        command('apksigner',f"printf '%s\\n' 'Verified using v2 scheme (APK Signature Scheme v2): {str(v2).lower()}' 'Signer #1 certificate DN: CN={'Android Debug' if debug else 'Auriora Release'}' 'Signer #1 certificate SHA-256 digest: {cert}' {extra}\n")
    def badging(pkg='es.koalasan.auriora',code=7,version='0.1.7',debug=False):
        command('aapt',f'''printf "%s\\n" "package: name='{pkg}' versionCode='{code}' versionName='{version}'"\n'''+("printf '%s\\n' 'application-debuggable'\n" if debug else ''))
    def run(previous=6):
        return subprocess.run([sys.executable,str(PREPARE),str(apk),'--build-tools',d,'--expected-cert',CERT,'--previous-version-code',str(previous),'--out',str(out)],capture_output=True,text=True)
    signer(CERT,extra=f"'V3.0 Signer: certificate SHA-256 digest: {CERT.upper()}'");badging()
    r=run(); assert r.returncode==0,r.stderr
    # Actual SDK 37 scheme-labeled output, with v3 enabled and v2 disabled.
    command('apksigner',f"printf '%s\\n' 'Verified using v2 scheme (APK Signature Scheme v2): false' 'Verified using v3 scheme (APK Signature Scheme v3): true' 'V3.0 Signer: certificate DN: CN=KoalaSan Auriora, O=KoalaSan, C=ES' 'V3.0 Signer: certificate SHA-256 digest: {CERT}'\n")
    r=run(); assert r.returncode==0,r.stderr
    m=json.loads((out/'update.json').read_text()); assert m=={'packageName':'es.koalasan.auriora','versionCode':7,'versionName':'0.1.7','apkName':'Auriora.apk','sha256':hashlib.sha256(apk.read_bytes()).hexdigest()}
    for description,modify,prior in [('wrong cert',lambda:signer('b'*64),6),('two different certs',lambda:signer(CERT,extra=f"'V3.0 Signer: certificate SHA-256 digest: {'b'*64}'"),6),('missing digest',lambda:signer(''),6),('debug signing cert',lambda:signer(CERT,debug=True),6),('no v2/v3 signature',lambda:signer(CERT,v2=False),6),('wrong package',lambda:badging(pkg='com.kalarm.app'),6),('debug APK',lambda:badging(debug=True),6),('old code',lambda:badging(),7),('prerelease',lambda:badging(version='0.1.7-rc'),6)]:
        signer(CERT);badging();(out/'update.json').unlink(missing_ok=True);modify()
        r=run(prior); assert r.returncode!=0,description
        assert not (out/'update.json').exists(),description
print('PASS: update metadata creation and 9 rejection cases (simulated SDK outputs).')

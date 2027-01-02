#!/usr/bin/env python3
"""Signed Auriora replacement on a disposable Android 15 emulator; no user phone."""
import hashlib
import json
from pathlib import Path
import re
import sqlite3
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET

PKG = "es.koalasan.auriora"
ACTIVITY = PKG + "/com.riyadm.wakenudge.MainActivity"
OUT = Path("upgrade-evidence")
OUT.mkdir(exist_ok=True)
PREF = "/data/user_de/0/" + PKG + "/files/datastore/settings.preferences_pb"
DB = "/data/user_de/0/" + PKG + "/databases/wakenudge.db"
LABEL = "QA upgrade alarm"
UI_PATH = "/sdcard/auriora-qa-ui.xml"
proof = {"device":"isolated Android 15 emulator","physicalDevice":False}

def run(*cmd):
    return subprocess.run(cmd, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE).stdout
def adb(*cmd):
    return run("adb", *cmd)
def snapshot(name):
    (OUT/(name+".png")).write_bytes(adb("exec-out","screencap","-p"))
def ui():
    adb("shell","uiautomator","dump",UI_PATH)
    return ET.fromstring(adb("shell","cat",UI_PATH))
def nodes(tree, needle, exact=True):
    needle=needle.casefold()
    out=[]
    for n in tree.iter("node"):
        if n.get("package") != PKG: continue
        labels=[n.get("text","").strip().casefold(),n.get("content-desc","").strip().casefold()]
        if any((v==needle if exact else needle in v) for v in labels): out.append(n)
    return out
def wait_node(label, timeout=40, exact=True, scroll=False):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        try:
            matches=nodes(ui(),label,exact)
            if matches: return matches[0]
        except (subprocess.CalledProcessError,ET.ParseError): pass
        if scroll: adb("shell","input","swipe","540","1550","540","510","350")
        time.sleep(.6)
    raise RuntimeError("UI did not expose "+label)
def tap_node(n):
    xy=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
    assert len(xy)==4 and xy[0]<xy[2] and xy[1]<xy[3],n.attrib
    adb("shell","input","tap",str((xy[0]+xy[2])//2),str((xy[1]+xy[3])//2))
    time.sleep(.5)
def tap(label,timeout=40,exact=True,scroll=False):
    tap_node(wait_node(label,timeout,exact,scroll))
def launch():
    adb("shell","am","force-stop",PKG)
    out=adb("shell","am","start","-W","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER","-n",ACTIVITY).decode()
    assert "Status: ok" in out,out
def pkg(code,name):
    dump=adb("shell","dumpsys","package",PKG).decode()
    vals={}
    for prop in ("versionCode","versionName","firstInstallTime","lastUpdateTime"):
        m=re.search(r"^\s*"+prop+r"=([^\r\n]+)",dump,re.M);assert m,prop
        vals[prop]=m[1].split(" ")[0] if prop=="versionCode" else m[1]
    assert vals["versionCode"]==str(code) and vals["versionName"]==name, vals
    return vals
def data_bytes(path):
    return adb("exec-out","cat",path)
def alarm_row():
    # The disposable emulator contains only our synthetic alarm. Read a copy without writing device data.
    with tempfile.TemporaryDirectory() as td:
        db=Path(td)/"wakenudge.db";db.write_bytes(data_bytes(DB))
        for suffix in ("-wal","-shm"):
            try: (Path(td)/("wakenudge.db"+suffix)).write_bytes(data_bytes(DB+suffix))
            except subprocess.CalledProcessError: pass
        with sqlite3.connect(str(db)) as con:
            row=con.execute("SELECT id,label,hour,minute,enabled FROM alarms WHERE label=?", (LABEL,)).fetchall()
        assert len(row)==1,row
        return row[0]
def settings():
    tap("Settings")
    wait_node("Auriora · Settings")
def about():
    tap("About Auriora",exact=False,scroll=True)
    wait_node("About Auriora")
def back():
    adb("shell","input","keyevent","4")
    time.sleep(.5)
def disable_alarm_if_enabled():
    tree=ui()
    for n in tree.iter("node"):
        if n.get("package")==PKG and n.get("class")=="android.widget.Switch" and n.get("checked")=="true":
            tap_node(n);return

try:
    adb("root");adb("wait-for-device")
    assert adb("shell","id","-u").strip()==b"0"
    adb("shell","wm","size","1080x1920")
    adb("shell","wm","density","420")
    adb("shell","input","keyevent","82")
    output=adb("install","previous/Auriora-1.0.1.apk").decode()
    assert "Success" in output,output
    before=pkg(2,"1.0.1")
    launch()
    tap("Skip",timeout=75)
    tap("Get started",timeout=45)
    wait_node("Add alarm")
    snapshot("01-old-setup-complete")
    tap("Add alarm")
    tap("Label")
    adb("shell","input","text","QA%supgrade%salarm")
    tap("Save")
    wait_node(LABEL,timeout=50,exact=False)
    disable_alarm_if_enabled()
    wait_node(LABEL,exact=False)
    snapshot("02-old-synthetic-alarm")
    settings()
    about()
    tap("Check for updates",exact=False,scroll=True)
    # Wait for the real UI choice to persist before stopping; never inject preferences.
    for _ in range(15):
        try:
            if b'"updateChecksEnabled":false' in data_bytes(PREF): break
        except subprocess.CalledProcessError:
            pass
        time.sleep(1)
    adb("shell","am","force-stop",PKG)
    time.sleep(2)
    old_pref=data_bytes(PREF)
    assert b'"onboardingDone":true' in old_pref and b'"updateChecksEnabled":false' in old_pref, "Old UI did not persist the chosen preference"
    old_alarm=alarm_row()
    proof.update({"oldPackage":before,"oldAlarm":old_alarm})
    output=adb("install","-r","candidate/Auriora-1.0.2.apk").decode()
    assert "Success" in output,output
    after=pkg(3,"1.0.2")
    assert before["firstInstallTime"]==after["firstInstallTime"],(before,after)
    assert before["lastUpdateTime"]!=after["lastUpdateTime"],(before,after)
    new_pref=data_bytes(PREF)
    assert b'"onboardingDone":true' in new_pref and b'"updateChecksEnabled":false' in new_pref
    assert alarm_row()==old_alarm
    proof.update({"newPackage":after,"apkReplaceAccepted":True,"firstInstallTimePreserved":True,
                  "alarmRowPreserved":True,"onboardingAndUpdatePreferencePreserved":True,
                  "prefsBytesIdenticalImmediatelyAfterInstall":old_pref==new_pref,
                  "oldPreferenceSha256":hashlib.sha256(old_pref).hexdigest(),
                  "newPreferenceSha256":hashlib.sha256(new_pref).hexdigest()})
    launch()
    wait_node(LABEL,timeout=60,exact=False)
    snapshot("03-upgraded-existing-alarm")
    launch()
    wait_node(LABEL,timeout=60,exact=False)
    settings()
    wait_node("Adapted and maintained by Nicolás Rivas (@KoalaSan)")
    wait_node("Version 1.0.2 (build 3)")
    snapshot("04-upgraded-settings")
    tap("Updates")
    wait_node("Version 1.0.2 (build 3)",exact=False)
    snapshot("05-upgraded-updates")
    tap("Check now")
    wait_node("You're up to date",timeout=45)
    snapshot("06-live-github-check")
    back()
    about()
    wait_node("Adapted and maintained by Nicolás Rivas (@KoalaSan)")
    snapshot("07-upgraded-about")
    wait_node("Original copyright © 2026 riyadm and contributors",scroll=True)
    snapshot("08-upgraded-credits")
    assert alarm_row()==old_alarm
    errors=adb("logcat","-d","AndroidRuntime:E","*:S").decode(errors="replace")
    assert "Process: "+PKG not in errors
    proof.update({"normalLaunchVerified":True,"settingsAndAboutVerified":True,"liveGithubCheckNoNewerVersion":True,
                  "creditsVerified":True,"alarmRowPreservedAfterLaunch":True})
    print(json.dumps(proof,indent=2))
finally:
    (OUT/"device-verification.json").write_text(json.dumps(proof,indent=2)+"\n")
    try:
        snapshot("99-last-screen")
        (OUT/"runtime-errors.txt").write_bytes(adb("logcat","-d","-t","300","AndroidRuntime:E","*:S"))
    except subprocess.CalledProcessError: pass

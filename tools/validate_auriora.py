#!/usr/bin/env python3
"""Check identities, updater wiring, opt-in and localization without loading Android."""
from pathlib import Path
from collections import Counter
import re, xml.etree.ElementTree as ET
p = Path(__file__).resolve().parents[1] / 'base/upstream'
b = p / 'app/src/main'
k = b / 'java/com/riyadm/wakenudge'
a = '{http://schemas.android.com/apk/res/android}'
gradle=(p/'app/build.gradle.kts').read_text()
assert 'applicationId = "es.koalasan.auriora"' in gradle
assert 'https://github.com/KoalaSan/Auriora' in gradle
assert 'com.kalarm.app' not in gradle
assert 'KoalaSan/Auriora/releases/latest' in (k/'update/GithubReleaseClient.kt').read_text()
ui=(k/'ui/update/UpdateUi.kt').read_text()
assert 'SuiteUpdates.checkNow(activity, "KoalaSan/Auriora", canInstall = ::mayInstallUpdate)' in ui
assert 'SuiteUpdates.attach' not in ui
assert 'ring.session.value == null' in ui
m=ET.parse(b/'AndroidManifest.xml').getroot()
perms={i.attrib[a+'name'] for i in m.findall('uses-permission')}
assert {'android.permission.INTERNET','android.permission.REQUEST_INSTALL_PACKAGES'} <= perms
providers=[i for i in m.findall('./application/provider') if i.attrib.get(a+'authorities')=='${applicationId}.suiteupdates']
assert len(providers)==1 and providers[0].attrib[a+'exported']=='false'
path=ET.parse(b/'res/xml/suite_update_paths.xml').getroot()
assert [(x.tag,x.attrib['path']) for x in path]==[('cache-path','suite-updates/')]
assert 'val dynamicColor: Boolean = false' in (k/'domain/model/AppSettings.kt').read_text()
assert 'const val APP_ID = "Auriora"' in (k/'data/backup/BackupModels.kt').read_text()
assert 'const val KALARM_APP_ID = "Kalarm"' in (k/'data/backup/BackupModels.kt').read_text()
assert 'ring.session.value != null' in (k/'update/UpdateManager.kt').read_text()
assert 'update.json' in (b/'java/es/koalasan/suite/update/SuiteUpdates.kt').read_text()
startup=(k/'WakeNudgeApp.kt').read_text()
assert startup.index('SuiteReports.install(applicationContext)') < startup.index('crashGuard.install()')
about=(k/'ui/settings/AboutScreen.kt').read_text()
assert 'SuiteReports.show(activity, "KoalaSan/Auriora")' in about
assert about.index('ring.session.value != null') < about.index('SuiteReports.show(')
assert 'onClick = onReportProblem' in about
reports=(b/'java/es/koalasan/suite/report/SuiteReports.kt').read_text()
assert 'isChecked = false' in reports and 'issues' in reports and 'HTTPURLConnection' not in reports
for f in (b/'res').rglob('*.xml'): ET.parse(f)
base={e.attrib.get('name'): e.text or '' for f in (b/'res/values').glob('*.xml') for e in ET.parse(f).getroot() if e.tag=='string'}
new=[e for f in (b/'res/values-es').glob('*.xml') for e in ET.parse(f).getroot() if e.tag=='string']
assert all(c==1 for c in Counter(e.attrib['name'] for e in new).values())
for e in new:
    key=e.attrib['name']; assert key in base, key
    placeholders=r'%\d+\$[+\-]?[sdf]'
    assert sorted(re.findall(placeholders,base[key]))==sorted(re.findall(placeholders,e.text or '')), key
print(f'Validated manifest, app and backup identities, updater guards, all resource XML, {len(new)} Spanish strings and placeholders.')

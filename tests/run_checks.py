"""Pure/source checks only: requires ECJ, a host JRE, Android SDK android.jar, Node. No APK build."""
import argparse,os,shutil,subprocess,tempfile,sys
from pathlib import Path
p=Path(__file__).resolve().parents[1];src=p/'app/src/main/java/com/xz1/browsespace';tests=p/'tests'
parser=argparse.ArgumentParser();parser.add_argument('--ecj',required=True,type=Path);parser.add_argument('--android-jar',required=True,type=Path);args=parser.parse_args()
ecj=str(args.ecj.resolve());android=str(args.android_jar.resolve())
def run(*args):subprocess.run(list(map(str,args)),check=True)
with tempfile.TemporaryDirectory(prefix='browsespace-check-') as temp:
 tmp=Path(temp);plain=tmp/'pure';classes=tmp/'classes';mock=tmp/'mock';stub=tmp/'stub/com/xz1/browsespace'
 for d in (plain,classes,mock,stub):d.mkdir(parents=True)
 (stub/'R.java').write_text('package com.xz1.browsespace; public final class R { public static final class drawable { public static final int author_avatar=1,browser_mark=2; } }',encoding='utf8')
 flags=['java','-jar',ecj,'-source','1.8','-target','1.8','-encoding','UTF-8','-proc:none']
 run(*flags,'-d',plain,*[src/x for x in ('UrlEngine.java','BrowserData.java','BrowserSecurity.java','SearchSources.java','DownloadHistory.java','ApkInstallGuard.java','ReleaseFallback.java')],tests/'BrowserCoreTest.java',tests/'BrowserSecurityTest.java',tests/'SearchSourcesTest.java',tests/'DownloadHistoryTest.java',tests/'ApkInstallGuardTest.java',tests/'ReleaseFallbackTest.java')
 for name in ('BrowserCoreTest','BrowserSecurityTest','SearchSourcesTest','DownloadHistoryTest','ApkInstallGuardTest','ReleaseFallbackTest'):run('java','-cp',plain,'com.xz1.browsespace.'+name)
 run(sys.executable,tests/'source_guards.py')
 run(*flags,'-nowarn','-classpath',android,'-d',classes,stub/'R.java',*sorted(src.glob('*.java')),tests/'TranslatorTest.java')
 run('java','-cp',str(classes)+os.pathsep+android,'com.xz1.browsespace.TranslatorTest',mock)
 shutil.copyfile(tests/'translation_mock_test.js',mock/'translation_mock_test.js')
 run('node',mock/'translation_mock_test.js')
 print('All source, pure Java and mocked DOM checks passed. No APK generated.')

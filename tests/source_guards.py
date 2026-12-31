"""Verify security/lifecycle wiring in actual Android entry source (not an APK or WebView test)."""
from pathlib import Path
import re,xml.etree.ElementTree as ET
p=Path(__file__).resolve().parents[1];src=p/'app/src/main/java/com/xz1/browsespace';s=(src/'MainActivity.java').read_text();t=(src/'Translator.java').read_text();security=(src/'BrowserSecurity.java').read_text();d=(src/'BrowserData.java').read_text();alljava='\n'.join(x.read_text() for x in src.glob('*.java'));m=ET.parse(p/'app/src/main/AndroidManifest.xml').getroot();ns='{http://schemas.android.com/apk/res/android}';app=m.find('application');perms={x.get(ns+'name') for x in m.findall('uses-permission')}
checks={
 'only INTERNET permission':perms=={'android.permission.INTERNET'},
 'no cleartext':app.get(ns+'usesCleartextTraffic')=='false',
 'no backup':app.get(ns+'allowBackup')=='false',
 'no service or receiver':not app.findall('service') and not app.findall('receiver'),
 'only HTTPS intent scheme':all(x.get(ns+'scheme')=='https' for x in app.findall('.//data') if x.get(ns+'scheme')),
 'no JS bridge':'addJavascriptInterface' not in alljava,
 'file access disabled':'setAllowFileAccess(false)' in s and 'setAllowContentAccess(false)' in s,
 'cross-file disabled':'setAllowFileAccessFromFileURLs(false)' in s and 'setAllowUniversalAccessFromFileURLs(false)' in s,
 'mixed content blocked':'MIXED_CONTENT_NEVER_ALLOW' in s,
 'safe browsing enabled':'setSafeBrowsingEnabled(true)' in s and 'backToSafety(false)' in s,
 'never bypass TLS':'handler.cancel()' in s and 'handler.proceed()' not in s,
 'third-party cookies disabled':'setAcceptThirdPartyCookies(w,false)' in s,
 'camera mic geolocation denied':'request.deny()' in s and 'setGeolocationEnabled(false)' in s,
 'no automatic windows':'setJavaScriptCanOpenWindowsAutomatically(false)' in s and 'setSupportMultipleWindows(false)' in s,
 'WebView debug disabled':'setWebContentsDebuggingEnabled(false)' in s,
 'actual URL entry gate':'BrowserSecurity.requireHttps(raw)' in s and 'safeHttps(UrlEngine.resolve(input,engine))' in s,
 'unsafe navigations blocked':'if(https(u))return false' in s and 'req.hasGesture()' in s,
 'external launch confirmed':'打开外部应用？' in s and 'setPositiveButton("打开"' in s and 'BrowserSecurity.externalScheme' in s,
 'file chooser rejects automatic website file access':'onShowFileChooser' in s and 'cb.onReceiveValue(null)' in s,
 'download confirmed and SAF':'下载文件？' in s and '选择保存位置' in s and 'ACTION_CREATE_DOCUMENT' in s,
 'download redirects gated':'BrowserSecurity.redirect(u,loc)' in s and 'setInstanceFollowRedirects(false)' in s,
 'download cookies same origin':'sameOrigin(spec.url,u)' in s,
 'download bounded':'DOWNLOAD_LIMIT=256L*1024*1024' in s and 'bytes>DOWNLOAD_LIMIT' in s,
 'live WebView cap':'MAX_LIVE=2' in s and 'while(live.size()>MAX_LIVE)' in s and 'dispose(victim)' in s,
 'metadata cap':'MAX_TABS=12' in d and 'MAX_HISTORY=300' in d and 'MAX_BOOKMARKS=300' in d,
 'saved tabs restored':'BrowserData.decode' in s and 'data.encode()' in s,
 'renderer crash handled':'onRenderProcessGone' in s and 'dispose(l)' in s,
 'background pause':'l.web.onPause()' in s and 'l.web.pauseTimers()' in s,
 'actual translation menu':'translator.showMenu()' in s and 'translator.cancel()' in s and 'translator.translateSelection()' in s,
 'translation fixed official endpoint':'https://api.cognitive.microsofttranslator.com/translate' in t and 'https://api.translator.azure.cn/translate' in t,
 'translation no redirect':'setInstanceFollowRedirects(false)' in t,
 'keystore encryption':'AndroidKeyStore' in t and 'AES/GCM/NoPadding' in t,
 'explicit visible-text disclosure':'setPositiveButton' in t and 'evaluateJavascript' in t,
 'translation HTTPS gate':'return BrowserSecurity.isHttps(url)' in t,
 'no fake incognito':'不宣称是无痕隔离浏览器' in s,
 'avatar offline':(p/'app/src/main/res/drawable-nodpi/author_avatar.jpg').stat().st_size==3575,
}
assert all(checks.values()),[k for k,v in checks.items() if not v]
print(len(checks),'Android source/security/lifecycle integration guards passed')

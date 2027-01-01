from pathlib import Path
p=Path(__file__).resolve().parents[1]/"app/src/main/java/com/xz1/browsespace"
main=(p/"MainActivity.java").read_text(encoding="utf8")
up=(p/"ReleaseUpdater.java").read_text(encoding="utf8")
fallback=(p/"ReleaseFallback.java").read_text(encoding="utf8")
tests=[
 "this::updateHomeIdle" in main,
 "data.activeTab().url.isEmpty()" in main and "!address.hasFocus()" in main,
 "ReleaseUpdater.check(this,\"BrowseSpace\",true)" in main,
 "permitted.getAsBoolean()" in up and up.count("permitted.getAsBoolean()")>=3,
 "setInstanceFollowRedirects(false)" in up,
 "https://api.github.com/repos/entern1t1/" in up,
 "12L*60*60*1000" in up and "256*1024" in up,
 "compare(tag,current)<=0" in up,
 "page.equals(r.optString(" in up and "url.equals(root+" in up,
 "Intent.ACTION_VIEW" in up and "Intent.createChooser" in up,
 "REQUEST_INSTALL_PACKAGES" not in up,
 "runOnUiThread" in up and "hasWindowFocus()" in up,
 "ReleaseFallback.resolve(allow" in up and "api_retry_at" in up and "retryAt" in up,
 "webTag(repo)" in up and "ReleaseFallback.tag(repo,c.getHeaderField" in up and "rawChangelog(repo,tag)" in up,
 "verifiedAsset(apk)?apk:page" in up and "validAssetRedirect" in fallback,
 "if(success)p.edit().putLong(\"checked\"" in up and "ATTEMPT_PERIOD" in up,
 "打开发布页" in up and "/releases/latest" in up
]
assert all(tests), [i for i,x in enumerate(tests) if not x]
print(len(tests),"release updater integration source guards passed")

# 览间 · BrowseSpace

一款轻量、简洁的原生安卓浏览器，使用系统 WebView，专注流畅浏览和快捷操作。地址与搜索合一，底部常用操作，支持自定义搜索源和可选网页翻译；不添加广告 SDK、分析 SDK、后台服务或额外浏览引擎。支持 Android 8.0（API 26）及更新系统，同时兼顾老款和小屏设备。

## 下载

- [最新 APK（GitHub Releases）](https://github.com/entern1t1/BrowseSpace/releases/latest)
- Android 8.0 及以上；此前版本可以直接覆盖安装，原设置和浏览数据保留。
- 重点适配 16:9 小屏和较老设备，实体 XZ1 未完成全功能实测。

## 界面

以下为 Android 11 模拟器实际运行截图，使用公开或虚构网站测试，无私人账号及记录。

| 浅色首页 | 深色首页 | 搜索引擎 | 添加网址 |
| --- | --- | --- | --- |
| <img src="docs/home.png" width="200" alt="浅色首页" /> | <img src="docs/dark.png" width="200" alt="深色首页" /> | <img src="docs/search-providers.png" width="200" alt="设置搜索源" /> | <img src="docs/add-url.png" width="200" alt="直接输入搜索网址" /> |

<img src="docs/about.png" width="220" alt="关于览间与项目更新入口" />

## 功能与使用

- 地址栏可输入 HTTPS 网址或关键词，默认必应中国。设置 → 搜索引擎 → 添加网址，只需输入搜索网站首页网址（如 www.baidu.com），支持内置九种常用搜索源。陌生网站先搜索 lanjiansearchtest，然后复制完整 HTTPS 结果页地址；仅识别明确的唯一搜索参数，不保留无关跟踪参数。原有 {query} 模板仍兼容，最多保存 12 个自定义搜索源，可切换和删除。搜索服务的可达性取决于所在网络。
- 主页快捷方式可随收藏修改；收藏及历史分别最多 300 条，长按可移除单条。最多 12 个标签，至多存在 2 个 WebView，其他标签仅保留地址和标题、切换时重新加载，因而被释放的标签不会保留前进后退栈或未提交表单。启动仅恢复当前标签；其他标签按需加载。桌面 UA 模式独立记录每个标签。
- 底栏支持后退、前进、主页、标签和菜单；地址栏右侧刷新/停止，正在编辑时为打开。菜单含网页内查找、桌面网站、收藏、历史、分享、复制网址、翻译、清理浏览数据、设置及关于。
- 下载网页提供的文件时，先显示 URL 和文件信息并确认，再用系统文件选择器保存。仅 HTTPS、单文件最多 256 MB、最多五次 HTTPS 重定向；同源下载可携带本网站登录 Cookie，跨源跳转不转发原 Cookie；不自动打开文件，不在后台持续下载。中断可能留下部分文件，需要检查保存位置。为减少本机文件暴露，当前不支持网页文件上传、相机、麦克风、定位请求；不会请求存储权限。
- 原生白/深色应用外观，网页保持网站自己的样式。不宣称完整无痕模式：第一方 Cookie、站点数据与历史存在本机。设置可主动清除历史、Cookie、缓存与站点储存，保留收藏和标签地址。重新载入页面后历史会重新记录。

## 菜单、标签与下载

1.0.5 将「更多」改为底部两行图标面板，收藏、历史、下载、设置和关于都可以直接打开；分享与复制合为同一入口。标签页使用底部浮层列表，点标题切换，点右侧 × 关闭，底部 ＋ 新建，也可关闭其他标签。浏览历史、下载历史各有独立界面，返回原网页而不是重新打开首页。

下载由系统文件选取器确认保存地址。下载历史保存最近 50 条真实任务，显示文件名、时间、已下载大小、进度及完成/失败/取消/中断状态。成功后可手动打开文件（需要仍有文件访问授权及可用应用）；失败任务可重新选择保存位置下载。移除记录只删除览间本机记录，不删除已保存文件。旧版从未保存下载记录，升级不扫描、推测或伪造旧文件记录。无后台下载服务，进程终止可能中断任务；部分文件需在文件管理器中检查。单文件仍为 256 MB 上限、仅 HTTPS、同源 Cookie 重定向限制。

<img src="docs/v105-menu-320dp.png" width="210" alt="底部图标菜单" /> <img src="docs/v105-tabs-320dp.png" width="210" alt="标签浮层" /> <img src="docs/v105-downloads-result-320dp.png" width="210" alt="真实下载历史" />

## 从下载历史安装 APK

1.0.7 起，真实完成的普通 APK 下载记录提供「安装 APK」按钮。旧版本已经保存的文件，只要仍有有效的读取授权也可安装。首先检查文件访问、实际长度和 ZIP 文件头；Android 系统负责最终 APK 结构、签名及兼容性校验。程序只因用户点击安装才请求未知来源安装权限；首次返回后确认继续，系统安装器始终要求你亲自确认，不会自动安装。拒绝授权、取消、失败都不会删除下载文件或记录。只安装信任来源的软件。

<img src="docs/v107-install-history-320dp.png" width="210" alt="下载历史安装 APK" /> <img src="docs/v107-system-install-320dp.png" width="210" alt="Android 系统安装器确认" /> <img src="docs/v107-install-success-320dp.png" width="210" alt="测试 APK 安装成功" />

## 设置

1.0.6 起，更多 → 设置进入独立页面，顶部返回原网页。检查更新位于首项，显示当前版本；默认浏览器、搜索引擎、翻译、外观、清理、隐私和关于入口均保留。切换深浅色后仍停留设置页。320dp/115% 字体下八项完整显示，Android 11 模拟器实测如下。

<img src="docs/v106-settings-320dp-light.png" width="210" alt="览间浅色设置页" /> <img src="docs/v106-settings-320dp-dark.png" width="210" alt="览间深色设置页" />

## 设为默认浏览器

从 1.0.4 起，览间注册通用 HTTP 与 HTTPS 链接，可在「更多 → 设置 → 设为默认浏览器」进入 Android 系统选择界面，由你确认；Android 8–9 等旧系统可进入系统默认应用设置选择浏览器。应用不会自动改动默认设置。外部 HTTP 链接会尝试以 HTTPS 打开并明确提示，不放行明文访问、证书异常或不安全方案。仅支持 HTTP 网站可能无法打开。外部链接进入新标签，已有标签与搜索配置仍保留。

<img src="docs/v104-default-setting-320dp.png" width="220" alt="默认浏览器设置" /> <img src="docs/v104-default-role-dialog.png" width="220" alt="Android 系统确认" /> <img src="docs/v104-default-success-320dp.png" width="220" alt="设为默认后状态" />

## 检查更新

旧版需要先手动下载安装 1.0.3 一次，原签名覆盖安装。从 1.0.3 起，停留在空白首页、未输入网址时可自动检查本项目 GitHub Releases（每 12 小时至多一次正常检查），也可在「更多 → 设置 → 检查更新」手动检查。仅比较正式版本号；新版本会显示发布说明，用户可选择下载、稍后提醒或忽略该版本。下载由用户选择浏览器打开经过验证的 GitHub APK 链接，或项目发布页；更新检查本身不自动下载、安装或申请安装权限；1.0.7 起，用户可在下载历史中对完成的 APK 手动发起安装。联网检查只访问本项目公开更新接口，不发送浏览记录或搜索内容；无网络、接口故障或限流时不会阻止浏览。

### 1.0.8 更新检查回退

GitHub 匿名 REST 接口按公网 IP 限额。1.0.8 在 REST 正常时使用正式 Release JSON；遇限流或接口访问异常，使用 GitHub 官方 `/releases/latest` HTTPS 跳转确定正式 tag，再读取 **该 tag** 对应 `CHANGELOG.md` 中的准确版本章节。仅验证过的同项目同 tag APK 链接可作为直接下载，否则显示官方发布页。无需登录、令牌或第三方镜像，不将未发布的主分支或私人测试版作为更新。限流时尊重重试时间，备用路径也不可达时提供发布页入口，而不误报最新版本。

若上一版已因限流无法发现本次更新，可从 Releases 手动覆盖安装 1.0.8 一次；之后恢复自动/手动检查。更新检查不会自行安装软件。以下为模拟器的旧版号测试：真实 REST 403 后，备用官方路径显示实际已经发布的 1.0.7 更新内容。

<img src="docs/v108-updater-fallback-popup.png" width="240" alt="真实 API 403 后官方回退的更新弹窗" />

维护提示：每次稳定发布的 tag 对应 commit 应含独立版本标题的 `CHANGELOG.md`，并保持 `<Repo>-<version>.apk` 命名；命名不匹配时备用路径仅提供发布页，不构造不可核实的下载链接。

## Microsoft / Azure 翻译

使用官方 Azure Translator v3，需要用户自己的服务密钥，可选择全球资源或世纪互联中国区资源；在「更多 → 翻译 → API 设置」选择资源、地区与目标语言，配置在 Android Keystore AES-GCM 本机加密保存。

- 全球：`https://api.cognitive.microsofttranslator.com/translate`；中国区：`https://api.translator.azure.cn/translate`；版本参数 `api-version=3.0`。中国区当前支持 `chinanorth`、`chinaeast2` 资源地区（按实际资源配置）。两个云的密钥与账号不互通，中国区开户有中国法人主体、ICP 许可及境内实际存在等条件，个人不一定能开通。
- 「翻译网页」每次仅提取当前屏幕可见正文，最多 12,000 字符 / 160 段；可滚动后继续翻译。长按网页选中文字，使用原生选区菜单内「翻译选中文本」。不提取表单、输入框、密码、可编辑内容及隐藏/屏幕外文字；显示实际待提交文字、选用官方服务和字符数，请再次确认后才发送；可能产生按量费用。网页跳转/切换标签取消待处理翻译，译文只作为文本写入同一原文位置，不执行HTML或脚本。恢复原文仅恢复未被网页再次修改的节点，必要时刷新恢复原网页。
- 没有资源密钥时，仍可主动打开 Microsoft/Bing 或百度的官方翻译网页，自己输入/复制需要翻译的文字。不会把正在浏览的地址或正文自动传给备用站点。**未验证中国大陆实际网络可达、服务费用/免费额度或账号开通结果，不保证国内可用或免费整页自动翻译。**
- 参考官方文档：[Azure Translator v3](https://learn.microsoft.com/en-us/rest/api/translator/translator/translate?view=rest-translator-v3.0)、[世纪互联公共云差异](https://docs.azure.cn/zh-cn/ai-services/translator/reference/sovereign-clouds)、[详细翻译说明](TRANSLATION_NOTES.md)。

## 安全边界

仅 HTTPS 导航和下载；地址栏的显式 HTTP 仍拒绝，系统传入的 HTTP 链接尝试升级为 HTTPS，不放宽系统明文网络限制。拒绝 file/content/javascript/data/intent 等外部不安全 scheme，禁止文件与 content URI 访问、跨文件访问和混合内容，启用 WebView Safe Browsing，证书错误**不会**跳过。没有 JavascriptInterface；翻译仅在用户明确操作后通过有界 DOM 读取/文本更新执行。第三方 Cookie 默认关闭；系统 WebView 本身仍具有网站网络功能，并非匿名代理或追踪拦截器。外部电话、邮件、地图链接仅在网页手势后由用户二次确认，才交系统应用处理。系统 WebView 的安全更新由设备系统负责，应保持 WebView 更新。

## 构建

- JDK 17，Gradle 8.9，Android Gradle Plugin 8.7.3，Android SDK 35、build-tools 34.0.0 或兼容版本。包名 `com.xz1.browsespace`，minSdk 26，targetSdk 34，版本 1.0.3/code 4。
- 没有外部运行时库。配置 `ANDROID_HOME` 或本机 `local.properties` 后，在本项目目录运行：

```sh
gradle --offline :app:assembleRelease
```

如果本机缓存尚不完整，首次可在允许联网的构建电脑上取得官方 Gradle 插件，再执行上面命令。无签名配置的 release 输出通常是 `app/build/outputs/apk/release/app-release-unsigned.apk`。首次正式发布时在授权电脑独立创建并安全保管览间签名密钥（不要放进 Git 或源码ZIP），使用 SDK 的 `zipalign`、`apksigner` 签名并验证:

```sh
zipalign -f 4 app/build/outputs/apk/release/app-release-unsigned.apk BrowseSpace-aligned.apk
apksigner sign --ks /private/location/browsespace.jks --ks-key-alias browsespace --out BrowseSpace-1.0.3.apk BrowseSpace-aligned.apk
apksigner verify --verbose --print-certs BrowseSpace-1.0.3.apk
```

如 Gradle 已对齐输出，仍可用 `zipalign -c 4` 检查。签名后不得再次修改 APK，未来升级始终使用同一密钥。

## 1.0.3 验证

- 230 项浏览器与更新集成回归检查，以及共享更新组件 16 项 Android 原生解析检查通过。原签名升级后在 320dp / 115% 字体 Android 11 模拟器实际打开设置并点击检查更新，合成搜索源 search.example 仍保留。
- 实际新版 APK 下载、安装提醒链路及实体 XZ1 尚未验证；联网不可用不影响正常浏览。

<img src="docs/update-settings.png" width="220" alt="320dp 设置检查更新入口" />

## 既有版本验证与限制

- 使用 Windows JDK 17、Gradle 8.9、AGP 8.7.3、SDK 35 实际构建 release APK，资源链接及 Java 编译均成功。离线环境未缓存 Android Lint 插件，实际构建命令仅跳过 lintVitalRelease；该任务未执行。APK 通过签名 v2/v3、zipalign 与 Manifest 检验。
- 89 项地址/搜索/本地状态、37 项 HTTPS 导航/下载/外部动作、36 项 Android 实际入口静态检查、12 项官方翻译配置/端点、18 项模拟 DOM 安全提取/选择/恢复检查，共 192 项通过。1.0.1 新增 56 项搜索源地址识别/安全/兼容性检查通过。
- Android 11 模拟器实测（360dp 及 320dp、115% 字体），共 33 项界面观察/断言：8 项初次构建，25 项最终紧凑版。验证主页、标签页新增/关闭/重启恢复、同签名覆盖安装后数据保留、必应/百度切换、自定义 HTTPS 搜索模板与明文模板拒绝、无密钥翻译提示及官方翻译网页确认、Azure 设置、关于页、示例站点 HTTPS WebView 加载、收藏/历史/页内查找、320dp 导航、深色外观及 HTTP 拒绝与重启后设置恢复。
- 18 项模拟 DOM 测试不是 Chromium 实际翻译。尚未验证真实 Azure 翻译、实际中国大陆网络、SAF 下载全流程、外部应用启动、证书异常实际站点、完整前进后退流程及真实 Xperia XZ1。没有调用 Azure、没有提交正文和个人凭据。使用前建议在真机验证这些功能。
- 运行源码检查：见 `tests/run_checks.py`，临时编译产物写入系统临时目录，不构建 APK。

- 1.0.1 原签名覆盖安装，实际 360dp 模拟器验证设置内直接添加百度首页网址、保存合成搜索站点、强制停止重启保留及在两个搜索源间切换。1.0.2 原签名覆盖安装后，Android 11 360dp 模拟器实测关于页展示真实版本、项目主页、Releases 与许可证入口。其他生产代码未改。

## 许可

作者：entern1t1。个人、学习、研究及其他非商业用途可以使用、修改及再分发，须遵守 [PolyForm Noncommercial 1.0.0](LICENSE) 并保留 [NOTICE](NOTICE) 的声明；商业用途须另行获得授权。系统 Android WebView 和外部翻译服务遵循其各自许可和服务条款。

## 1.0.4 验证

245 项回归与实际 Android 11 系统默认选择、HTTP/HTTPS 解析、冷/热外部链接、旧数据保留与不安全 VIEW 拒绝均通过。实体 XZ1 与 Android 8–9 未独立验证。

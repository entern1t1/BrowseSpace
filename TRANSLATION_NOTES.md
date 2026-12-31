# 网页翻译模块
- 需要用户自己的 Azure Translator v3 资源密钥。全球与世纪互联中国区资源相互独立；中国区有独立开通条件（中国法人主体、ICP 许可、在中国有实际存在）。不保证本地网络可达，也不保证免费额度或账号可开通。
- 密钥、地区和目标语言由 Android Keystore AES-GCM 加密后保存；不联网验证配置，不把密钥传入网页，也不写日志。
- 手动翻译当前屏幕可见正文，每次最多 12,000 字符 / 160 段。排除表单、密码/输入框、可编辑内容、隐藏及屏幕外文字。长按选中文字也可翻译。送出前显示实际将提交的文字、服务及字符数，须再次确认。
- 请求仅发往固定 Azure 全球或中国区官方 HTTPS 接口，禁止跳转。没有自动上传、隐式重试或第三方代理。原文恢复仅改回同一文档中仍与已应用译文完全一致的文字节点；页面动态变化后可能需手动刷新。
- Microsoft/Bing、百度翻译作为官方网页入口，打开前确认，不自动连带页面地址或文字。
- 12 项纯 Java 测试及 18 项模拟 DOM JS 检查；Android SDK 编译通过。云电脑 Chromium 二进制不可用，未在真 WebView 或活跃 Azure 账号中联机验证。

官方文档：
- https://learn.microsoft.com/en-us/azure/ai-services/translator/text-translation/reference/v3/reference
- https://learn.microsoft.com/en-us/azure/ai-services/translator/reference/sovereign-clouds
- https://learn.microsoft.com/en-us/azure/ai-services/translator/service-limits
- https://www.microsoft.com/en-us/translator/help/Bing/
- https://fanyi.baidu.com/home

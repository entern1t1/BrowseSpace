package com.xz1.browsespace;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.*;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputType;
import android.util.Base64;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.*;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** User-initiated translation: official Azure Translator v3; no page bridge, token or background request. */
final class Translator {
 interface Host {
  WebView currentWebView();
  long navigationToken();
  void openTranslationSite(String url);
 }
 static final int MAX_TEXT=12000, MAX_NODES=160, MAX_NODE=2500, MAX_RESPONSE=256*1024, MAX_RESTORE=320, MAX_RESTORE_CHARS=60000;
 static final String GLOBAL="https://api.cognitive.microsofttranslator.com/translate";
 static final String CHINA="https://api.translator.azure.cn/translate";
 static final String BING_SITE="https://www.bing.com/translator";
 static final String BAIDU_SITE="https://fanyi.baidu.com/home";
 static final String[] LANG_CODES={"zh-Hans","zh-Hant","en","ru","ja","ko","kk","fr","de","es","ar"};
 static final String[] LANG_NAMES={"简体中文","繁體中文","English","Русский","日本語","한국어","Қазақша","Français","Deutsch","Español","العربية"};
 static final String KEY_ALIAS="browsespace-translator-v1";
 static final String PREFS="translator_encrypted", PREF_IV="iv", PREF_DATA="data";
 final Activity activity;final Host host;final ExecutorService worker=Executors.newSingleThreadExecutor();
 final SharedPreferences prefs;final Map<WebView,Session> sessions=new WeakHashMap<>();
 AlertDialog approval;ProgressDialog progress;volatile Request pending;long serial;boolean closed;

 Translator(Activity activity,Host host){this.activity=activity;this.host=host;this.prefs=activity.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
 void showMenu(){
  if(closed||activity.isFinishing())return;
  new AlertDialog.Builder(activity).setTitle("网页翻译").setItems(new String[]{"翻译当前屏幕正文","翻译选中文字","恢复原文","翻译服务设置","打开 Microsoft / Bing 翻译","打开百度翻译"},(d,i)->{
   if(i==0)translatePage();else if(i==1)translateSelection();else if(i==2)restore();else if(i==3)showSettings();else if(i==4)website(BING_SITE,"Microsoft / Bing 翻译");else website(BAIDU_SITE,"百度翻译");
  }).setNegativeButton("取消",null).show();
 }
 void website(String url,String name){
  new AlertDialog.Builder(activity).setTitle(name).setMessage("仅打开官方翻译网站，不会自动传送网页地址或正文；你可以自行输入或粘贴想翻译的文字。网站能否使用取决于当地网络及服务规则。").setNegativeButton("取消",null).setPositiveButton("打开",(d,w)->{if(!closed&&!activity.isFinishing())host.openTranslationSite(url);}).show();
 }
 void translatePage(){start(false);}
 void translateSelection(){start(true);}
 void cancel(){
  serial++;Request old=pending;pending=null;if(old!=null)old.cancel();
  if(approval!=null){approval.dismiss();approval=null;}
  if(progress!=null){progress.dismiss();progress=null;}
 }
 void close(){closed=true;cancel();worker.shutdownNow();sessions.clear();}
 boolean current(Request r){
  if(closed||activity.isFinishing()||r==null||r.cancelled||pending!=r||r.sequence!=serial)return false;
  return currentDocument(r.web,r.token,r.url);
 }
 boolean currentDocument(WebView web,long token,String url){
  return !closed&&!activity.isFinishing()&&host.currentWebView()==web&&host.navigationToken()==token&&Objects.equals(web.getUrl(),url);
 }
 static boolean webPage(String url){return BrowserSecurity.isHttps(url);}
 static final class Config{
  final boolean china;final String key,region,target;
  Config(boolean c,String k,String r,String t){china=c;key=k;region=r;target=t;}
  String endpoint(){return china?CHINA:GLOBAL;}
  String service(){return china?"Azure 中国（世纪互联）":"Azure 全球";}
  static boolean validKey(String k){if(k==null||k.length()<8||k.length()>256)return false;for(int i=0;i<k.length();i++)if(k.charAt(i)<33||k.charAt(i)>126)return false;return true;}
  static boolean validRegion(boolean china,String r){if(r==null)return false;if(china)return r.equals("chinanorth")||r.equals("chinaeast2");return r.isEmpty()||r.matches("[a-z0-9]{1,32}")&&!r.startsWith("china");}
  static boolean validTarget(String t){return Arrays.asList(LANG_CODES).contains(t);}
  boolean valid(){return validKey(key)&&validRegion(china,region)&&validTarget(target);}
 }
 KeyStore keystore()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;}
 SecretKey key(boolean create)throws Exception{
  KeyStore ks=keystore();java.security.Key k=ks.getKey(KEY_ALIAS,null);
  if(k instanceof SecretKey)return (SecretKey)k;
  if(!create)throw new IOException("Missing encryption key");
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
    .setKeySize(256).setRandomizedEncryptionRequired(true).build());
  return gen.generateKey();
 }
 Config config(){
  String data=prefs.getString(PREF_DATA,""),iv=prefs.getString(PREF_IV,"");if(data.isEmpty()||iv.isEmpty())return null;
  byte[] clear=null;
  try{
   Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
   clear=c.doFinal(Base64.decode(data,Base64.NO_WRAP));JSONObject o=new JSONObject(new String(clear,StandardCharsets.UTF_8));
   Config cfg=new Config(o.getBoolean("china"),o.getString("key"),o.getString("region"),o.getString("target"));return cfg.valid()?cfg:null;
  }catch(Exception e){return null;}finally{if(clear!=null)Arrays.fill(clear,(byte)0);}
 }
 void saveConfig(Config cfg)throws Exception{
  if(!cfg.valid())throw new IOException("Invalid configuration");
  byte[] clear=new JSONObject().put("china",cfg.china).put("key",cfg.key).put("region",cfg.region).put("target",cfg.target).toString().getBytes(StandardCharsets.UTF_8);
  try{
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true));byte[] encoded=cipher.doFinal(clear);
   if(!prefs.edit().putString(PREF_IV,Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).putString(PREF_DATA,Base64.encodeToString(encoded,Base64.NO_WRAP)).commit())throw new IOException("Configuration not saved");
  }finally{Arrays.fill(clear,(byte)0);}
 }
 boolean clearConfig(){cancel();boolean cleared=prefs.edit().clear().commit();try{keystore().deleteEntry(KEY_ALIAS);}catch(Exception ignored){}return cleared;}
 int dp(float n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
 TextView label(String s){TextView t=new TextView(activity);t.setText(s);t.setTextSize(14);t.setPadding(0,dp(7),0,dp(4));return t;}
 void message(String s){if(!closed&&!activity.isFinishing())new AlertDialog.Builder(activity).setMessage(s).setPositiveButton("知道了",null).show();}
 void showSettings(){
  Config old=config();LinearLayout outer=new LinearLayout(activity);outer.setOrientation(1);outer.setPadding(dp(20),dp(8),dp(20),dp(8));
  ScrollView scroll=new ScrollView(activity);scroll.addView(outer);
  TextView info=label("请使用本人创建的 Azure Translator 资源密钥。全球与中国（世纪互联）账户及密钥不可混用；Microsoft 官方说明中国区世纪互联账户开通需中国法人主体、ICP 许可及中国境内实际经营存在；服务费用及网络可用性由 Microsoft 决定。仅在确认翻译后通过 HTTPS 发送所选文本。");outer.addView(info);
  outer.addView(label("服务区域"));
  Spinner cloud=new Spinner(activity);cloud.setAdapter(new ArrayAdapter<>(activity,android.R.layout.simple_spinner_dropdown_item,new String[]{"Azure 全球","Azure 中国（世纪互联）"}));cloud.setSelection(old!=null&&old.china?1:0);outer.addView(cloud);
  outer.addView(label("资源密钥"));
  EditText secret=new EditText(activity);secret.setSingleLine(true);secret.setSaveEnabled(false);secret.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);secret.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);secret.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);secret.setHint(old==null?"粘贴密钥":"已保存，留空则保留");secret.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(256)});outer.addView(secret);
  outer.addView(label("资源地区（全球资源可留空，中国区用 chinanorth 或 chinaeast2）"));
  EditText region=new EditText(activity);region.setSingleLine(true);region.setHint("如 eastus");region.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);region.setText(old!=null?old.region:"");region.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});outer.addView(region);
  outer.addView(label("翻译目标语言"));
  Spinner lang=new Spinner(activity);lang.setAdapter(new ArrayAdapter<>(activity,android.R.layout.simple_spinner_dropdown_item,LANG_NAMES));if(old!=null)lang.setSelection(Math.max(0,Arrays.asList(LANG_CODES).indexOf(old.target)));outer.addView(lang);
  AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("翻译服务").setView(scroll).setNegativeButton("取消",null).setNeutralButton("清除密钥",(d,w)->new AlertDialog.Builder(activity).setMessage("清除本机保存的翻译密钥与设置？不影响 Azure 资源。").setNegativeButton("取消",null).setPositiveButton("清除",(x,y)->{if(clearConfig())message("已清除。");else message("未能确认清除设置，请重试。");}).show()).setPositiveButton("保存",null).create();
  if(dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   boolean c=cloud.getSelectedItemPosition()==1;String k=secret.getText().toString().trim(),r=region.getText().toString().trim().toLowerCase(Locale.ROOT);
   if(k.isEmpty()&&old!=null&&old.china==c)k=old.key;
   Config cfg=new Config(c,k,r,LANG_CODES[lang.getSelectedItemPosition()]);
   if(!cfg.valid()){secret.setError("请检查密钥及地区");return;}
   try{saveConfig(cfg);secret.getText().clear();cancel();dialog.dismiss();Toast.makeText(activity,"已加密保存（尚未联网验证）",Toast.LENGTH_SHORT).show();}catch(Exception ex){message("未能将密钥安全保存，请重试。");}
  });
  dialog.setOnDismissListener(d->secret.getText().clear());
 }
 static final class Row{
  final JSONArray path;final String pathKey,text;final int start,end;
  Row(JSONArray p,String t,int s,int e){path=p;pathKey=p.toString();text=t;start=s;end=e;}
  String input(){return text.substring(start,end);}
 }
 static final class Applied{final Row row;final String translated;Applied(Row r,String t){row=r;translated=t;}}
 static final class Session{
  final long token;final String url,domUrl;final Map<String,Applied> applied=new LinkedHashMap<>();
  Session(long t,String u,String d){token=t;url=u;domUrl=d;}
  int chars(){int n=0;for(Applied a:applied.values())n+=a.row.text.length()+a.translated.length();return n;}
 }
 static final class Request{
  final WebView web;final long token,sequence;final String url;final boolean selected;final Config config;
  String domUrl="";volatile boolean cancelled;volatile HttpsURLConnection connection;
  Request(WebView w,long t,long s,String u,boolean select,Config c){web=w;token=t;sequence=s;url=u;selected=select;config=c;}
  void cancel(){cancelled=true;HttpsURLConnection c=connection;if(c!=null)c.disconnect();}
 }
 void start(boolean selected){
  if(closed||activity.isFinishing())return;Config cfg=config();if(cfg==null){
   new AlertDialog.Builder(activity).setTitle("需要翻译服务密钥").setMessage("内置翻译使用自己的 Azure Translator 密钥；也可以不配置密钥，打开 Microsoft / Bing 或百度官方翻译网站，手动输入文字。").setNegativeButton("取消",null).setNeutralButton("翻译网站",(d,w)->website(BING_SITE,"Microsoft / Bing 翻译")).setPositiveButton("设置",(d,w)->showSettings()).show();return;
  }
  WebView web=host.currentWebView();String url=web==null?null:web.getUrl();if(!webPage(url)){message("仅支持 HTTPS 网页中的正文翻译。");return;}
  if(!web.getSettings().getJavaScriptEnabled()){message("本页 JavaScript 已关闭，无法提取可见正文。可使用官方翻译网站手动输入。");return;}
  cancel();Request r=new Request(web,host.navigationToken(),serial,url,selected,cfg);pending=r;
  try{web.evaluateJavascript(EXTRACT_START+(selected?"true":"false")+EXTRACT_END,result->{if(current(r))extracted(r,result);});}catch(Exception ignored){finish(r,"无法读取当前网页正文。");}
 }
 static final String ALLOWED=
  "var noTags=/^(SCRIPT|STYLE|NOSCRIPT|TEMPLATE|INPUT|TEXTAREA|SELECT|OPTION|BUTTON|FORM|FIELDSET|LABEL|OUTPUT|IFRAME|OBJECT|EMBED|CANVAS|SVG)$/;"+
  "function allowed(n){for(var e=n.parentElement;e;e=e.parentElement){if(noTags.test(e.tagName)||e.isContentEditable||e.hasAttribute('contenteditable')||e.hasAttribute('hidden')||e.hasAttribute('inert')||e.getAttribute('aria-hidden')==='true'||/^(textbox|password|combobox|searchbox)$/.test(e.getAttribute('role')||''))return false;var s=getComputedStyle(e);if(s.display==='none'||s.visibility==='hidden'||s.visibility==='collapse'||parseFloat(s.opacity)<=0.01||s.contentVisibility==='hidden')return false;}return true;}"+
  "function onScreen(n,start,end){var r=document.createRange();r.setStart(n,start);r.setEnd(n,end);var rects=r.getClientRects();for(var i=0;i<rects.length&&i<40;i++){var x=rects[i],l=Math.max(0,x.left),t=Math.max(0,x.top),rr=Math.min(window.innerWidth,x.right),bb=Math.min(window.innerHeight,x.bottom);for(var e=n.parentElement;e&&rr-l>1&&bb-t>1;e=e.parentElement){var st=getComputedStyle(e),b=e.getBoundingClientRect();if(st.clip&&st.clip!=='auto'&&st.position!=='static'&&(b.width<=2||b.height<=2)){rr=l;break;}if(/hidden|scroll|auto|clip/.test(st.overflowX)){l=Math.max(l,b.left);rr=Math.min(rr,b.right);}if(/hidden|scroll|auto|clip/.test(st.overflowY)){t=Math.max(t,b.top);bb=Math.min(bb,b.bottom);}}if(rr-l>1&&bb-t>1)return true;}return false;}"+
  "function pathOf(n){var out=[];while(n!==document.body&&n.parentNode&&out.length<64){var p=n.parentNode,i=0,x=n;while(x.previousSibling&&i<100000){i++;x=x.previousSibling;}if(i>=100000)return null;out.unshift(i);n=p;}return n===document.body?out:null;}"+
  "function nodeAt(path){var n=document.body;for(var i=0;n&&i<path.length;i++){var x=path[i];if(x<0||Math.floor(x)!==x||x>=n.childNodes.length)return null;n=n.childNodes[x];}return n&&n.nodeType===3?n:null;}";
 static final String EXTRACT_START="(function(selected){try{"+ALLOWED+
  "if(!document.body)return null;var range=null;if(selected){var s=window.getSelection();if(!s||s.rangeCount!==1||s.isCollapsed)return {url:location.href,rows:[],limited:false};range=s.getRangeAt(0);if(!document.body.contains(range.commonAncestorContainer))return null;}"+
  "var walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null,false),n,rows=[],total=0,seen=0,limited=false,beg=Date.now();"+
  "while(n=walker.nextNode()){if(++seen>16000||Date.now()-beg>500){limited=true;break;}var t=n.nodeValue||'';if(!t.trim()||t.length>2500){if(t.length>2500&&allowed(n)&&onScreen(n,0,Math.min(t.length,2500)))limited=true;continue;}if(!allowed(n))continue;var a=0,b=t.length;if(selected){if(!range.intersectsNode(n))continue;if(range.startContainer===n)a=range.startOffset;if(range.endContainer===n)b=range.endOffset;}if(a<0||b>t.length||a>=b||!t.slice(a,b).trim()||!onScreen(n,a,b))continue;var p=pathOf(n);if(!p)continue;if(rows.length>=160||total+b-a>12000){limited=true;break;}rows.push({path:p,text:t,start:a,end:b});total+=b-a;}"+
  "return {url:location.href,rows:rows,limited:limited};}catch(e){return null;}})(";
 static final String EXTRACT_END=")";
 void extracted(Request r,String json){
  try{
   if(json==null||json.length()>MAX_RESPONSE)throw new JSONException("response");
   JSONObject obj=new JSONObject(json);r.domUrl=obj.getString("url");if(!webPage(r.domUrl)||r.domUrl.length()>8192)throw new JSONException("url");JSONArray list=obj.getJSONArray("rows");
   List<Row> rows=new ArrayList<>();Set<String> seen=new HashSet<>();int total=0;boolean limited=obj.optBoolean("limited",false);Session session=sessions.get(r.web);
   if(session!=null&&(session.token!=r.token||!session.url.equals(r.url)||!session.domUrl.equals(r.domUrl))){sessions.remove(r.web);session=null;}
   if(!r.selected&&session!=null&&(session.applied.size()>=MAX_RESTORE||session.chars()>=MAX_RESTORE_CHARS-1000)){finish(r,"本页恢复记录已达上限。请先恢复原文再继续翻译。");return;}
   for(int i=0;i<list.length()&&rows.size()<MAX_NODES;i++){
    JSONObject o=list.getJSONObject(i);JSONArray path=o.getJSONArray("path");String text=o.getString("text");int start=o.getInt("start"),end=o.getInt("end");
    if(path.length()==0||path.length()>64||text.length()>MAX_NODE||start<0||end>text.length()||start>=end||!r.selected&&(start!=0||end!=text.length()))continue;
    for(int x=0;x<path.length();x++)if(path.getInt(x)<0||path.getInt(x)>100000)throw new JSONException("path");
    Row row=new Row(path,text,start,end);if(!seen.add(row.pathKey)||row.input().trim().isEmpty())continue;
    Applied prev=session==null?null:session.applied.get(row.pathKey);if(!r.selected&&prev!=null&&prev.translated.equals(text))continue;
    if(!r.selected&&session!=null&&session.applied.size()+rows.size()>=MAX_RESTORE){limited=true;break;}if(total+row.input().length()>MAX_TEXT){limited=true;break;}if(!r.selected&&session!=null&&session.chars()+(total+row.input().length())*5>MAX_RESTORE_CHARS){limited=true;break;}total+=row.input().length();rows.add(row);
   }
   if(rows.isEmpty()){finish(r,r.selected?"未选中可见正文，请长按文字选择后再试。":"当前屏幕没有未翻译的可见正文。可滚动到其他位置再试。");return;}
   confirm(r,rows,total,limited);
  }catch(Exception e){finish(r,"无法安全读取可见正文。");}
 }
 void confirm(Request r,List<Row> rows,int total,boolean limited){
  if(!current(r))return;LinearLayout panel=new LinearLayout(activity);panel.setOrientation(1);panel.setPadding(dp(18),dp(8),dp(18),dp(8));
  panel.addView(label("将下列 "+total+" 个字符发送至 "+r.config.service()+" 的官方 HTTPS 翻译服务（可能计费），目标："+r.config.target+"。仅发送文字；密钥仅经 HTTPS 作为官方接口鉴权，不传入网页，不发送网址、表单内容或 Cookie。"+(limited?" 本次仅提取限额内的可见文字。":"")+" 请先检查，不要提交私人或敏感资料。"));
  ScrollView scroll=new ScrollView(activity);TextView preview=new TextView(activity);preview.setTextSize(14);StringBuilder all=new StringBuilder();for(Row row:rows){if(all.length()>0)all.append("\n");all.append(row.input());}preview.setText(all.toString());preview.setTextIsSelectable(true);scroll.addView(preview);panel.addView(scroll,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(230)));
  approval=new AlertDialog.Builder(activity).setTitle("确认发送翻译").setView(panel).setNegativeButton("取消",(d,w)->{if(current(r))cancel();}).setPositiveButton("确认翻译",(d,w)->{approval=null;if(current(r))send(r,rows);}).create();
  approval.setOnCancelListener(d->{if(current(r))cancel();});approval.show();
 }
 void send(Request r,List<Row> rows){
  if(!current(r))return;
  progress=new ProgressDialog(activity);progress.setMessage("正在翻译…");progress.setCancelable(true);progress.setOnCancelListener(d->{if(current(r))cancel();});progress.show();
  try{worker.execute(()->{try{List<String> input=new ArrayList<>();for(Row row:rows)input.add(row.input());List<String> result=translate(r,input);activity.runOnUiThread(()->{if(current(r))translated(r,rows,result);});}
   catch(Exception e){final String msg=e instanceof StatusException?((StatusException)e).safe:"翻译请求失败，请检查网络、密钥及地区。";activity.runOnUiThread(()->{if(current(r))finish(r,msg);});}});}
  catch(RejectedExecutionException e){finish(r,"翻译已取消。");}
 }
 static final class StatusException extends IOException{final String safe;StatusException(String message){super("Translation failed");safe=message;}}
 static String errorFor(int status){if(status==401||status==403)return "翻译服务拒绝请求，请检查对应地区的密钥及权限。";if(status==429)return "翻译服务达到额度或频率限制，请稍后重试。";if(status>=500)return "翻译服务暂时不可用。";return "翻译服务返回 HTTP "+status+"。";}
 static URL endpoint(Config c)throws Exception{if(!c.valid())throw new IOException("Configuration");return new URL(c.endpoint()+"?api-version=3.0&to="+c.target);}
 static JSONArray requestBody(List<String> list)throws JSONException{
  JSONArray arr=new JSONArray();int total=0;if(list.isEmpty()||list.size()>MAX_NODES)throw new JSONException("Count");
  for(String s:list){if(s==null||s.length()>MAX_NODE||s.trim().isEmpty()||(total+=s.length())>MAX_TEXT)throw new JSONException("Limit");arr.put(new JSONObject().put("Text",s));}return arr;
 }
 static List<String> responseBody(String json,int size,String target)throws JSONException{
  JSONArray a=new JSONArray(json);if(a.length()!=size)throw new JSONException("Count");List<String> out=new ArrayList<>();int total=0;
  for(int i=0;i<a.length();i++){JSONArray t=a.getJSONObject(i).getJSONArray("translations");if(t.length()!=1)throw new JSONException("Translation");JSONObject o=t.getJSONObject(0);String text=o.getString("text");if(!o.getString("to").equalsIgnoreCase(target)||text.trim().isEmpty()||text.length()>MAX_NODE*4||(total+=text.length())>MAX_TEXT*4)throw new JSONException("Translation");out.add(text);}return out;
 }
 static List<String> translate(Request r,List<String> text)throws Exception{
  if(r.cancelled)throw new IOException("Cancelled");byte[] body=requestBody(text).toString().getBytes(StandardCharsets.UTF_8);
  HttpsURLConnection c=(HttpsURLConnection)endpoint(r.config).openConnection();r.connection=c;
  try{
   if(r.cancelled)throw new IOException("Cancelled");
   c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(10000);c.setReadTimeout(18000);c.setRequestMethod("POST");c.setDoOutput(true);
   c.setRequestProperty("Content-Type","application/json; charset=UTF-8");c.setRequestProperty("Accept","application/json");c.setRequestProperty("Ocp-Apim-Subscription-Key",r.config.key);if(!r.config.region.isEmpty())c.setRequestProperty("Ocp-Apim-Subscription-Region",r.config.region);
   c.setRequestProperty("Cookie","");c.setFixedLengthStreamingMode(body.length);try(OutputStream out=c.getOutputStream()){if(r.cancelled)throw new IOException("Cancelled");out.write(body);}
   int status=c.getResponseCode();if(status!=200)throw new StatusException(errorFor(status));
   ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;try(InputStream in=c.getInputStream()){while((n=in.read(b))!=-1){if(r.cancelled||out.size()+n>MAX_RESPONSE)throw new IOException("Response limit");out.write(b,0,n);}}
   if(r.cancelled)throw new IOException("Cancelled");return responseBody(new String(out.toByteArray(),StandardCharsets.UTF_8),text.size(),r.config.target);
  }finally{Arrays.fill(body,(byte)0);c.disconnect();r.connection=null;}
 }
 static String jsJson(Object o){return o.toString().replace("\u2028","\\u2028").replace("\u2029","\\u2029");}
 static String jsQuote(String s){return jsJson(JSONObject.quote(s));}
 static final String APPLY="(function(url,rows,restore){try{"+ALLOWED+
  "if(location.href!==url||!document.body)return [];var ok=[];for(var i=0;i<rows.length;i++){try{var row=rows[i],n=nodeAt(row.path);if(!n||n.nodeValue!==row.from||!allowed(n))continue;if(!restore&&!onScreen(n,0,n.length))continue;n.nodeValue=row.to;ok.push(i);}catch(ignored){}}return ok;}catch(e){return [];}})(";
 void translated(Request r,List<Row> rows,List<String> result){
  if(!current(r))return;if(progress!=null){progress.dismiss();progress=null;}
  if(r.selected){StringBuilder out=new StringBuilder();for(String s:result){if(out.length()>0)out.append("\n");out.append(s);}pending=null;String translated=out.toString();new AlertDialog.Builder(activity).setTitle("选中文字译文").setMessage(translated).setNegativeButton("关闭",null).setPositiveButton("复制译文",(d,w)->{ClipboardManager cb=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);if(cb!=null)cb.setPrimaryClip(ClipData.newPlainText("翻译",translated));}).show();return;}
  try{
   JSONArray data=new JSONArray();for(int i=0;i<rows.size();i++)data.put(new JSONObject().put("path",rows.get(i).path).put("from",rows.get(i).text).put("to",result.get(i)));
   Session found=sessions.get(r.web);if(found==null||found.token!=r.token||!found.domUrl.equals(r.domUrl)){found=new Session(r.token,r.url,r.domUrl);sessions.put(r.web,found);}final Session session=found;int needed=session.chars();for(int i=0;i<rows.size();i++)needed+=rows.get(i).text.length()+result.get(i).length();if(needed>MAX_RESTORE_CHARS){finish(r,"本页恢复记录已达上限，未修改页面。请先恢复原文再继续。");return;}
   // Register reversible operations before evaluating JS; a navigation/cancel after
   // the renderer changes text but before its callback cannot lose the original.
   final List<Applied> planned=new ArrayList<>();for(int i=0;i<rows.size();i++){Row row=rows.get(i);Applied a=new Applied(row,result.get(i));planned.add(a);session.applied.put(row.pathKey,a);}
   r.web.evaluateJavascript(APPLY+jsQuote(r.domUrl)+","+jsJson(data)+",false)",done->{if(!current(r))return;Set<Integer> applied=new HashSet<>();boolean valid=false;try{JSONArray indices=new JSONArray(done);for(int i=0;i<indices.length();i++){int idx=indices.getInt(i);if(idx>=0&&idx<rows.size())applied.add(idx);}valid=true;}catch(Exception ignored){}
    if(valid)for(int i=0;i<planned.size();i++){Applied a=planned.get(i);if(!applied.contains(i)&&session.applied.get(a.row.pathKey)==a)session.applied.remove(a.row.pathKey);}if(session.applied.isEmpty())sessions.remove(r.web);pending=null;Toast.makeText(activity,applied.size()>0?"已翻译 "+applied.size()+" 段正文，可从菜单恢复原文":"页面内容已变化；若仍有译文，可尝试恢复原文。",Toast.LENGTH_LONG).show();});
  }catch(Exception e){finish(r,"不能安全应用译文。");}
 }
 void restore(){
  if(closed)return;cancel();WebView web=host.currentWebView();Session session=web==null?null:sessions.get(web);
  if(session==null||session.applied.isEmpty()){message("没有本次可恢复译文。若页面仍显示译文，可刷新网页恢复原始内容。");return;}
  if(!currentDocument(web,session.token,session.url)||!web.getSettings().getJavaScriptEnabled()){sessions.remove(web);message("网页已变化，请刷新网页恢复原始内容。");return;}
  try{List<Applied> remembered=new ArrayList<>(session.applied.values());JSONArray data=new JSONArray();for(Applied a:remembered)data.put(new JSONObject().put("path",a.row.path).put("from",a.translated).put("to",a.row.text));
   final long generation=serial;web.evaluateJavascript(APPLY+jsQuote(session.domUrl)+","+jsJson(data)+",true)",done->{if(generation!=serial||!currentDocument(web,session.token,session.url))return;int count=0;try{JSONArray ids=new JSONArray(done);Set<Integer> seen=new HashSet<>();for(int i=0;i<ids.length();i++){int idx=ids.getInt(i);if(idx>=0&&idx<remembered.size()&&seen.add(idx)){session.applied.remove(remembered.get(idx).row.pathKey);count++;}}}catch(Exception ignored){}if(session.applied.isEmpty())sessions.remove(web);Toast.makeText(activity,session.applied.isEmpty()?"已恢复原文":"已恢复 "+count+" 段；网页变化部分请刷新恢复。",Toast.LENGTH_LONG).show();});
  }catch(Exception e){message("无法恢复变化后的页面，请刷新网页。");}
 }
 void finish(Request r,String error){if(!current(r))return;pending=null;if(progress!=null){progress.dismiss();progress=null;}if(approval!=null){approval.dismiss();approval=null;}message(error);}
}

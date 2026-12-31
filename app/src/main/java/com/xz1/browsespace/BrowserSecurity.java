package com.xz1.browsespace;

import java.net.URI;
import java.util.Locale;

/** Pure navigation and download boundary used by the Android entry points. */
final class BrowserSecurity {
 private BrowserSecurity(){}
 static boolean isHttps(String raw){try{requireHttps(raw);return true;}catch(Exception e){return false;}}
 static String requireHttps(String raw){String u=UrlEngine.canonical(raw);if(!u.startsWith("https://"))throw new IllegalArgumentException("此版本仅打开安全 HTTPS 网页，纯 HTTP 网站不支持。请尝试 HTTPS 地址。");return u;}
 /** Only generic HTTP(S) VIEW links are accepted. HTTP is upgraded locally and never requested in clear text. */
 static String externalLink(String raw){String u=UrlEngine.canonical(raw);if(u.startsWith("http://"))u="https://"+u.substring(7);return requireHttps(u);}
 static String externalScheme(String raw,boolean userGesture){if(!userGesture||raw==null||raw.length()>2048||!UrlEngine.safeText(raw)||raw.indexOf(':')<1)return "";String scheme=raw.substring(0,raw.indexOf(':')).toLowerCase(Locale.ROOT);return scheme.equals("tel")||scheme.equals("mailto")||scheme.equals("geo")?scheme:"";}
 static String redirect(String from,String location){if(location==null||location.length()>UrlEngine.MAX_URL||!UrlEngine.safeText(location))throw new IllegalArgumentException("无效的下载跳转");return requireHttps(URI.create(requireHttps(from)).resolve(location).toString());}
 static boolean sameOrigin(String a,String b){try{URI x=URI.create(requireHttps(a)),y=URI.create(requireHttps(b));int xp=x.getPort()<0?443:x.getPort(),yp=y.getPort()<0?443:y.getPort();return x.getHost().equalsIgnoreCase(y.getHost())&&xp==yp;}catch(Exception e){return false;}}
 static String safeMime(String value){String s=value==null?"":value.split(";",2)[0].trim();return s.matches("[a-zA-Z0-9!#$&^_.+-]+/[a-zA-Z0-9!#$&^_.+-]+")?s:"application/octet-stream";}
 static String safeName(String value){StringBuilder b=new StringBuilder();if(value!=null)for(int i=0;i<value.length()&&b.length()<256;){int c=value.codePointAt(i);i+=Character.charCount(c);int type=Character.getType(c);if(Character.isISOControl(c)||type==Character.FORMAT||type==Character.SURROGATE||"/\\:*?\"<>|".indexOf(c)>=0)b.append('_');else b.appendCodePoint(c);}String name=b.toString().trim();while(name.startsWith("."))name=name.substring(1);if(name.isEmpty())name="下载文件";if(name.length()>120){int dot=name.lastIndexOf('.');String extension=dot>0&&name.length()-dot<=12?name.substring(dot):"";int cut=120-extension.length();if(cut>0&&Character.isHighSurrogate(name.charAt(cut-1)))cut--;name=name.substring(0,cut)+extension;}return name;}
}

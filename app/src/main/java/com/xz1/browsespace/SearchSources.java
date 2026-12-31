package com.xz1.browsespace;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Explicit HTTPS provider mappings and opt-in local inference from a copied example result URL. */
public final class SearchSources {
    private SearchSources(){}
    public static final String EXAMPLE="lanjiansearchtest";
    public static final int MAX_SAVED=12;
    private static final String[][] KNOWN={
        {"必应 · 中国",UrlEngine.BING_CN,"cn.bing.com"},
        {"必应", "https://www.bing.com/search?q={query}","bing.com","www.bing.com"},
        {"百度",UrlEngine.BAIDU,"baidu.com","www.baidu.com","m.baidu.com"},
        {"搜狗",UrlEngine.SOGOU,"sogou.com","www.sogou.com","m.sogou.com"},
        {"Google",UrlEngine.GOOGLE,"google.com","www.google.com"},
        {"DuckDuckGo","https://duckduckgo.com/?q={query}","duckduckgo.com","www.duckduckgo.com"},
        {"360 搜索","https://www.so.com/s?q={query}","so.com","www.so.com","m.so.com"},
        {"Yandex","https://yandex.com/search/?text={query}","yandex.com","www.yandex.com"},
        {"Brave Search","https://search.brave.com/search?q={query}","search.brave.com"}
    };
    public static List<String> defaults(){List<String> out=new ArrayList<>();for(String[] s:KNOWN)out.add(s[1]);return out;}
    public static String label(String template){
        for(String[] item:KNOWN)if(item[1].equals(template))return item[0];
        if(!UrlEngine.validTemplate(template))return "自定义";
        try{return URI.create(template.replace("{query}","test")).getHost();}catch(Exception e){return "自定义";}
    }
    private static IllegalArgumentException missing(){return new IllegalArgumentException("本站没有预设。请先在该网站搜索 lanjiansearchtest，复制结果页的完整 HTTPS 网址到这里。");}
    public static String fromInput(String raw){
        if(raw==null||raw.length()>UrlEngine.MAX_INPUT||!UrlEngine.safeText(raw))throw new IllegalArgumentException("请输入有效的 HTTPS 网址");
        String s=raw.trim();if(s.isEmpty())throw new IllegalArgumentException("请输入搜索网站网址");
        if(!s.contains("://"))s="https://"+s;
        if(s.contains("{query}")){if(!UrlEngine.validTemplate(s))throw new IllegalArgumentException("无效的 HTTPS 搜索模板");return s;}
        String url=UrlEngine.canonical(s);
        if(!url.startsWith("https://"))throw new IllegalArgumentException("仅支持 HTTPS 安全网址");
        URI uri=URI.create(url);
        if(uri.getPort()==-1)for(String[] item:KNOWN)for(int i=2;i<item.length;i++)if(item[i].equals(uri.getHost()))return item[1];
        String query=uri.getRawQuery();if(query==null)throw missing();
        String match=null;Set<String> seen=new HashSet<>();
        for(String p:query.split("&",-1)){
            int i=p.indexOf('=');if(i<=0)continue;String key=p.substring(0,i),value=p.substring(i+1);
            String decodedKey=decode(key);
            if(!seen.add(decodedKey))throw new IllegalArgumentException("结果网址含重复参数，请使用明确的 {query} 模板");
            if(EXAMPLE.equals(decode(value))){
                if(match!=null||!decodedKey.matches("[A-Za-z0-9_.~-]{1,64}"))throw new IllegalArgumentException("无法唯一识别搜索词，请使用明确的 {query} 模板");
                match=key;
            }
        }
        if(match==null)throw missing();
        // Do not persist result-page fragments, analytics, session IDs, or unrelated query params.
        String template="https://"+uri.getRawAuthority()+uri.getRawPath()+"?"+match+"={query}";
        if(!UrlEngine.validTemplate(template))throw missing();
        return template;
    }
    private static String decode(String s){try{return URLDecoder.decode(s,StandardCharsets.UTF_8.name());}catch(Exception e){throw new IllegalArgumentException("搜索网址编码无效");}}
    public static List<String> entries(Set<String> saved,String selected){
        List<String> out=defaults();TreeSet<String> sorted=new TreeSet<>();if(saved!=null)for(String s:saved)if(UrlEngine.validTemplate(s)&&!out.contains(s))sorted.add(s);
        if(UrlEngine.validTemplate(selected)&&!out.contains(selected)){out.add(selected);sorted.remove(selected);}
        for(String s:sorted){if(out.size()>=KNOWN.length+MAX_SAVED)break;out.add(s);}
        return out;
    }
}

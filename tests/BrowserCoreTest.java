package com.xz1.browsespace;
import java.util.*;
import java.nio.charset.StandardCharsets;
public final class BrowserCoreTest {
    static int count=0;
    static void ok(boolean b){if(!b)throw new AssertionError("check "+count);count++;}
    static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError("check "+count+" expected "+b+" got "+a);count++;}
    static void rejects(Runnable action){try{action.run();throw new AssertionError("expected rejection "+count);}catch(IllegalArgumentException expected){count++;}}
    public static void main(String[] args){
        eq(UrlEngine.resolve("example.com",UrlEngine.BING_CN),"https://example.com/");
        eq(UrlEngine.resolve("www.Example.COM:8443/你好?q=a",UrlEngine.BING_CN),"https://www.example.com:8443/%E4%BD%A0%E5%A5%BD?q=a");
        eq(UrlEngine.resolve("localhost:8080",UrlEngine.BING_CN),"https://localhost:8080/");
        eq(UrlEngine.resolve("127.0.0.1:80",UrlEngine.BING_CN),"https://127.0.0.1:80/");
        eq(UrlEngine.resolve("[::1]:443/test",UrlEngine.BING_CN),"https://[::1]/test");
        eq(UrlEngine.canonical("HTTP://EXAMPLE.COM.:80?x=y"),"http://example.com/?x=y");
        eq(UrlEngine.canonical("https://例子.测试/"),"https://xn--fsqu00a.xn--0zwm56d/");
        eq(UrlEngine.resolve("例子。测试",UrlEngine.BING_CN),"https://xn--fsqu00a.xn--0zwm56d/");
        eq(UrlEngine.resolve("中文 + &?# %",UrlEngine.BING_CN),"https://cn.bing.com/search?q=%E4%B8%AD%E6%96%87%20%2B%20%26%3F%23%20%25");
        ok(UrlEngine.validTemplate(UrlEngine.BING_CN));ok(UrlEngine.validTemplate(UrlEngine.BAIDU));ok(UrlEngine.validTemplate(UrlEngine.SOGOU));ok(UrlEngine.validTemplate(UrlEngine.GOOGLE));
        eq(UrlEngine.search("form+test","https://example.test/search/{query}"),"https://example.test/search/form%2Btest");
        for(String s:Arrays.asList("javascript:alert(1)","file:///data/private","content://provider/path","data:text/plain,hello","intent://example.com","ftp://example.com","mailto:x@y.com","https:example.com","http:///example.com","//example.com/path","https://user:pass@example.com","https://user%40evil.example/","https://example.com\\@evil.example","https://example.com\n/","https://example.com\r","https://example.com/\u0000","https://xn--example.com:0/","https://example.com:65536/","https://[zzz]/","https://[fe80::1%25eth0]/","https://127.1/","https://0177.0.0.1/","https://0x7f000001/","https://2130706433/","https://foo..example/","https://-foo.example/","https://example.com/%GG","https://example.com /","https://example.com:")) rejects(()->UrlEngine.resolve(s,UrlEngine.BING_CN));
        for(String s:Arrays.asList("http://example.com/?q={query}","https://example.com/?q=none","https://example.com/?a={query}&b={query}","https://{query}.example.com/","https://example.com/#{query}","https://user@host.example/?q={query}","javascript:{query}","https://example.com/?q={query}\n"))ok(!UrlEngine.validTemplate(s));
        BrowserData data=new BrowserData();eq(data.tabs().size(),1);eq(data.activeTab().url,"");
        String first=data.activeTab().id;ok(data.updateTab(first,"https://example.com","  Hello\n\u202eWorld"));eq(data.activeTab().title,"HelloWorld");
        data.visit("HTTPS://EXAMPLE.COM","One");data.visit("https://example.com/","Two");eq(data.history().size(),1);eq(data.history().get(0).title,"Two");
        ok(data.toggleBookmark("https://example.com","一"));ok(data.bookmarked("https://example.com/"));ok(!data.toggleBookmark("https://example.com/","一"));ok(!data.bookmarked("https://example.com"));
        ok(data.bookmark("https://example.com","一"));ok(!data.bookmark("https://example.com","一"));rejects(()->data.visit("about:blank","none"));eq(data.history().size(),1);
        for(int i=0;i<11;i++)data.openTab("https://example.com/"+i);eq(data.tabs().size(),12);ok(data.selectTab(first));String oldest=data.tabs().get(1).id;String newest=data.openTab("https://example.com/new").id;ok(data.tab(oldest)==null);ok(data.tab(first)!=null);eq(data.activeTab().id,newest);
        BrowserData restored=BrowserData.decode(data.encode());eq(restored.tabs().size(),12);eq(restored.activeTab().id,newest);eq(restored.history().size(),1);eq(restored.bookmarks().size(),1);eq(restored.bookmarks().get(0).title,"一");ok(restored.closeTab(newest));ok(!restored.activeTab().id.equals(newest));restored.clearTabs();eq(restored.tabs().size(),1);eq(restored.activeTab().url,"");ok(restored.closeTab(restored.activeTab().id));eq(restored.tabs().size(),1);
        for(int i=0;i<330;i++)restored.visit("https://example.com/"+i,"test");eq(restored.history().size(),300);eq(restored.history().get(0).url,"https://example.com/329");restored.clearHistory();eq(restored.history().size(),0);
        String bad=Base64.getUrlEncoder().withoutPadding().encodeToString("javascript:alert(1)".getBytes(StandardCharsets.UTF_8));String encoded=restored.encode()+"H\t1\t"+bad+"\t\nB\t1\t"+bad+"\t\n";BrowserData decoded=BrowserData.decode(encoded);eq(decoded.history().size(),0);eq(decoded.bookmarks().size(),1);eq(BrowserData.decode("junk").tabs().size(),1);eq(BrowserData.decode(null).tabs().size(),1);
        StringBuilder title=new StringBuilder();for(int i=0;i<300;i++)title.append("😀");eq(BrowserData.title(title.toString()).length(),256);
        System.out.println("BrowserCore "+count+" URL/security/state checks passed.");
    }
}

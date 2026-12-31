package com.xz1.browsespace;
import java.util.*;
public class SearchSourcesTest {
 static int n;
 static void eq(String want,String actual){n++;if(!want.equals(actual))throw new AssertionError(want+" != "+actual);}
 static void yes(boolean result){n++;if(!result)throw new AssertionError("false");}
 static void reject(String s){n++;try{SearchSources.fromInput(s);}catch(IllegalArgumentException expected){return;}throw new AssertionError("accepted "+s);}
 public static void main(String[] args){
  eq(UrlEngine.BAIDU,SearchSources.fromInput("www.baidu.com"));
  eq(UrlEngine.BAIDU,SearchSources.fromInput("https://m.baidu.com/"));
  eq(UrlEngine.BING_CN,SearchSources.fromInput("CN.BING.COM"));
  eq("https://www.bing.com/search?q={query}",SearchSources.fromInput("bing.com"));
  eq(UrlEngine.GOOGLE,SearchSources.fromInput("https://google.com"));
  eq(UrlEngine.SOGOU,SearchSources.fromInput("https://www.sogou.com/"));
  eq("https://www.so.com/s?q={query}",SearchSources.fromInput("so.com"));
  eq("https://duckduckgo.com/?q={query}",SearchSources.fromInput("duckduckgo.com"));
  eq("https://yandex.com/search/?text={query}",SearchSources.fromInput("https://yandex.com/"));
  eq("https://search.brave.com/search?q={query}",SearchSources.fromInput("https://search.brave.com"));
  String custom=SearchSources.fromInput("https://search.example/find?session=PRIVATE&words=lanjiansearchtest&track=PRIVATE#other");
  eq("https://search.example/find?words={query}",custom);
  eq("search.example",SearchSources.label(custom));
  eq("https://search.example/find?words=%E6%B5%8B%E8%AF%95%20%26",UrlEngine.search("测试 &",custom));
  eq("https://example.org/search?q={query}&lang=zh",SearchSources.fromInput("https://example.org/search?q={query}&lang=zh"));
  eq("https://example.org/search?q={query}",SearchSources.fromInput("example.org/search?q=%6Canjiansearchtest"));
  for(String t:SearchSources.defaults()){yes(UrlEngine.validTemplate(t));yes(UrlEngine.search("a & b",t).contains("a%20%26%20b"));}
  for(String s:new String[]{"","http://google.com","file:///tmp","javascript:alert(1)","https://www.baidu.com.evil","https://www.google.com@evil.com","https://unknown.example","https://example.org/?q=other","https://unknown.example/?q=lanjiansearchtest&other=lanjiansearchtest","https://unknown.example/?q=lanjiansearchtest&q=other","https://unknown.example/?%71=lanjiansearchtest&q=x","https://unknown.example/#q=lanjiansearchtest","https://{query}.example.org/","https://unknown.example/?foo=prefixlanjiansearchtest","https://unknown.example/?%0a=lanjiansearchtest","https://unknown.example/?q=lanjiansearchtest%00","https://unknown.example/?q={query}&x={query}","https://unknown.example/?q=x#{query}"})reject(s);
  Set<String> saved=new HashSet<>();saved.add(custom);saved.add("javascript:alert(1)");saved.add(UrlEngine.GOOGLE);
  String old="https://old.example/s?q={query}";
  List<String> entries=SearchSources.entries(saved,old);yes(entries.contains(custom));yes(entries.contains(old));yes(!entries.contains("javascript:alert(1)"));yes(Collections.frequency(entries,UrlEngine.GOOGLE)==1);
  for(int i=0;i<25;i++)saved.add("https://s"+i+".example/?q={query}");
  yes(SearchSources.entries(saved,old).size()==SearchSources.defaults().size()+SearchSources.MAX_SAVED);
  System.out.println(n+" search-source checks passed");
 }
}

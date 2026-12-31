package com.xz1.browsespace;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
public final class TranslatorTest {
 static int checks;static void check(boolean condition,String what){if(!condition)throw new AssertionError(what);checks++;}
 public static void main(String[] args)throws Exception{
  Translator.Config g=new Translator.Config(false,"fixture-00000000","eastus","zh-Hans"),c=new Translator.Config(true,"fixture-00000000","chinaeast2","en");
  check(g.valid()&&c.valid(),"official settings");
  check(Translator.endpoint(g).toString().equals("https://api.cognitive.microsofttranslator.com/translate?api-version=3.0&to=zh-Hans"),"global HTTPS");
  check(Translator.endpoint(c).toString().equals("https://api.translator.azure.cn/translate?api-version=3.0&to=en"),"China HTTPS");
  check(Translator.Config.validRegion(false,""),"global no region");
  check(!Translator.Config.validRegion(true,"")&&!Translator.Config.validRegion(true,"eastus")&&!Translator.Config.validRegion(false,"chinanorth"),"separate regional resources");
  check(!Translator.Config.validTarget("en&evil=true")&&!Translator.Config.validRegion(false,"bad\r\nheader"),"query/header injection denied");
  check(!Translator.Config.validKey("bad\r\nheader")&&!Translator.Config.validKey("   example")&&!Translator.Config.validKey(""),"key injection denied");
  check(!Translator.webPage("file:///data/private")&&!Translator.webPage("javascript:test")&&!Translator.webPage("about:blank")&&!Translator.webPage("http://fixture.invalid/"),"only web pages");
  check(Translator.webPage("https://fixture.invalid"),"web URL");
  check(!Translator.BING_SITE.contains("?")&&!Translator.BAIDU_SITE.contains("?"),"no input in fallback URL");
  check(!Translator.errorFor(401).contains("fixture"),"status only");
  check(Translator.MAX_TEXT<50000&&Translator.MAX_NODES<1000,"below documented API limits");
  if(args.length>0){Path out=Paths.get(args[0]);Files.write(out.resolve("extract-page.js"),(Translator.EXTRACT_START+"false"+Translator.EXTRACT_END).getBytes(StandardCharsets.UTF_8));Files.write(out.resolve("extract-selection.js"),(Translator.EXTRACT_START+"true"+Translator.EXTRACT_END).getBytes(StandardCharsets.UTF_8));Files.write(out.resolve("apply-prefix.js"),Translator.APPLY.getBytes(StandardCharsets.UTF_8));}
  System.out.println(checks+" pure translation checks passed");
 }
}

package com.xz1.browsespace;
import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/** Only canonical HTTP(S) addresses may leave the address-bar or saved data model. */
public final class UrlEngine {
    private UrlEngine(){}
    public static final String BING_CN="https://cn.bing.com/search?q={query}";
    public static final String BAIDU="https://www.baidu.com/s?wd={query}";
    public static final String SOGOU="https://www.sogou.com/web?query={query}";
    public static final String GOOGLE="https://www.google.com/search?q={query}";
    public static final int MAX_URL=4096, MAX_INPUT=2048;
    private static final Pattern SCHEME=Pattern.compile("^[A-Za-z][A-Za-z0-9+.-]*:.*",Pattern.DOTALL);
    private static final String MARKER="BROWSESPACEQUERYTOKEN8F2";
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("无效或不安全的网址");}
    static boolean safeText(String input){
        if(input==null)return false;
        for(int i=0;i<input.length();){int c=input.codePointAt(i);int type=Character.getType(c);
            if(Character.isISOControl(c)||type==Character.FORMAT||type==Character.SURROGATE||type==Character.LINE_SEPARATOR||type==Character.PARAGRAPH_SEPARATOR)return false;
            i+=Character.charCount(c);
        }return true;
    }
    static boolean whiteSpace(String s){for(int i=0;i<s.length();){int c=s.codePointAt(i);if(Character.isWhitespace(c)||Character.isSpaceChar(c))return true;i+=Character.charCount(c);}return false;}
    public static String canonical(String input){
        if(input==null||input.isEmpty()||input.length()>MAX_URL||!safeText(input)||whiteSpace(input)||input.indexOf('\\')>=0)throw invalid();
        try{
            URI uri=new URI(input);String scheme=uri.getScheme();
            if(scheme==null)throw invalid();scheme=scheme.toLowerCase(Locale.ROOT);
            if(!scheme.equals("http")&&!scheme.equals("https"))throw invalid();
            String authority=uri.getRawAuthority();if(authority==null||authority.isEmpty()||uri.isOpaque()||uri.getRawUserInfo()!=null||authority.indexOf('@')>=0||authority.indexOf('%')>=0)throw invalid();
            String host,portText="";
            if(authority.startsWith("[")){
                int close=authority.indexOf(']');if(close<=1)throw invalid();
                host=authority.substring(0,close+1).toLowerCase(Locale.ROOT);
                String rem=authority.substring(close+1);if(!rem.isEmpty()){if(!rem.startsWith(":"))throw invalid();portText=rem.substring(1);if(portText.isEmpty())throw invalid();}
                // URI's IPv6 grammar validation is local and never triggers DNS resolution.
                URI probe=new URI("https://"+host);if(probe.getHost()==null||host.indexOf(':')<0)throw invalid();
            }else{
                int colon=authority.lastIndexOf(':');if(colon>=0){if(authority.indexOf(':')!=colon)throw invalid();portText=authority.substring(colon+1);if(portText.isEmpty())throw invalid();authority=authority.substring(0,colon);}
                host=domain(authority);
            }
            int port=-1;if(!portText.isEmpty()){if(!portText.matches("[0-9]{1,5}"))throw invalid();port=Integer.parseInt(portText);if(port<1||port>65535)throw invalid();}
            if((scheme.equals("http")&&port==80)||(scheme.equals("https")&&port==443))port=-1;
            String path=uri.getRawPath();if(path==null||path.isEmpty())path="/";
            if(!path.startsWith("/"))throw invalid();
            String combined=scheme+"://"+host+(port<0?"":":"+port)+path+(uri.getRawQuery()==null?"":"?"+uri.getRawQuery())+(uri.getRawFragment()==null?"":"#"+uri.getRawFragment());
            String ascii=new URI(combined).toASCIIString();if(ascii.length()>MAX_URL)throw invalid();
            return ascii;
        }catch(URISyntaxException|NumberFormatException e){throw invalid();}
    }
    private static String domain(String raw){
        if(raw.isEmpty())throw invalid();
        String h=IDN.toASCII(raw,IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
        if(h.endsWith("."))h=h.substring(0,h.length()-1);
        if(h.isEmpty()||h.length()>253)throw invalid();
        String[] labels=h.split("\\.",-1);for(String label:labels)if(label.isEmpty()||label.length()>63||label.startsWith("-")||label.endsWith("-")||!label.matches("[a-z0-9-]+"))throw invalid();
        // Disallow Chromium's unusual numeric host spellings (octal, hexadecimal, abbreviated, single integer).
        String last=labels[labels.length-1];
        if(last.matches("[0-9]+")||last.matches("0x[0-9a-f]+")){
            if(labels.length!=4)throw invalid();
            for(String label:labels){if(!label.matches("0|[1-9][0-9]{0,2}")||Integer.parseInt(label)>255)throw invalid();}
        }
        return h;
    }
    public static boolean isHttpUrl(String input){try{canonical(input);return true;}catch(IllegalArgumentException e){return false;}}
    private static boolean hostLike(String input){
        if(whiteSpace(input)||input.startsWith("/")||input.indexOf('\\')>=0)return false;
        int end=input.length();for(char delim:new char[]{'/','?','#'}){int at=input.indexOf(delim);if(at>=0)end=Math.min(end,at);}
        String host=input.substring(0,end);int colon=host.lastIndexOf(':');
        if(host.startsWith("["))return host.indexOf(']')>0;
        if(colon>=0){String right=host.substring(colon+1);if(!right.matches("[0-9]{1,5}"))return false;host=host.substring(0,colon);}
        if(host.equalsIgnoreCase("localhost"))return true;
        return host.indexOf('.')>0||host.indexOf('\u3002')>0||host.indexOf('\uff0e')>0||host.indexOf('\uff61')>0;
    }
    public static String resolve(String raw,String template){
        if(raw==null||raw.length()>MAX_INPUT||!safeText(raw))throw invalid();
        String input=raw.trim();if(input.isEmpty())throw invalid();
        if(input.regionMatches(true,0,"http:",0,5)||input.regionMatches(true,0,"https:",0,6))return canonical(input);
        if(hostLike(input))return canonical("https://"+input);
        // Explicit unsupported schemes are rejected, never sent as a search query.
        if(SCHEME.matcher(input).matches()||input.startsWith("//")||input.indexOf('\\')>=0)throw invalid();
        return search(input,template);
    }
    public static boolean validTemplate(String template){try{validateTemplate(template);return true;}catch(IllegalArgumentException e){return false;}}
    private static String validateTemplate(String template){
        if(template==null||template.length()>2048||!safeText(template)||template.contains(MARKER))throw invalid();
        int at=template.indexOf("{query}");if(at<0||template.indexOf("{query}",at+7)>=0)throw invalid();
        String check=template.substring(0,at)+MARKER+template.substring(at+7);
        String url=canonical(check);if(!url.startsWith("https://"))throw invalid();
        URI u=URI.create(url);
        // Query token must be sent as URL path or query content, never in authority/credentials/fragment.
        boolean path=u.getRawPath()!=null&&u.getRawPath().contains(MARKER),q=u.getRawQuery()!=null&&u.getRawQuery().contains(MARKER);
        if(!path&&!q||u.getRawFragment()!=null&&u.getRawFragment().contains(MARKER))throw invalid();
        return template;
    }
    public static String search(String query,String template){
        if(query==null||query.isEmpty()||query.length()>MAX_INPUT||!safeText(query))throw invalid();
        String source=validateTemplate(template);return canonical(source.replace("{query}",encodeQuery(query)));
    }
    public static String encodeQuery(String raw){
        if(raw==null||!safeText(raw)||raw.length()>MAX_INPUT)throw invalid();
        StringBuilder b=new StringBuilder();
        for(byte v:raw.getBytes(StandardCharsets.UTF_8)){int c=v&255;if(c>='A'&&c<='Z'||c>='a'&&c<='z'||c>='0'&&c<='9'||c=='-'||c=='.'||c=='_'||c=='~')b.append((char)c);else b.append('%').append("0123456789ABCDEF".charAt(c>>>4)).append("0123456789ABCDEF".charAt(c&15));}
        return b.toString();
    }
}

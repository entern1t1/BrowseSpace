package com.xz1.browsespace;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Local bounded download journal. The exported file is never deleted by this model. */
final class DownloadHistory {
 static final int MAX=50; static final long LIMIT=256L*1024*1024;
 enum State { RUNNING, COMPLETE, FAILED, CANCELLED, INTERRUPTED }
 static final class Entry {
  final String id,url,name,mime,target; final long time; long bytes,total; State state;
  Entry(String id,String url,String name,String mime,String target,long time,long bytes,long total,State state){this.id=id;this.url=url;this.name=name;this.mime=mime;this.target=target;this.time=time;this.bytes=bytes;this.total=total;this.state=state;}
 }
 private final ArrayList<Entry> entries=new ArrayList<>();
 List<Entry> list(){return Collections.unmodifiableList(entries);} Entry find(String id){for(Entry e:entries)if(e.id.equals(id))return e;return null;}
 static boolean validTarget(String s){return s!=null&&s.startsWith("content://")&&s.length()<=4096&&UrlEngine.safeText(s);}
 Entry add(String url,String name,String mime,String target,long total){if(!validTarget(target))throw new IllegalArgumentException("Invalid document URI");Entry e=new Entry(UUID.randomUUID().toString(),BrowserSecurity.requireHttps(url),BrowserData.title(name),BrowserSecurity.safeMime(mime),target,System.currentTimeMillis(),0,total>=0&&total<=LIMIT?total:-1,State.RUNNING);entries.add(0,e);return e;}
 Entry trim(){return entries.size()>MAX?entries.remove(entries.size()-1):null;}
 boolean remove(String id){Entry e=find(id);return e!=null&&e.state!=State.RUNNING&&entries.remove(e);}
 void update(Entry e,long bytes,long total,State state){if(find(e.id)!=e||e.state!=State.RUNNING)return;e.bytes=Math.max(e.bytes,Math.min(LIMIT,Math.max(0,bytes)));e.total=total>=0&&total<=LIMIT?total:-1;e.state=state;}
 private static String enc(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
 private static String dec(String s){if(s.length()>10000)throw new IllegalArgumentException();return new String(Base64.getUrlDecoder().decode(s),StandardCharsets.UTF_8);}
 String encode(){StringBuilder b=new StringBuilder("DOWNLOADS1\n");for(Entry e:entries)b.append(e.id).append('\t').append(e.time).append('\t').append(e.state).append('\t').append(e.bytes).append('\t').append(e.total).append('\t').append(enc(e.url)).append('\t').append(enc(e.name)).append('\t').append(enc(e.mime)).append('\t').append(enc(e.target)).append('\n');return b.toString();}
 static DownloadHistory decode(String s){DownloadHistory h=new DownloadHistory();if(s==null||s.length()>1000000||!s.startsWith("DOWNLOADS1\n"))return h;String[] rows=s.split("\n",MAX+5);for(int i=1;i<rows.length&&h.entries.size()<MAX;i++)try{String[] p=rows[i].split("\t",-1);if(p.length!=9||!UUID.fromString(p[0]).toString().equals(p[0])||h.find(p[0])!=null)continue;long time=Long.parseLong(p[1]),bytes=Long.parseLong(p[3]),total=Long.parseLong(p[4]);if(time<=0||bytes<0||bytes>LIMIT||total< -1||total>LIMIT)continue;String uri=dec(p[8]);if(!validTarget(uri))continue;State state=State.valueOf(p[2]);if(state==State.RUNNING)state=State.INTERRUPTED;h.entries.add(new Entry(p[0],BrowserSecurity.requireHttps(dec(p[5])),BrowserData.title(dec(p[6])),BrowserSecurity.safeMime(dec(p[7])),uri,time,bytes,total,state));}catch(IllegalArgumentException ignored){}return h;}
}

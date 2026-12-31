package com.xz1.browsespace;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Bounded, local-only metadata. No byte content, cookies, passwords, or external storage. */
public final class BrowserData {
    public static final int MAX_TABS=12, MAX_HISTORY=300, MAX_BOOKMARKS=300, MAX_TITLE=256, MAX_ENCODED=2*1024*1024;
    public static final class Entry {
        public final String url,title;public final long time;
        Entry(String url,String title,long time){this.url=url;this.title=title;this.time=time;}
    }
    public static final class Tab {
        public final String id,url,title;public final long last;
        Tab(String id,String url,String title,long time){this.id=id;this.url=url;this.title=title;this.last=time;}
    }
    private final List<Entry> history=new ArrayList<>(),bookmarks=new ArrayList<>();
    private final List<Tab> tabs=new ArrayList<>();
    private String active;
    public BrowserData(){openTab("");}
    public synchronized List<Entry> history(){return Collections.unmodifiableList(new ArrayList<>(history));}
    public synchronized List<Entry> bookmarks(){return Collections.unmodifiableList(new ArrayList<>(bookmarks));}
    public synchronized List<Tab> tabs(){return Collections.unmodifiableList(new ArrayList<>(tabs));}
    public synchronized Tab activeTab(){for(Tab t:tabs)if(t.id.equals(active))return t;return tabs.isEmpty()?null:tabs.get(0);}
    public synchronized Tab tab(String id){for(Tab t:tabs)if(t.id.equals(id))return t;return null;}
    public static String title(String value){
        if(value==null)return "";StringBuilder b=new StringBuilder();
        for(int i=0;i<value.length()&&b.length()<MAX_TITLE;){int c=value.codePointAt(i);i+=Character.charCount(c);int type=Character.getType(c);if(Character.isISOControl(c)||type==Character.FORMAT||type==Character.SURROGATE)continue;
            if(Character.isWhitespace(c)||Character.isSpaceChar(c)){if(b.length()>0&&b.charAt(b.length()-1)!=' ')b.append(' ');}
            else if(b.length()+Character.charCount(c)<=MAX_TITLE)b.appendCodePoint(c);
        }return b.toString().trim();
    }
    private static String safe(String raw){return raw==null||raw.isEmpty()?"":UrlEngine.canonical(raw);}
    private static long now(){return System.currentTimeMillis();}
    private long touch(){long latest=now();for(Tab t:tabs)latest=Math.max(latest,t.last+1);return latest;}
    private static int find(List<Entry> list,String url){for(int i=0;i<list.size();i++)if(list.get(i).url.equals(url))return i;return -1;}
    public synchronized void visit(String raw,String title){
        String url=UrlEngine.canonical(raw);int old=find(history,url);String t=BrowserData.title(title);
        if(old>=0){Entry prev=history.remove(old);if(t.isEmpty())t=prev.title;}
        history.add(0,new Entry(url,t,now()));while(history.size()>MAX_HISTORY)history.remove(history.size()-1);
    }
    public synchronized boolean bookmarked(String raw){try{return find(bookmarks,UrlEngine.canonical(raw))>=0;}catch(IllegalArgumentException e){return false;}}
    /** Returns true if added, false if removed; refuses additions when bookmark cap reached. */
    public synchronized boolean toggleBookmark(String raw,String title){
        String url=UrlEngine.canonical(raw);int old=find(bookmarks,url);
        if(old>=0){bookmarks.remove(old);return false;}
        if(bookmarks.size()>=MAX_BOOKMARKS)throw new IllegalStateException("收藏数量已达到上限");
        bookmarks.add(0,new Entry(url,BrowserData.title(title),now()));return true;
    }
    /** Adds a bookmark without toggling an existing one off. */
    public synchronized boolean bookmark(String raw,String title){String url=UrlEngine.canonical(raw);if(find(bookmarks,url)>=0)return false;if(bookmarks.size()>=MAX_BOOKMARKS)throw new IllegalStateException("收藏数量已达到上限");bookmarks.add(0,new Entry(url,BrowserData.title(title),now()));return true;}
    public synchronized boolean removeBookmark(String raw){try{int i=find(bookmarks,UrlEngine.canonical(raw));if(i>=0){bookmarks.remove(i);return true;}}catch(IllegalArgumentException ignored){}return false;}
    public synchronized boolean removeHistory(String raw){try{int i=find(history,UrlEngine.canonical(raw));if(i>=0){history.remove(i);return true;}}catch(IllegalArgumentException ignored){}return false;}
    public synchronized void clearHistory(){history.clear();}
    public synchronized void clearBookmarks(){bookmarks.clear();}
    public synchronized Tab openTab(){return openTab("");}
    /** When capped, discard the least recently used inactive tab metadata only. */
    public synchronized Tab openTab(String raw){
        String url=safe(raw);if(tabs.size()>=MAX_TABS){int old=-1;for(int i=0;i<tabs.size();i++){Tab t=tabs.get(i);if(t.id.equals(active))continue;if(old<0||t.last<tabs.get(old).last)old=i;}if(old<0)throw new IllegalStateException("标签页已满");tabs.remove(old);}
        Tab t=new Tab(UUID.randomUUID().toString(),url,"",touch());tabs.add(t);active=t.id;return t;
    }
    public synchronized boolean selectTab(String id){
        for(int i=0;i<tabs.size();i++){Tab t=tabs.get(i);if(t.id.equals(id)){tabs.set(i,new Tab(t.id,t.url,t.title,touch()));active=id;return true;}}return false;
    }
    /** Updates metadata for a still-present tab; invalid navigation throws without changing state. */
    public synchronized boolean updateTab(String id,String raw,String title){
        String url=safe(raw);for(int i=0;i<tabs.size();i++){Tab t=tabs.get(i);if(t.id.equals(id)){tabs.set(i,new Tab(t.id,url,BrowserData.title(title),t.id.equals(active)?touch():t.last));return true;}}return false;
    }
    public synchronized boolean closeTab(String id){
        for(int i=0;i<tabs.size();i++)if(tabs.get(i).id.equals(id)){
            boolean wasActive=id.equals(active);tabs.remove(i);if(tabs.isEmpty()){openTab("");}else if(wasActive){selectTab(tabs.get(Math.min(i,tabs.size()-1)).id);}return true;
        }return false;
    }
    public synchronized void clearTabs(){tabs.clear();active=null;openTab("");}
    private static String enc(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
    private static String dec(String s){if(s.length()>8192)throw new IllegalArgumentException("无效记录");return new String(Base64.getUrlDecoder().decode(s),StandardCharsets.UTF_8);}
    private static String row(String kind,Entry e){return kind+"\t"+e.time+"\t"+enc(e.url)+"\t"+enc(e.title)+"\n";}
    public synchronized String encode(){
        StringBuilder b=new StringBuilder("BROWSESPACE1\t").append(active==null?"":active).append('\n');
        for(Tab t:tabs)b.append("T\t").append(t.id).append('\t').append(t.last).append('\t').append(enc(t.url)).append('\t').append(enc(t.title)).append('\n');
        // Bookmarks and tabs are retained first; oldest history may be capped on exceptionally long records.
        for(Entry e:bookmarks){String s=row("B",e);if(b.length()+s.length()>MAX_ENCODED)throw new IllegalStateException("收藏存储达到上限");b.append(s);}
        for(Entry e:history){String s=row("H",e);if(b.length()+s.length()>MAX_ENCODED)break;b.append(s);}
        return b.toString();
    }
    private static boolean validId(String id){return id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    private static long timestamp(String raw){long t=Long.parseLong(raw);if(t<0||t>now()+86400000L)return 0;return t;}
    public static BrowserData decode(String serialized){
        BrowserData result=new BrowserData();if(serialized==null||serialized.length()>MAX_ENCODED||!serialized.startsWith("BROWSESPACE1\t"))return result;
        String[] lines=serialized.split("\n",MAX_TABS+MAX_HISTORY+MAX_BOOKMARKS+66);String[] header=lines[0].split("\t",3);if(header.length!=2)return result;
        String selected=header[1];result.tabs.clear();result.active=null;
        for(int i=1;i<lines.length&&i<=MAX_TABS+MAX_HISTORY+MAX_BOOKMARKS+64;i++){
            String[] p=lines[i].split("\t",6);try{
                if(p.length==5&&p[0].equals("T")&&result.tabs.size()<MAX_TABS&&validId(p[1])&&result.tab(p[1])==null){
                    String u=safe(dec(p[3]));result.tabs.add(new Tab(p[1],u,title(dec(p[4])),timestamp(p[2])));
                }else if(p.length==4&&(p[0].equals("H")||p[0].equals("B"))){
                    List<Entry> target=p[0].equals("H")?result.history:result.bookmarks;
                    int max=p[0].equals("H")?MAX_HISTORY:MAX_BOOKMARKS;
                    if(target.size()<max){String u=UrlEngine.canonical(dec(p[2]));if(find(target,u)<0)target.add(new Entry(u,title(dec(p[3])),timestamp(p[1])));}
                }
            }catch(IllegalArgumentException ignored){}
        }
        if(result.tabs.isEmpty())result.openTab("");else if(result.tab(selected)!=null)result.active=selected;else result.active=result.tabs.get(0).id;
        return result;
    }
}

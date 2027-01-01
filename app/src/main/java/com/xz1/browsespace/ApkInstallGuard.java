package com.xz1.browsespace;
import java.io.*;
import java.util.Locale;
/** Never parse untrusted APK contents beyond a bounded ZIP header/length check. Android verifies the APK. */
final class ApkInstallGuard {
 static final String MIME="application/vnd.android.package-archive";
 static boolean isApk(String name,String mime){String n=name==null?"":name.toLowerCase(Locale.ROOT);return n.endsWith(".apk")||MIME.equalsIgnoreCase(mime)&&!n.endsWith(".apks")&&!n.endsWith(".xapk")&&!n.endsWith(".apkm");}
 static boolean eligible(DownloadHistory.Entry e){return e!=null&&e.state==DownloadHistory.State.COMPLETE&&e.bytes>=4&&e.bytes<=DownloadHistory.LIMIT&&DownloadHistory.validTarget(e.target)&&isApk(e.name,e.mime);}
 static boolean matches(InputStream in,long expected,long reported) throws IOException {if(in==null||expected<4||expected>DownloadHistory.LIMIT||reported>=0&&reported!=expected)return false;byte[] h=new byte[4];int n=0;while(n<4){int k=in.read(h,n,4-n);if(k<=0)return false;n+=k;}if(h[0]!=0x50||h[1]!=0x4b||h[2]!=0x03||h[3]!=0x04)return false;if(reported>=0)return true;long done=4;byte[] buf=new byte[32768];int r;while((r=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())return false;done+=r;if(done>expected)return false;}return done==expected;}
}

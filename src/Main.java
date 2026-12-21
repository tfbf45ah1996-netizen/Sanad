package iq.sanad.study;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.os.Bundle;
import android.widget.Toast;
import org.json.JSONObject;
public class Main extends Activity {
 WebView view;
 SharedPreferences settings;
 public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(0xfffaf6eb);
  getWindow().setNavigationBarColor(0xfffaf6eb);
  getWindow().getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  settings=getSharedPreferences("study",0);
  view=new WebView(this);
  view.getSettings().setJavaScriptEnabled(true);
  view.getSettings().setAllowContentAccess(false);
  view.getSettings().setAllowFileAccess(false);
  view.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
  });
  view.setWebChromeClient(new WebChromeClient());
  view.addJavascriptInterface(new Library(),"Library");
  setContentView(view);
  view.loadUrl("file:///android_asset/index.html");
 }
 public static class Notice extends android.content.BroadcastReceiver{
  public void onReceive(Context c,Intent i){schedule(c,true);}
 }
 static synchronized void schedule(Context c,boolean deliver){
  SharedPreferences p=c.getSharedPreferences("study",0);
  android.app.AlarmManager am=c.getSystemService(android.app.AlarmManager.class);
  android.app.NotificationManager nm=c.getSystemService(android.app.NotificationManager.class);
  nm.createNotificationChannel(new android.app.NotificationChannel("study","مواعيد سَنَد",android.app.NotificationManager.IMPORTANCE_DEFAULT));
  android.app.PendingIntent wake=android.app.PendingIntent.getBroadcast(c,3,new Intent(c,Notice.class),android.app.PendingIntent.FLAG_IMMUTABLE);
  am.cancel(wake);
  try{
   org.json.JSONArray a=new org.json.JSONArray(p.getString("alarms","[]")),future=new org.json.JSONArray();
   long now=System.currentTimeMillis(),next=Long.MAX_VALUE;
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i);long at=o.getLong("at");
    if(at<=now&&o.optBoolean("repeat")){java.util.Calendar cal=java.util.Calendar.getInstance();cal.setTimeInMillis(at);do{cal.add(java.util.Calendar.DAY_OF_MONTH,7);}while(cal.getTimeInMillis()<=now);long fresh=cal.getTimeInMillis();future.put(new JSONObject(o.toString()).put("at",fresh));next=Math.min(next,fresh);}if(at>now){future.put(o);next=Math.min(next,at);}
    else if(deliver&&now-at<3600000&&nm.areNotificationsEnabled()){
     android.app.PendingIntent open=android.app.PendingIntent.getActivity(c,4,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),android.app.PendingIntent.FLAG_IMMUTABLE);
     nm.notify(o.toString().hashCode(),new android.app.Notification.Builder(c,"study").setContentTitle("سَنَد").setSmallIcon(android.R.drawable.ic_popup_reminder).setContentText(o.getString("title")).setContentIntent(open).setAutoCancel(true).build());
    }
   }
   p.edit().putString("alarms",future.toString()).apply();
   if(next<Long.MAX_VALUE)am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP,next,wake);
  }catch(Exception ignored){}
 }
 String pendingBackup;
 void message(String text){runOnUiThread(()->Toast.makeText(this,text,Toast.LENGTH_LONG).show());}
 void fileResult(int code,Uri uri){
  new Thread(()->{
   try{
    if(code==10){
     String content=pendingBackup;
     if(content==null)throw new java.io.IOException();
     try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(content.getBytes("UTF-8"));}
     pendingBackup=null;message("انحفظت النسخة");
    }else{
     try(java.io.InputStream in=getContentResolver().openInputStream(uri);java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream()){
      byte[] block=new byte[8192];int n;
      while((n=in.read(block))!=-1){if(buf.size()+n>8000000)throw new java.io.IOException();buf.write(block,0,n);}
      String arg=android.util.Base64.encodeToString(buf.toByteArray(),android.util.Base64.NO_WRAP);
      runOnUiThread(()->view.evaluateJavascript("restoreText(new TextDecoder().decode(Uint8Array.from(atob('"+arg+"'),c=>c.charCodeAt(0))))",null));
     }
    }
   }catch(Exception e){message("تعذّر حفظ النسخة أو قراءتها");}
  }).start();
 }
 static final String SANAD_HOST="https://sanad-study-ddb9d7c618.tfbf45ah1996.workers.dev";
 void pairFile(Uri file){
  new Thread(()->{
   javax.net.ssl.HttpsURLConnection c=null;
   try{
    if(!"content".equals(file.getScheme()))throw new java.io.IOException();
    String key;
    try(java.io.InputStream in=getContentResolver().openInputStream(file);java.io.ByteArrayOutputStream data=new java.io.ByteArrayOutputStream()){
     int b;while((b=in.read())!=-1){if(data.size()>=128)throw new java.io.IOException();data.write(b);}
     key=data.toString("UTF-8").trim();
    }
    if(!key.matches("[a-zA-Z0-9_-]{32}")){message("اختار ملف Sanad-link.txt الصحيح");return;}
    c=(javax.net.ssl.HttpsURLConnection)new java.net.URL(SANAD_HOST+"/pair").openConnection();
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(15000);
    c.setRequestMethod("POST");c.setRequestProperty("Authorization","Bearer "+key);
    c.setDoOutput(true);c.setFixedLengthStreamingMode(0);c.getOutputStream().close();
    if(c.getResponseCode()!=200){message("ما تم الربط. تأكد من ملف سَنَد والاتصال");return;}
    settings.edit().putString("server",SANAD_HOST).putString("access",key).apply();
    message("تم ربط سَنَد بنجاح");
    runOnUiThread(()->{if(!isDestroyed())view.evaluateJavascript("paired()",null);});
   }catch(Exception e){message("تعذّر الربط. تأكد من الملف والنت وجرّب من جديد.");}
   finally{if(c!=null)c.disconnect();}
  }).start();
 }
 public class Library{
  @JavascriptInterface public void pair(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),15));}

  @JavascriptInterface public void exportData(String text){runOnUiThread(()->{
   pendingBackup=text;
   startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Sanad-"+System.currentTimeMillis()+".json"),10);
  });}
  @JavascriptInterface public void importData(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),11));}
  @JavascriptInterface public void alarms(String data){
   settings.edit().putString("alarms",data).apply();schedule(Main.this,false);
  }
  @JavascriptInterface public boolean alertsAllowed(){return getSystemService(android.app.NotificationManager.class).areNotificationsEnabled();}
  @JavascriptInterface public void allowAlerts(){runOnUiThread(()->{
   if(android.os.Build.VERSION.SDK_INT>=33&&!alertsAllowed())requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},12);
  });}
  @JavascriptInterface public void alertSettings(){runOnUiThread(()->startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())));}
  @JavascriptInterface public void night(boolean dark){runOnUiThread(()->{
   int color=dark?0xff171d26:0xfffaf6eb;getWindow().setStatusBarColor(color);getWindow().setNavigationBarColor(color);
   getWindow().getDecorView().setSystemUiVisibility(dark?0:android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  });}

  @JavascriptInterface public void share(String prompt){
   runOnUiThread(()->{
    try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,prompt),"شارك السؤال"));}
    catch(Exception e){Toast.makeText(Main.this,"ماكو تطبيق متاح للمشاركة",Toast.LENGTH_SHORT).show();}
   });
  }
  @JavascriptInterface public String endpoint(){return settings.getString("server","");}
  @JavascriptInterface public boolean connect(String host,String key){
   if(!host.isEmpty()&&(!host.matches("https://[a-z0-9-]+[.][a-z0-9-]+[.]workers[.]dev")||!key.matches("[a-zA-Z0-9_-]{32,128}")))return false;
   settings.edit().putString("server",host).putString("access",host.isEmpty()?"":key).apply();return true;
  }
  @JavascriptInterface public void ask(String prompt,long id){
   final String host=endpoint(),key=settings.getString("access","");
   new Thread(()->{
    String text="تعذّر الاتصال بالخادم. تأكد من النت والرابط.";
    javax.net.ssl.HttpsURLConnection conn=null;
    try{
     conn=(javax.net.ssl.HttpsURLConnection)new java.net.URL(host+"/ask").openConnection();
     conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(60000);
     conn.setRequestMethod("POST");conn.setDoOutput(true);
     conn.setRequestProperty("Authorization","Bearer "+key);
     conn.setRequestProperty("Content-Type","application/json");
     byte[] data=new JSONObject().put("prompt",prompt).toString().getBytes("UTF-8");
     conn.setFixedLengthStreamingMode(data.length);
     try(java.io.OutputStream out=conn.getOutputStream()){out.write(data);}
     int code=conn.getResponseCode();
     if(code==200){
      try(java.io.Reader r=new java.io.InputStreamReader(conn.getInputStream(),"UTF-8")){
       StringBuilder sb=new StringBuilder();char[] block=new char[2048];int n;
       while((n=r.read(block))!=-1){sb.append(block,0,n);if(sb.length()>64000)throw new java.io.IOException();}
       text=new JSONObject(sb.toString()).getString("answer");
      }
     }else text=code==401?"رمز الربط غير صحيح":code==429?"وصلت لحد الاستخدام، جرّب لاحقاً":"الخادم ما ردّ بجواب. جرّب لاحقاً.";
    }catch(Exception ignored){}finally{if(conn!=null)conn.disconnect();}
    String callback="cloudResult("+id+","+JSONObject.quote(text)+")";
    runOnUiThread(()->{if(!isDestroyed())view.evaluateJavascript(callback,null);});
   }).start();
  }

  @JavascriptInterface public String bytes(String path){
   Uri uri=Uri.parse(path);
   for(UriPermission p:getContentResolver().getPersistedUriPermissions()){
    if(!p.isReadPermission()||!p.getUri().equals(uri))continue;
    try(java.io.InputStream in=getContentResolver().openInputStream(uri);
        java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream()){
     byte[] block=new byte[16384];int n;
     while((n=in.read(block))!=-1){
      if(buf.size()+n>20971520)return "";
      buf.write(block,0,n);
     }
     return android.util.Base64.encodeToString(buf.toByteArray(),android.util.Base64.NO_WRAP);
    }catch(Exception e){return "";}
   }
   return "";
  }
  @JavascriptInterface public String read(){return settings.getString("db","null");}
  @JavascriptInterface public void save(String json){settings.edit().putString("db",json).apply();}
  @JavascriptInterface public void pick(String id){runOnUiThread(()->{
   settings.edit().putString("pending",id).apply();
   startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"),1);
  });}
  @JavascriptInterface public void open(String path){runOnUiThread(()->{
   try{
    Uri uri=Uri.parse(path);
    for(UriPermission p:getContentResolver().getPersistedUriPermissions())
     if(p.getUri().equals(uri)){
      startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));return;
     }
    error();
   }catch(Exception e){error();}
  });}
 }
 void error(){Toast.makeText(this,"تأكد من وجود الملف وقارئ PDF، أو اربط الملف من جديد",Toast.LENGTH_LONG).show();}
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||data==null)return;
  try{
   Uri uri=data.getData();if(request==15){pairFile(uri);return;}if(request==10||request==11){fileResult(request,uri);return;}
   getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
   view.evaluateJavascript("attach("+JSONObject.quote(settings.getString("pending",""))+","+JSONObject.quote(uri.toString())+")",null);
  }catch(Exception e){error();}
 }
 public void onBackPressed(){view.evaluateJavascript("back()",s->{if("false".equals(s))moveTaskToBack(true);});}
}






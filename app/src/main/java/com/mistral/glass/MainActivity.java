package com.mistral.glass;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private static final int EXPORT=41, SIZE=192;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<ResolveInfo> apps=new ArrayList<>();
    private final ArrayList<ImageView> previews=new ArrayList<>();
    private final ArrayList<ResolveInfo> previewApps=new ArrayList<>();
    private TextView status, opacityLabel; private SeekBar opacity;
    private Switch removeBackground; private Button export, openThemes; private LinearLayout samples;
    private String pendingTitle; private int pendingOpacity; private boolean pendingRemove;
    private boolean busy;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if(b!=null){pendingTitle=b.getString("title"); pendingOpacity=b.getInt("alpha",55); pendingRemove=b.getBoolean("remove",true);}
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(22),dp(45),dp(22),dp(34));
        root.setBackgroundColor(Color.rgb(10,17,20)); scroll.addView(root); setContentView(scroll);
        root.addView(text("MISTRAL / GLASS",13,0xff80d9d4));
        root.addView(text("Прозрачные\nиконки",36,Color.WHITE));
        root.addView(text("Тема для HONOR · без смены лаунчера",15,0xffa4b7bd));
        samples=new LinearLayout(this); samples.setOrientation(0); samples.setGravity(Gravity.CENTER); samples.setPadding(dp(8),dp(22),dp(8),dp(22));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff0c3036,0xff344951,0xff10191f}); bg.setCornerRadius(dp(24)); samples.setBackground(bg);
        add(root,samples,24); opacityLabel=text("Непрозрачность: 55%",17,Color.WHITE); add(root,opacityLabel,22);
        opacity=new SeekBar(this); opacity.setMax(100); opacity.setProgress(55); root.addView(opacity);
        removeBackground=new Switch(this); removeBackground.setText("Убирать фон адаптивных иконок"); removeBackground.setTextColor(Color.WHITE); removeBackground.setChecked(true); add(root,removeBackground,15);
        root.addView(text("Обычные иконки обрабатываются целиком. Рисунок с уже встроенным фоном может сохранить его полупрозрачным.",14,0xffa4b7bd));
        status=text("Поиск приложений…",15,0xffa4b7bd); add(root,status,22);
        export=new Button(this); export.setText("Создать тему .hnt"); export.setEnabled(false); add(root,export,12);
        openThemes=new Button(this); openThemes.setText("Открыть HONOR Темы"); add(root,openThemes,8);
        add(root,text("Сохраните файл в HONOR/Themes. Затем: Темы → Я → Мои загрузки → Настроить → Значки. Для возврата выберите стандартные значки.",14,0xffa4b7bd),18);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){opacityLabel.setText("Непрозрачность: "+p+"%"); updatePreviews();} public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}});
        removeBackground.setOnCheckedChangeListener((v,checked)->updatePreviews());
        export.setOnClickListener(v->chooseFile()); openThemes.setOnClickListener(v->launchThemes());
        worker.execute(()->{try{
            Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> found=getPackageManager().queryIntentActivities(i,0);
            found.sort(Comparator.comparing(r->r.activityInfo.packageName));
            runOnUiThread(()->{if(isDestroyed())return; apps.addAll(found); initPreviews(); if(!busy){status.setText("Найдено ярлыков: "+apps.size()); export.setEnabled(!apps.isEmpty());}});
        }catch(Exception e){runOnUiThread(()->status.setText("Не удалось прочитать список приложений: "+e.getMessage()));}});
    }
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private void add(LinearLayout root,View view,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);root.addView(view,lp);}
    private void initPreviews(){samples.removeAllViews();previews.clear();previewApps.clear();Set<String> seen=new HashSet<>();for(ResolveInfo r:apps){if(!seen.add(r.activityInfo.packageName))continue;ImageView im=new ImageView(this);im.setScaleType(ImageView.ScaleType.FIT_CENTER);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(60),1);lp.setMargins(dp(2),0,dp(2),0);samples.addView(im,lp);previews.add(im);previewApps.add(r);if(previews.size()==5)break;} updatePreviews();}
    private void updatePreviews(){for(int i=0;i<previews.size();i++){try{previews.get(i).setImageBitmap(render(previewApps.get(i),opacity.getProgress(),removeBackground.isChecked()));}catch(Exception ignored){}}}
    private Bitmap render(ResolveInfo r,int alpha,boolean remove){
        Drawable d=r.loadIcon(getPackageManager()); Bitmap raw=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(raw);
        if(remove && d instanceof AdaptiveIconDrawable){Drawable fg=((AdaptiveIconDrawable)d).getForeground(); if(fg!=null){fg.setBounds(-35,-35,SIZE+35,SIZE+35);fg.draw(c);if(!hasVisible(raw)){c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);d.setBounds(12,12,180,180);d.draw(c);}}else{d.setBounds(12,12,180,180);d.draw(c);}}
        else{d.setBounds(12,12,180,180);d.draw(c);}
        Bitmap out=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);p.setAlpha(Math.round(alpha*255f/100f));new Canvas(out).drawBitmap(raw,0,0,p);raw.recycle();return out;
    }
    private static boolean hasVisible(Bitmap b){for(int y=0;y<SIZE;y+=6)for(int x=0;x<SIZE;x+=6)if(Color.alpha(b.getPixel(x,y))>20)return true;return false;}
    private void chooseFile(){pendingOpacity=opacity.getProgress();pendingRemove=removeBackground.isChecked();pendingTitle="Mistral Glass "+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date());Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,pendingTitle+".hnt");startActivityForResult(i,EXPORT);}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("title",pendingTitle);b.putInt("alpha",pendingOpacity);b.putBoolean("remove",pendingRemove);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=EXPORT||result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();String title=pendingTitle;int a=pendingOpacity;boolean remove=pendingRemove;busy=true;export.setEnabled(false);status.setText("Создание темы…");worker.execute(()->{try{List<ResolveInfo> list=new ArrayList<>(getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));int count=writeTheme(uri,title,a,remove,list);runOnUiThread(()->{if(isDestroyed())return;busy=false;export.setEnabled(true);status.setText("Готово: "+count+" приложений. Примените значки в Темах.");});}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;busy=false;export.setEnabled(true);status.setText("Ошибка экспорта: "+e.getMessage());});}});}
    private void launchThemes(){for(String pkg:new String[]{"com.hihonor.android.thememanager","com.huawei.android.thememanager"}){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null){startActivity(i);return;}}Toast.makeText(this,"Откройте приложение Темы вручную",Toast.LENGTH_LONG).show();}
    private static byte[] png(Bitmap b)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();if(!b.compress(Bitmap.CompressFormat.PNG,100,o))throw new IOException("PNG encoding failed");return o.toByteArray();}
    private static void stored(ZipOutputStream z,String name,byte[] bytes)throws IOException{CRC32 crc=new CRC32();crc.update(bytes);ZipEntry e=new ZipEntry(name);e.setMethod(ZipEntry.STORED);e.setSize(bytes.length);e.setCompressedSize(bytes.length);e.setCrc(crc.getValue());z.putNextEntry(e);z.write(bytes);z.closeEntry();}
    private static byte[] jpeg(Bitmap b)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();if(!b.compress(Bitmap.CompressFormat.JPEG,90,o))throw new IOException("JPEG encoding failed");return o.toByteArray();}
    private int writeTheme(Uri uri,String title,int alpha,boolean remove,List<ResolveInfo> list)throws IOException{
        Set<String> packages=new HashSet<>(), names=new HashSet<>();ArrayList<Bitmap> sample=new ArrayList<>();File inner=File.createTempFile("icons-",".zip",getCacheDir());
        try{
            try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(inner))){for(ResolveInfo r:list){String pkg=r.activityInfo.packageName,cls=r.activityInfo.name;if(!pkg.matches("[A-Za-z0-9_.$]+"))continue;Bitmap b;try{b=render(r,alpha,remove);}catch(RuntimeException ex){continue;}try{byte[] bytes=png(b);if(names.add(pkg+".png")){stored(z,pkg+".png",bytes);packages.add(pkg);}if(cls!=null&&cls.matches("[A-Za-z0-9_.$]+")&&names.add(cls+".png"))stored(z,cls+".png",bytes);if(sample.size()<12)sample.add(b.copy(Bitmap.Config.ARGB_8888,false));}finally{b.recycle();}}
                Bitmap clear=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);byte[] transparent=png(clear);stored(z,"icon_background.png",transparent);stored(z,"icon_border.png",transparent);clear.recycle();}
            if(packages.isEmpty())throw new IOException("Нет доступных приложений");
            Bitmap cover=Bitmap.createBitmap(720,1280,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(cover);Paint p=new Paint(3);p.setShader(new LinearGradient(0,0,720,1280,new int[]{0xff091719,0xff34565a,0xff0b1115},null,Shader.TileMode.CLAMP));c.drawPaint(p);p.setShader(null);p.setColor(0xffe6f4f5);p.setTextSize(60);p.setTypeface(Typeface.create("sans-serif-medium",0));c.drawText("Mistral Glass",54,145,p);p.setTextSize(28);c.drawText("Opacity / "+alpha+"%",56,200,p);for(int i=0;i<sample.size();i++){int x=65+(i%3)*205,y=300+(i/3)*205;c.drawBitmap(sample.get(i),null,new Rect(x,y,x+170,y+170),p);}byte[] preview=jpeg(cover);cover.recycle();
            String xml="<?xml version=\"1.0\" encoding=\"utf-8\"?><HwTheme><title>"+title+"</title><title-cn>"+title+"</title-cn><author>Mistral Glass</author><designer>Mistral Glass</designer><version>12</version><font>Default</font></HwTheme>";
            OutputStream stream=getContentResolver().openOutputStream(uri,"w");if(stream==null)throw new IOException("Не удалось открыть файл");
            try(ZipOutputStream out=new ZipOutputStream(stream)){stored(out,"preview/",new byte[0]);stored(out,"preview/icon_small.jpg",preview);stored(out,"preview/preview_icons_0.jpg",preview);stored(out,"preview/preview_unlock_0.jpg",preview);stored(out,"unlock/",new byte[0]);stored(out,"unlock/theme.xml","<?xml version=\"1.0\" encoding=\"utf-8\"?><theme/>".getBytes(StandardCharsets.UTF_8));stored(out,"description.xml",xml.getBytes(StandardCharsets.UTF_8));stored(out,"icons",java.nio.file.Files.readAllBytes(inner.toPath()));}
            return packages.size();
        }finally{inner.delete();for(Bitmap b:sample)b.recycle();}
    }
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}

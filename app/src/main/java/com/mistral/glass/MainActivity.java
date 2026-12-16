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
    private static final int EXPORT=41, FOLDER=42, PACK=43, SIZE=192;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<ResolveInfo> apps=new ArrayList<>();
    private final ArrayList<ImageView> previews=new ArrayList<>();
    private final ArrayList<ResolveInfo> previewApps=new ArrayList<>();
    private TextView status, opacityLabel; private SeekBar opacity;
    private Switch removeBackground, cutColors; private Button export, openThemes; private LinearLayout samples;
    private String pendingTitle; private int pendingOpacity; private boolean pendingRemove, pendingCut;
    private boolean busy, exportAfterFolder;
    private volatile IconPack pack;
    private TextView packStatus; private Button importPack, refreshPack;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if(b!=null){pendingTitle=b.getString("title"); pendingOpacity=b.getInt("alpha",85); pendingRemove=b.getBoolean("remove",false); pendingCut=b.getBoolean("cut",false); exportAfterFolder=b.getBoolean("autoFolder",false);}
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(22),dp(48),dp(22),dp(36));
        root.setBackgroundColor(0xff080b10); scroll.addView(root); setContentView(scroll);
        TextView eyebrow=text("M I S T R A L    /    G L A S S",12,0xffa4c7e4); eyebrow.setLetterSpacing(0.06f); root.addView(eyebrow);
        TextView heading=text("Liquid Glass\nИконки",37,0xfff0f5ff); heading.setTypeface(Typeface.create("sans-serif-light",0)); add(root,heading,15);
        add(root,text("DROPLET EDITION · MagicOS",15,0xffa5aebc),5);
        LinearLayout hero=panel(); add(root,hero,26);
        hero.addView(text("ПРЕДПРОСМОТР",12,0xffb6c8dd));
        samples=new LinearLayout(this); samples.setOrientation(0); samples.setGravity(Gravity.CENTER); samples.setPadding(dp(7),dp(26),dp(7),dp(26));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff657a8b,0xff182638,0xff060b11}); bg.setCornerRadius(dp(22)); samples.setBackground(bg);
        add(hero,samples,14); add(hero,text("Прозрачные плитки · серебристые символы · световые грани",13,0xffa5aebc),12);
        LinearLayout source=panel(); add(root,source,16);
        source.addView(text("ИСТОЧНИК ИКОНОК",12,0xffb6c8dd));
        packStatus=text("Поиск Droplet…",16,0xfff0f5ff); add(source,packStatus,10);
        importPack=new Button(this); styleButton(importPack,"Импортировать Droplet.apk",false); add(source,importPack,10);
        refreshPack=new Button(this); styleButton(refreshPack,"Найти установленный Droplet",false); add(source,refreshPack,8);
        add(source,text("Готовые значки используются без перекрашивания. Если приложения нет в наборе, применяется обработка Mistral Glass.",13,0xffa5aebc),10);
        importPack.setOnClickListener(v->{if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(i,PACK);});
        refreshPack.setOnClickListener(v->loadPack(null));
        LinearLayout settings=panel(); add(root,settings,16);
        settings.addView(text("АВТОМАТИЧЕСКИЕ ИКОНКИ",12,0xffb6c8dd));
        opacityLabel=text("Плотность фона · 45%",18,0xfff0f5ff); add(settings,opacityLabel,10);
        opacity=new SeekBar(this); opacity.setMax(100); opacity.setProgress(getPreferences(0).getInt("glass5Opacity",45)); opacityLabel.setText("Плотность фона · "+opacity.getProgress()+"%"); add(settings,opacity,9);
        removeBackground=new Switch(this); removeBackground.setText("Только символы, без стеклянной плитки"); removeBackground.setTextColor(0xffe6edf6); removeBackground.setChecked(getPreferences(0).getBoolean("remove",false)); add(settings,removeBackground,15);
        cutColors=new Switch(this); cutColors.setText("Убрать цветные области полностью"); cutColors.setTextColor(0xffe6edf6); cutColors.setChecked(false); add(settings,cutColors,10);
        add(settings,text("Символы остаются яркими при любой плотности фона. Для системного стеклянного оформления включите «Только символы».",13,0xffa5aebc),10);
        status=text("Поиск приложений…",14,0xffb6c8dd); add(root,status,22);
        export=new Button(this); styleButton(export,"Создать тему для HONOR",true); export.setEnabled(false); add(root,export,12);
        openThemes=new Button(this); styleButton(openThemes,"Открыть HONOR Темы",false); add(root,openThemes,10);
        Button folder=new Button(this); styleButton(folder,"Выбрать папку тем",false); add(root,folder,10);
        add(root,text("Первый раз выберите папку HONOR/Themes. Далее приложение сохраняет тему автоматически и открывает Темы. Нажмите «Применить» в разделе значков. Системное подтверждение требуется MagicOS.",13,0xffa5aebc),18);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){opacityLabel.setText("Плотность фона · "+p+"%");if(u)getPreferences(0).edit().putInt("glass5Opacity",p).apply();updatePreviews();} public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}});
        removeBackground.setOnCheckedChangeListener((v,checked)->{getPreferences(0).edit().putBoolean("remove",checked).apply();updatePreviews();}); cutColors.setOnCheckedChangeListener((v,checked)->updatePreviews());
        export.setOnClickListener(v->chooseFile()); openThemes.setOnClickListener(v->launchThemes()); folder.setOnClickListener(v->pickFolder(false));
        loadPack(null);
        worker.execute(()->{try{
            Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> found=getPackageManager().queryIntentActivities(i,0);
            found.sort(Comparator.comparing(r->r.activityInfo.packageName));
            runOnUiThread(()->{if(isDestroyed())return; apps.addAll(found); initPreviews(); if(!busy){status.setText("Найдено ярлыков: "+apps.size()); export.setEnabled(!apps.isEmpty());}updatePackStatus();});
        }catch(Exception e){runOnUiThread(()->status.setText("Не удалось прочитать список приложений: "+e.getMessage()));}});
    }
    private void updatePackStatus(){
        if(packStatus==null)return;IconPack p=pack;
        if(p==null){packStatus.setText("Droplet не подключён · автоматический стиль");return;}
        int matched=0;Set<String> seen=new HashSet<>();for(ResolveInfo r:apps)if(seen.add(r.activityInfo.packageName)&&p.has(r))matched++;
        packStatus.setText("Droplet подключён · "+matched+" из "+seen.size()+" приложений");
    }
    private void loadPack(Uri uri){
        if(busy)return;busy=true;export.setEnabled(false);importPack.setEnabled(false);refreshPack.setEnabled(false);packStatus.setText("Читаем набор…");
        worker.execute(()->{IconPack result=null;String error=null;try{
            File f=new File(getFilesDir(),"droplet.apk");
            if(uri!=null){
                File tmp=new File(getFilesDir(),"droplet.tmp.apk");
                try{
                    try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){
                        if(in==null)throw new IOException("Файл не найден");byte[] buf=new byte[65536];int n;long size=0;
                        while((n=in.read(buf))!=-1){size+=n;if(size>300L*1024*1024)throw new IOException("APK слишком большой");out.write(buf,0,n);}
                    }
                    IconPack.fromArchive(this,tmp);
                    java.nio.file.Files.move(tmp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    result=IconPack.fromArchive(this,f);
                }finally{tmp.delete();}
            }else{
                try{result=IconPack.fromInstalled(this);}catch(Exception ignored){}
                if(result==null&&f.isFile())result=IconPack.fromArchive(this,f);
            }
        }catch(Exception e){error=e.getMessage();}
        IconPack next=result;String failure=error;
        runOnUiThread(()->{if(isDestroyed())return;busy=false;
            if(next!=null)pack=next;
            updatePackStatus();
            if(failure!=null)packStatus.append("\nОшибка импорта: "+failure);
            importPack.setEnabled(true);refreshPack.setEnabled(true);export.setEnabled(!apps.isEmpty());updatePreviews();
        });});
    }
    private LinearLayout panel(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(16),dp(16),dp(16));GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff18212e,0xff10151e});g.setCornerRadius(dp(24));g.setStroke(dp(1),0xff2e3b4b);l.setBackground(g);return l;}
    private void styleButton(Button b,String label,boolean primary){b.setText(label);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(primary?0xff101925:0xffe4edf7);b.setMinHeight(dp(52));GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,primary?new int[]{0xffe1f1ff,0xff9cb9d4}:new int[]{0xff182330,0xff10151e});g.setCornerRadius(dp(18));g.setStroke(dp(1),0xff3d5065);b.setBackground(g);}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private void add(LinearLayout root,View view,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);root.addView(view,lp);}
    private void initPreviews(){samples.removeAllViews();previews.clear();previewApps.clear();Set<String> seen=new HashSet<>();for(ResolveInfo r:apps){if(!seen.add(r.activityInfo.packageName))continue;ImageView im=new ImageView(this);im.setScaleType(ImageView.ScaleType.FIT_CENTER);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(70),1);lp.setMargins(dp(2),0,dp(2),0);samples.addView(im,lp);previews.add(im);previewApps.add(r);if(previews.size()==4)break;} updatePreviews();}
    private void updatePreviews(){for(int i=0;i<previews.size();i++){try{previews.get(i).setImageBitmap(render(previewApps.get(i),opacity.getProgress(),removeBackground.isChecked(),cutColors.isChecked()));}catch(Exception ignored){}}}
    private Bitmap render(ResolveInfo r,int alpha,boolean remove,boolean cut){
        IconPack pck=pack;if(pck!=null){Bitmap prepared=pck.render(r,SIZE);if(prepared!=null)return prepared;}
        Drawable d=r.loadIcon(getPackageManager()); Bitmap raw=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(raw);
        boolean mono=false;
        if(d instanceof AdaptiveIconDrawable){
            AdaptiveIconDrawable adaptive=(AdaptiveIconDrawable)d;Drawable fg=null;
            if(android.os.Build.VERSION.SDK_INT>=33){fg=adaptive.getMonochrome();mono=fg!=null;}
            if(fg==null)fg=adaptive.getForeground();
            if(fg!=null){fg.setBounds(0,0,SIZE,SIZE);fg.draw(c);}
        }
        if(!hasVisible(raw)){mono=false;c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);d.setBounds(10,10,182,182);d.draw(c);}
        int[] pixels=new int[SIZE*SIZE];raw.getPixels(pixels,0,SIZE,0,0,SIZE,SIZE);
        int[] palette=new int[4096];int samples=0;int left=SIZE,top=SIZE,right=-1,bottom=-1,visible=0;
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)if(Color.alpha(pixels[y*SIZE+x])>80){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y);visible++;}
        if(right<left){raw.recycle();return Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);}
        // Sample the perimeter of the actual icon artwork, not the transparent outer padding.
        for(int k=0;k<32;k++){
            int x=left+(right-left)*k/31,y=top+(bottom-top)*k/31;
            for(int j=top;j<=bottom;j++)if(Color.alpha(pixels[j*SIZE+x])>210){palette[bucket(pixels[j*SIZE+x])]++;samples++;break;}
            for(int j=bottom;j>=top;j--)if(Color.alpha(pixels[j*SIZE+x])>210){palette[bucket(pixels[j*SIZE+x])]++;samples++;break;}
            for(int j=left;j<=right;j++)if(Color.alpha(pixels[y*SIZE+j])>210){palette[bucket(pixels[y*SIZE+j])]++;samples++;break;}
            for(int j=right;j>=left;j--)if(Color.alpha(pixels[y*SIZE+j])>210){palette[bucket(pixels[y*SIZE+j])]++;samples++;break;}
        }
        int best=0;for(int i=1;i<palette.length;i++)if(palette[i]>palette[best])best=i;
        int bg=Color.rgb(((best>>8)&15)*16+8,((best>>4)&15)*16+8,(best&15)*16+8);
        boolean flat=!mono&&samples>0&&palette[best]>=samples*0.42f&&visible>0.42f*(right-left+1)*(bottom-top+1);
        int different=0;if(flat)for(int v:pixels)if(Color.alpha(v)>100&&rgbDistance(v,bg)>0.22f)different++;
        // Keep simple single-colour symbols intact rather than accidentally deleting them.
        flat=flat&&different>visible*0.035f&&different<visible*0.85f;
        int[] symbols=new int[pixels.length];int x0=SIZE,y0=SIZE,x1=-1,y1=-1;
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++){
            int i=y*SIZE+x,v=pixels[i],pa=Color.alpha(v),red=Color.red(v),green=Color.green(v),blue=Color.blue(v);
            float mask=flat?Math.max(0f,Math.min(1f,(rgbDistance(v,bg)-0.07f)/0.31f)):1f;
            if(cut){int chroma=Math.max(red,Math.max(green,blue))-Math.min(red,Math.min(green,blue));mask*=Math.max(0f,Math.min(1f,(16f-chroma)/12f));}
            // Glyph opacity is independent from glass density: icons stay legible.
            int aa=Math.round(pa*0.94f*mask);
            int shade=mono||flat?248:Math.round(188+62*luminance(v));
            symbols[i]=aa==0?0:Color.argb(aa,shade,shade,shade);
            if(aa>90){x0=Math.min(x0,x);y0=Math.min(y0,y);x1=Math.max(x1,x);y1=Math.max(y1,y);}
        }
        raw.setPixels(symbols,0,SIZE,0,0,SIZE,SIZE);
        Bitmap out=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);Paint p=new Paint(3);
        float strength=alpha/100f;RectF tile=new RectF(7,7,185,185);float radius=43f;
        if(!remove){
            p.setShader(new LinearGradient(12,7,165,190,new int[]{Color.argb(Math.round(42*strength),255,255,255),Color.argb(Math.round(6*strength),245,245,245),Color.argb(Math.round(24*strength),255,255,255)},new float[]{0f,0.52f,1f},Shader.TileMode.CLAMP));canvas.drawRoundRect(tile,radius,radius,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setShader(new LinearGradient(7,7,185,185,new int[]{Color.argb(Math.round(155*strength),255,255,255),Color.argb(Math.round(15*strength),255,255,255),Color.argb(Math.round(85*strength),255,255,255)},null,Shader.TileMode.CLAMP));canvas.drawRoundRect(tile,radius,radius,p);p.setShader(null);p.setStyle(Paint.Style.FILL);
        }
        if(x1>=x0&&y1>=y0){
            x0=Math.max(0,x0-2);y0=Math.max(0,y0-2);x1=Math.min(SIZE-1,x1+2);y1=Math.min(SIZE-1,y1+2);
            int w=x1-x0+1,h=y1-y0+1;float scale=126f/Math.max(w,h),dw=w*scale,dh=h*scale;
            p.setColor(Color.WHITE);p.setAlpha(255);canvas.drawBitmap(raw,new Rect(x0,y0,x1+1,y1+1),new RectF((SIZE-dw)/2,(SIZE-dh)/2,(SIZE+dw)/2,(SIZE+dh)/2),p);
        }
        raw.recycle();return out;
    }
    private static int bucket(int v){return ((Color.red(v)>>4)<<8)|((Color.green(v)>>4)<<4)|(Color.blue(v)>>4);}
    private static float rgbDistance(int a,int b){return Math.max(Math.abs(Color.red(a)-Color.red(b)),Math.max(Math.abs(Color.green(a)-Color.green(b)),Math.abs(Color.blue(a)-Color.blue(b))))/255f;}
    private static float luminance(int v){return (0.2126f*Color.red(v)+0.7152f*Color.green(v)+0.0722f*Color.blue(v))/255f;}
    private static boolean hasVisible(Bitmap b){for(int y=0;y<SIZE;y+=6)for(int x=0;x<SIZE;x+=6)if(Color.alpha(b.getPixel(x,y))>20)return true;return false;}
    private void pickFolder(boolean auto){exportAfterFolder=auto;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,FOLDER);}
    private void chooseFile(){if(busy)return;pendingOpacity=opacity.getProgress();pendingRemove=removeBackground.isChecked();pendingCut=cutColors.isChecked();pendingTitle="Mistral Glass 0.6 "+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date());String saved=getPreferences(0).getString("themeFolder",null);if(saved==null){pickFolder(true);return;}exportToFolder(Uri.parse(saved));}
    private void exportToFolder(Uri tree){
        if(busy)return;String title=pendingTitle;int a=pendingOpacity;boolean remove=pendingRemove,cut=pendingCut;busy=true;export.setEnabled(false);status.setText("Создаём стеклянные иконки…");
        worker.execute(()->{Uri uri=null;try{
            Uri dir=android.provider.DocumentsContract.buildDocumentUriUsingTree(tree,android.provider.DocumentsContract.getTreeDocumentId(tree));
            uri=android.provider.DocumentsContract.createDocument(getContentResolver(),dir,"application/x-hnt",title+".hnt");
            if(uri==null)throw new IOException("Не удалось создать файл темы");
            String actual=displayName(uri);
            if(actual==null||!actual.toLowerCase(Locale.ROOT).endsWith(".hnt")){
                Uri renamed=android.provider.DocumentsContract.renameDocument(getContentResolver(),uri,title+".hnt");
                if(renamed!=null)uri=renamed;
                actual=displayName(uri);
                if(actual==null||!actual.toLowerCase(Locale.ROOT).endsWith(".hnt"))throw new IOException("Файловый менеджер не сохранил расширение .hnt");
            }
            List<ResolveInfo> list=new ArrayList<>(getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
            int count=writeTheme(uri,title,a,remove,cut,list);
            runOnUiThread(()->{if(isDestroyed())return;busy=false;export.setEnabled(true);status.setText("Тема сохранена · "+count+" приложений. Подтвердите применение в HONOR Темах.");launchThemes();});
        }catch(Exception e){if(uri!=null){try{android.provider.DocumentsContract.deleteDocument(getContentResolver(),uri);}catch(Exception ignored){}}runOnUiThread(()->{if(isDestroyed())return;busy=false;export.setEnabled(true);status.setText("Ошибка сохранения. Выберите папку HONOR/Themes повторно. "+e.getMessage());});}});
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("title",pendingTitle);b.putInt("alpha",pendingOpacity);b.putBoolean("remove",pendingRemove);b.putBoolean("cut",pendingCut);b.putBoolean("autoFolder",exportAfterFolder);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PACK&&result==RESULT_OK&&data!=null&&data.getData()!=null){loadPack(data.getData());return;}if(request!=FOLDER||result!=RESULT_OK||data==null||data.getData()==null)return;Uri tree=data.getData();try{getContentResolver().takePersistableUriPermission(tree,data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));getPreferences(0).edit().putString("themeFolder",tree.toString()).apply();status.setText("Папка тем сохранена");if(exportAfterFolder){exportAfterFolder=false;exportToFolder(tree);}}catch(Exception e){status.setText("Нет доступа к папке. Выберите HONOR/Themes.");}}
    private String displayName(Uri uri){try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){return c!=null&&c.moveToFirst()?c.getString(0):null;}}
    private void launchThemes(){for(String pkg:new String[]{"com.hihonor.android.thememanager","com.huawei.android.thememanager"}){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null){startActivity(i);return;}}Toast.makeText(this,"Откройте приложение Темы вручную",Toast.LENGTH_LONG).show();}
    private static byte[] png(Bitmap b)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();if(!b.compress(Bitmap.CompressFormat.PNG,100,o))throw new IOException("PNG encoding failed");return o.toByteArray();}
    private static void stored(ZipOutputStream z,String name,byte[] bytes)throws IOException{CRC32 crc=new CRC32();crc.update(bytes);ZipEntry e=new ZipEntry(name);e.setMethod(ZipEntry.STORED);e.setSize(bytes.length);e.setCompressedSize(bytes.length);e.setCrc(crc.getValue());z.putNextEntry(e);z.write(bytes);z.closeEntry();}
    private static byte[] jpeg(Bitmap b)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();if(!b.compress(Bitmap.CompressFormat.JPEG,90,o))throw new IOException("JPEG encoding failed");return o.toByteArray();}
    private int writeTheme(Uri uri,String title,int alpha,boolean remove,boolean cut,List<ResolveInfo> list)throws IOException{
        Set<String> packages=new HashSet<>(), names=new HashSet<>();ArrayList<Bitmap> sample=new ArrayList<>();File inner=File.createTempFile("icons-",".zip",getCacheDir());
        try{
            try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(inner))){for(ResolveInfo r:list){String pkg=r.activityInfo.packageName,cls=r.activityInfo.name;if(!pkg.matches("[A-Za-z0-9_.$]+"))continue;Bitmap b;try{b=render(r,alpha,remove,cut);}catch(RuntimeException ex){continue;}try{byte[] bytes=png(b);if(names.add(pkg+".png")){stored(z,pkg+".png",bytes);packages.add(pkg);}if(cls!=null&&cls.matches("[A-Za-z0-9_.$]+")&&names.add(cls+".png"))stored(z,cls+".png",bytes);if(sample.size()<12)sample.add(b.copy(Bitmap.Config.ARGB_8888,false));}finally{b.recycle();}}
                Bitmap clear=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);byte[] transparent=png(clear);stored(z,"icon_background.png",transparent);stored(z,"icon_border.png",transparent);clear.recycle();}
            if(packages.isEmpty())throw new IOException("Нет доступных приложений");
            Bitmap cover=Bitmap.createBitmap(720,1280,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(cover);Paint p=new Paint(3);p.setShader(new LinearGradient(0,0,720,1280,new int[]{0xff091719,0xff34565a,0xff0b1115},null,Shader.TileMode.CLAMP));c.drawPaint(p);p.setShader(null);p.setColor(0xffe6f4f5);p.setTextSize(60);p.setTypeface(Typeface.create("sans-serif-medium",0));c.drawText("Mistral Glass",54,145,p);p.setTextSize(28);c.drawText("Opacity / "+alpha+"%",56,200,p);for(int i=0;i<sample.size();i++){int x=65+(i%3)*205,y=300+(i/3)*205;c.drawBitmap(sample.get(i),null,new Rect(x,y,x+170,y+170),p);}byte[] preview=jpeg(cover);Bitmap thumb=Bitmap.createScaledBitmap(cover,180,320,true);byte[] small=jpeg(thumb);thumb.recycle();cover.recycle();
            String xml="<?xml version=\"1.0\" encoding=\"utf-8\"?><HnTheme><title>"+title+"</title><title-cn>"+title+"</title-cn><author>Mistral Glass</author><designer>Mistral Glass</designer><version>11.0</version><font>Default</font></HnTheme>";
            OutputStream stream=getContentResolver().openOutputStream(uri,"w");if(stream==null)throw new IOException("Не удалось открыть файл");
            try(ZipOutputStream out=new ZipOutputStream(stream)){stored(out,"preview/",new byte[0]);stored(out,"preview/icon_small.jpg",small);stored(out,"preview/icon_small_1.jpg",small);stored(out,"preview/cover.jpg",preview);stored(out,"preview/preview_icons_0.jpg",preview);stored(out,"preview/preview_unlock_0.jpg",preview);stored(out,"unlock/",new byte[0]);stored(out,"unlock/theme.xml","<?xml version=\"1.0\" encoding=\"utf-8\"?><theme/>".getBytes(StandardCharsets.UTF_8));stored(out,"description.xml",xml.getBytes(StandardCharsets.UTF_8));stored(out,"icons",java.nio.file.Files.readAllBytes(inner.toPath()));}
            return packages.size();
        }finally{inner.delete();for(Bitmap b:sample)b.recycle();}
    }
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}

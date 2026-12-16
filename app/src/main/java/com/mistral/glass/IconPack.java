package com.mistral.glass;

import android.content.Context;
import android.content.pm.*;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;

final class IconPack {
    private static final String PKG="com.droplet.iconpack";
    private final Resources resources;
    private final String packageName;
    private final Map<String,Integer> components=new HashMap<>();
    private final Map<String,Integer> packages=new HashMap<>();
    private IconPack(Resources res,String pkg)throws Exception {
        resources=res;packageName=pkg;
        try(InputStream in=res.getAssets().open("appfilter.xml")){
            XmlPullParser x=Xml.newPullParser();x.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);x.setInput(in,"UTF-8");read(x);
        }catch(IOException e){
            int id=res.getIdentifier("appfilter","xml",pkg);if(id==0)throw new IOException("Нет appfilter.xml");
            try(android.content.res.XmlResourceParser x=res.getXml(id)){read(x);}
        }
        if(components.isEmpty())throw new IOException("В наборе нет доступных иконок");
    }
    static IconPack fromInstalled(Context context)throws Exception{
        return new IconPack(context.getPackageManager().getResourcesForApplication(PKG),PKG);
    }
    static IconPack fromArchive(Context context,File file)throws Exception{
        PackageManager pm=context.getPackageManager();PackageInfo info=pm.getPackageArchiveInfo(file.getAbsolutePath(),0);
        if(info==null||!PKG.equals(info.packageName)||info.applicationInfo==null)throw new IOException("Выберите оригинальный APK Droplet");
        ApplicationInfo ai=info.applicationInfo;ai.sourceDir=file.getAbsolutePath();ai.publicSourceDir=file.getAbsolutePath();
        return new IconPack(pm.getResourcesForApplication(ai),info.packageName);
    }
    private void read(XmlPullParser x)throws Exception{
        for(int t=x.getEventType();t!=XmlPullParser.END_DOCUMENT;t=x.next()){
            if(t!=XmlPullParser.START_TAG||!"item".equals(x.getName()))continue;
            String c=x.getAttributeValue(null,"component"),d=x.getAttributeValue(null,"drawable");if(c==null||d==null)continue;
            int id=resources.getIdentifier(d,"drawable",packageName);if(id==0)id=resources.getIdentifier(d,"mipmap",packageName);if(id==0)continue;
            if(c.startsWith("ComponentInfo{")&&c.endsWith("}"))c=c.substring(14,c.length()-1);
            int slash=c.indexOf('/');String pkg=slash<0?c:c.substring(0,slash);String cls=slash<0?"":c.substring(slash+1);
            if(cls.startsWith("."))cls=pkg+cls;
            if(!pkg.isEmpty()){packages.putIfAbsent(pkg,id);components.putIfAbsent(pkg+"/"+cls,id);}
        }
    }
    private Integer lookup(ResolveInfo r){
        String p=r.activityInfo.packageName,c=r.activityInfo.name;Integer id=components.get(p+"/"+c);return id!=null?id:packages.get(p);
    }
    boolean has(ResolveInfo r){return lookup(r)!=null;}
    Bitmap render(ResolveInfo r,int size){
        Integer id=lookup(r);if(id==null)return null;
        try{Drawable d=resources.getDrawable(id,null);Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);d.setBounds(0,0,size,size);d.draw(new Canvas(b));return b;}catch(RuntimeException e){return null;}
    }
}

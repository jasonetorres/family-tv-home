package app.familytv.launcher;

import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.*;
import java.util.Calendar;

/** Rotating winter-holiday base scenes for Live Weather, in season (Settings › Holiday mode).
 *  Seven illustrated paintings share the existing WeatherFx overlays (snow, rain, wind, stars, window flicker)
 *  and a day / dusk / night look. The lakeside village reuses the official wpa_xmas_* pictures; the other six
 *  are daytime paintings color-graded at runtime (so we don't ship 18 extra bitmaps).
 *
 *  Cadence is Settings › Holiday wallpapers (Daily by default): the scene follows a time slot, and also
 *  advances when Home comes back after a 30-minute break. Prefs: holiday_wp_mode, holiday_wp_shift.
 *  QA: am start … --ei luma.holiday_scene 0-6. */
final class HolidayScenes {
    static final int COUNT=7;
    static final String[] IDS={"village","cabin","forest","aurora","square","sleigh","starfield"};
    static final String[] NAMES={"Snowy village","Cozy cabin","Pine forest","Frozen lake","Town square","Village rooftops","Snowy starfield"};
    static final int WAKE_MIN=30;
    /** 0 village … 6 starfield; QA only, not saved. -1 follows the rotation. */
    static int fakeScene=-1;
    // Color matrices fitted to the official village day→dusk and day→night pair (RGB, 0–255, plus a bias).
    static final float[] DUSK={
        0.406942f,1.472064f,-1.155419f,0,76.07121f,
        0.281525f,0.949229f,-0.775768f,0,85.36263f,
       -0.071789f,0.360810f, 0.069449f,0,100.0760f,
        0,0,0,1,0};
    static final float[] NIGHT={
        0.595746f,0.652379f,-1.349258f,0,97.95138f,
        0.447118f,0.693636f,-1.121697f,0,113.6379f,
        0.374643f,0.672173f,-0.877489f,0,139.5649f,
        0,0,0,1,0};
    static final int[] DAY={
        0, // village uses the official trio
        R.drawable.wpa_holi_cabin,R.drawable.wpa_holi_forest,R.drawable.wpa_holi_aurora,
        R.drawable.wpa_holi_square,R.drawable.wpa_holi_sleigh,R.drawable.wpa_holi_starfield};
    static final int[] VILLAGE={R.drawable.wpa_xmas_day,R.drawable.wpa_xmas_dusk,R.drawable.wpa_xmas_night};

    static String mode(SharedPreferences p){String m=p.getString("holiday_wp_mode","daily");return m==null||m.isEmpty()?"daily":m;}
    static int hours(SharedPreferences p){String m=mode(p);return m.equals("8h")?8:24;}
    /** Slot from the (possibly QA) holiday calendar, so luma.date previews the right day's picture. */
    static int slot(SharedPreferences p){
        Calendar c=Holiday.today();
        long hours=c.get(Calendar.YEAR)*366L+c.get(Calendar.DAY_OF_YEAR); // day number
        hours=hours*24+c.get(Calendar.HOUR_OF_DAY);
        return (int)(hours/hours(p));
    }
    static int current(SharedPreferences p){
        if(fakeScene>=0)return Math.floorMod(fakeScene,COUNT);
        if(!Holiday.theme(p))return 0;
        return Math.floorMod(slot(p)+p.getInt("holiday_wp_shift",0),COUNT);
    }
    /** A compact key so the wallpaper compositor knows when to crossfade. */
    static int key(SharedPreferences p,int cond,int tod){return current(p)*18+cond*3+tod;}

    /** Home came back: maybe advance one scene. True if the picture should change. */
    static boolean onWake(SharedPreferences p){
        if(!Holiday.theme(p))return false;
        String m=mode(p);
        if(m.equals("hold"))return false;
        long now=System.currentTimeMillis(),last=p.getLong("holiday_wp_away",0);
        boolean nudge=m.equals("wake")?last>0:last>0&&now-last>=WAKE_MIN*60000L;
        if(!nudge)return false;
        int before=current(p);
        p.edit().putInt("holiday_wp_shift",p.getInt("holiday_wp_shift",0)+1).putLong("holiday_wp_away",now).apply();
        return current(p)!=before;
    }
    static void onPause(SharedPreferences p){if(Holiday.theme(p))p.edit().putLong("holiday_wp_away",System.currentTimeMillis()).apply();}

    /** Daytime painting (or the official village variant), graded and overlaid for tod and weather. Caller recycles. */
    static Bitmap render(Resources res,int scene,int tod,int cond){
        scene=Math.floorMod(scene,COUNT);tod=Math.max(0,Math.min(2,tod));
        BitmapFactory.Options o=new BitmapFactory.Options();o.inPreferredConfig=Bitmap.Config.ARGB_8888;o.inMutable=true;
        Bitmap src;
        if(scene==0)src=BitmapFactory.decodeResource(res,VILLAGE[tod],o);
        else src=BitmapFactory.decodeResource(res,DAY[scene],o);
        if(src==null)return null;
        Bitmap out=src;
        if(scene!=0&&tod>0){out=grade(src,tod==1?DUSK:NIGHT);punchWindows(src,out,tod);if(out!=src)src.recycle();
            Canvas c=new Canvas(out);
            if(tod==1)horizon(c,out.getWidth(),out.getHeight());
            if(tod==2)moon(c,out.getWidth(),out.getHeight());
            if(scene==3)aurora(c,out.getWidth(),out.getHeight(),tod);
            if(scene==5)sleigh(c,out.getWidth(),out.getHeight(),tod);
        }
        if(cond!=0&&cond!=3){Bitmap washed=wash(out,cond);if(washed!=out){out.recycle();out=washed;}}
        return out;
    }

    private static Bitmap grade(Bitmap src,float[] matrix){
        Bitmap out=Bitmap.createBitmap(src.getWidth(),src.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out);Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(matrix)));
        c.drawBitmap(src,0,0,p);return out;
    }
    /** Official dusk has a peach horizon the matrix alone under-represents. */
    private static void horizon(Canvas c,int w,int h){
        Paint p=new Paint();p.setShader(new LinearGradient(0,h*0.14f,0,h*0.52f,new int[]{0x00FFAA8C,0x62FFAA8C,0x00FFAA8C},new float[]{0,.5f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h*0.55f,p);
    }
    private static void punchWindows(Bitmap day,Bitmap out,int tod){
        int w=day.getWidth(),h=day.getHeight();int[] d=new int[w*h],o=new int[w*h];
        day.getPixels(d,0,w,0,0,w,h);out.getPixels(o,0,w,0,0,w,h);
        for(int i=0;i<d.length;i++){
            int r=(d[i]>>16)&255,g=(d[i]>>8)&255,b=d[i]&255;
            if(r<=160||g<=90||b>=160||r-b<=40)continue;
            int or=(o[i]>>16)&255,og=(o[i]>>8)&255,ob=o[i]&255;
            if(tod==1){or=Math.min(255,Math.max(or,r)+10);og=Math.min(255,Math.max(og,g-10));ob=(int)(ob*.85f);}
            else{or=Math.max(or,r);og=Math.max(og,g-5);if(r>190&&r-b>70){or=255;og=Math.min(230,og+40);ob=(int)(ob*.4f);}}
            o[i]=0xFF000000|(or<<16)|(Math.max(0,Math.min(255,og))<<8)|Math.max(0,Math.min(255,ob));
        }
        out.setPixels(o,0,w,0,0,w,h);
    }
    private static void moon(Canvas c,int w,int h){
        float cx=w*.22f,cy=h*.16f,r=h*.045f;Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x1EE6F0FF);c.drawCircle(cx,cy,r*1.8f,p);
        p.setColor(0x3CE6F0FF);c.drawCircle(cx,cy,r*1.25f,p);
        p.setColor(0xDCE6F0FF);c.drawCircle(cx,cy,r,p);
    }
    private static void aurora(Canvas c,int w,int h,int tod){
        int base=tod==2?110:70;
        int[] cols={Color.argb(base,80,230,170),Color.argb((int)(base*.75f),60,170,220),Color.argb((int)(base*.6f),150,255,200)};
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setMaskFilter(new BlurMaskFilter(h*0.018f,BlurMaskFilter.Blur.NORMAL));
        for(int i=0;i<3;i++){
            Path path=new Path();float y0=h*(.08f+.07f*i),half=h*(.045f+.01f*i);
            path.moveTo(0,y0);
            for(int x=0;x<=w;x+=16){float q=x/(float)w;float y=y0+(float)(Math.sin(q*2.6+i*1.3)*h*.07+Math.sin(q*6.5+i*.7)*h*.025);path.lineTo(x,y-half);}
            for(int x=w;x>=0;x-=16){float q=x/(float)w;float y=y0+(float)(Math.sin(q*2.6+i*1.3)*h*.07+Math.sin(q*6.5+i*.7)*h*.025);path.lineTo(x,y+half);}
            path.close();p.setColor(cols[i]);c.drawPath(path,p);
        }
        p.setMaskFilter(null);
    }
    private static void sleigh(Canvas c,int w,int h,int tod){
        float x0=w*.58f,y0=h*.15f,s=h*.026f;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(tod==2?0xE6101628:0xC8281E37);p.setStrokeWidth(Math.max(2,s*.16f));p.setStrokeCap(Paint.Cap.ROUND);
        if(tod==2){Paint g=new Paint(Paint.ANTI_ALIAS_FLAG);g.setColor(0x3CFFD26E);g.setMaskFilter(new BlurMaskFilter(s*.8f,BlurMaskFilter.Blur.NORMAL));c.drawCircle(x0-s*1.6f,y0,s*1.4f,g);}
        for(int i=0;i<4;i++){
            float cx=x0+i*s*2.6f,cy=y0-i*s*.15f;
            c.drawOval(cx-s*1.05f,cy-s*.38f,cx+s*1.05f,cy+s*.38f,p);
            c.drawOval(cx+s*.7f,cy-s*.43f,cx+s*1.2f,cy-s*.15f+.28f*s,p);
            c.drawLine(cx-s*.4f,cy,cx-s*.5f,cy+s*.7f,p);c.drawLine(cx+s*.3f,cy,cx+.2f*s,cy+s*.7f,p);
            c.drawLine(cx+s*.9f,cy-s*.3f,cx+s*.7f,cy-s*.8f,p);c.drawLine(cx+s*.9f,cy-s*.3f,cx+s*1.15f,cy-s*.75f,p);
        }
        float sx=x0-s*2.8f,sy=y0+s*.2f;
        Path body=new Path();body.moveTo(sx,sy);body.lineTo(sx+s*2.2f,sy-s*.2f);body.lineTo(sx+s*2.4f,sy+s*.7f);body.lineTo(sx+s*.1f,sy+s*.85f);body.close();c.drawPath(body,p);
        p.setStyle(Paint.Style.STROKE);c.drawArc(sx-s*.2f,sy+s*.4f,sx+s*2.5f,sy+s*1.5f,0,180,false,p);
        c.drawLine(sx+s*2.2f,sy,x0-s*.4f,y0,p);p.setStyle(Paint.Style.FILL);
    }
    private static Bitmap wash(Bitmap src,int cond){
        Bitmap out=Bitmap.createBitmap(src.getWidth(),src.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out);c.drawBitmap(src,0,0,null);
        Paint p=new Paint();int color,alpha;
        if(cond==1){color=0xFFC8D2DC;alpha=20;}
        else if(cond==2){color=0xFF465A78;alpha=36;}
        else if(cond==4){color=0xFFD2DAE1;alpha=76;}
        else if(cond==5){color=0xFF1E283C;alpha=76;}
        else return src;
        p.setColor((alpha<<24)|(color&0x00FFFFFF));c.drawRect(0,0,out.getWidth(),out.getHeight(),p);
        if(cond==5){p.setColor(0x26000000);c.drawRect(0,0,out.getWidth(),out.getHeight()*.45f,p);}
        return out;
    }
}

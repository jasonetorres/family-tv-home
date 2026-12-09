package app.familytv.launcher;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Light holiday trim for Home. Cards get a shallow snow cap along the top edge (behind the title, so type
 *  stays readable from the sofa). The header is a short string of lights under the greeting — not a second
 *  copy of the wallpaper lights (those stay in WeatherFx, and are skipped on the Christmas snow art).
 *  No bitmaps; the header twinkles at ~12 fps only while motion is on. */
final class HolidayDecor extends View {
    static final int CARD=0, HEADER=1;
    final int kind;final float u;final boolean light,animate;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    final long t0=SystemClock.uptimeMillis();
    static final int[] BULBS={0xFFE4453A,0xFF2FA35A,0xFFFFD36B,0xFFF6F1E4,0xFFE4453A,0xFF2FA35A,0xFFFFD36B};
    HolidayDecor(Context c,float unit,int kind,boolean light,boolean animate){
        super(c);this.kind=kind;u=unit;this.light=light;this.animate=animate&&kind==HEADER;
        setWillNotDraw(false);setFocusable(false);setClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),t=(SystemClock.uptimeMillis()-t0)/1000f;
        if(kind==HEADER)lights(c,w,h,t);else card(c,w,h);
        if(animate&&isShown())postInvalidateDelayed(80);
    }
    private void lights(Canvas c,float w,float h,float t){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,1.2f*u));p.setColor(light?0x99252820:0xCC1A1C16);
        path.reset();int sag=3;float seg=w/sag,mid=h*.28f,low=h*.88f;
        path.moveTo(0,mid);
        for(int s=0;s<sag;s++)path.quadTo(s*seg+seg/2,low,(s+1)*seg,mid);
        c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
        int n=0;
        for(int s=0;s<sag;s++)for(int k=1;k<6;k++){
            float q=k/6f,x=s*seg+q*seg,y=mid+4*q*(1-q)*(low-mid);
            int col=BULBS[n%BULBS.length];
            float tw=.62f+.38f*(float)Math.sin(t*(1.05f+(n%4)*.32f)+n*1.7f);
            p.setColor(col);p.setAlpha((int)(70*tw));c.drawCircle(x,y,5.0f*u,p);
            p.setAlpha((int)(210+45*tw));c.drawCircle(x,y,2.15f*u,p);
            n++;
        }
        // A tiny holly sprig at the left, so the wire has a starting point and the greeting stays clear above.
        holly(c,5.5f*u,h*.45f,1f);
        p.setAlpha(255);
    }
    private void card(Canvas c,float w,float h){
        float r=22*u;
        path.reset();path.addRoundRect(0,0,w,h,r,r,Path.Direction.CW);
        int save=c.save();c.clipPath(path);
        // Shallow cap only: titles sit around 13 design units, so the snow stays in the top ~6.
        p.setStyle(Paint.Style.FILL);p.setColor(light?0xE8FFFFFF:0xD6F4F7FB);
        path.reset();path.moveTo(0,0);path.lineTo(w,0);path.lineTo(w,3.2f*u);
        int bumps=Math.max(4,(int)(w/(26*u)));
        for(int i=bumps;i>=0;i--){
            float x=w*i/(float)bumps;
            float dip=3.2f*u+(i%2==0?2.4f*u:1.2f*u);
            path.quadTo(x+w/(2f*bumps),dip,x,3.2f*u);
        }
        path.close();c.drawPath(path,p);
        p.setColor(light?0x66FFFFFF:0x55FFFFFF);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.6f*u);
        c.drawLine(r,1.8f*u,w-r,1.8f*u,p);p.setStyle(Paint.Style.FILL);
        c.restoreToCount(save);
        p.setAlpha(255);
    }
    private void holly(Canvas c,float cx,float cy,float s){
        p.setStyle(Paint.Style.FILL);p.setColor(Holiday.PINE);
        leaf(c,cx-2.2f*u*s,cy,10*u*s,5.2f*u*s,-38);
        leaf(c,cx+2.2f*u*s,cy,10*u*s,5.2f*u*s,42);
        p.setColor(Holiday.BERRY);
        c.drawCircle(cx-1.1f*u*s,cy+1.4f*u*s,1.35f*u*s,p);
        c.drawCircle(cx+1.3f*u*s,cy+1.1f*u*s,1.2f*u*s,p);
        c.drawCircle(cx,cy-0.2f*u*s,1.15f*u*s,p);
    }
    private void leaf(Canvas c,float cx,float cy,float len,float hw,float deg){
        c.save();c.rotate(deg,cx,cy);
        path.reset();path.moveTo(cx-len/2,cy);
        path.quadTo(cx,cy-hw,cx+len/2,cy);
        path.quadTo(cx,cy+hw,cx-len/2,cy);
        path.close();c.drawPath(path,p);
        c.restore();
    }
}

package app.familytv.launcher;

import android.content.SharedPreferences;
import java.util.Calendar;

/** Christmas season (Settings › Holiday mode, Auto/Off).
 *  Nov 25–Dec 26: festive Home chrome (greeting, gold/red focus rings, card snow caps, header lights).
 *  Nov 25–Dec 25: countdown badge (Dec 25: Merry Christmas).
 *  Dec 1–26: holiday snow art and string lights over the other weather (existing wallpaper treatment).
 *  QA: am start … --es luma.date 2026-12-01. */
final class Holiday {
    /** Warm gold for holiday focus rings and card trim. Deeper on light cards so it holds on white frost. */
    static final int GOLD_LIGHT=0xFFC9A227,GOLD_DARK=0xFFFFD56A;
    /** Soft crimson companion for the double focus ring. */
    static final int CRIMSON_LIGHT=0xFFB4232C,CRIMSON_DARK=0xFFE04A4A;
    /** Pine green for holly leaves. */
    static final int PINE=0xFF2FA35A,BERRY=0xFFE4453A;
    static String fakeDate; // yyyy-MM-dd, QA only, not saved
    static Calendar today(){
        Calendar c=Calendar.getInstance();
        if(fakeDate!=null)try{String[] f=fakeDate.split("-");c.set(Integer.parseInt(f[0]),Integer.parseInt(f[1])-1,Integer.parseInt(f[2]));}catch(RuntimeException ignored){}
        return c;
    }
    static boolean on(SharedPreferences p){return p.getBoolean("holiday_auto",FamilyConfig.seasonalDefault());}
    private static int md(Calendar c){return (c.get(Calendar.MONTH)+1)*100+c.get(Calendar.DAY_OF_MONTH);}
    /** Holiday snow art and string lights on the live wallpaper. */
    static boolean lights(SharedPreferences p){int d=md(today());return on(p)&&d>=1201&&d<=1226;}
    /** Festive Home chrome: greeting, card trim, header lights, holiday focus rings. */
    static boolean theme(SharedPreferences p){int d=md(today());return on(p)&&d>=1125&&d<=1226;}
    /** Christmas Eve through Dec 26: the Home screen shows the gift spinner. QA date included. */
    static boolean giftDays(){int d=md(today());return d>=1224&&d<=1226;}
    /** Days until Dec 25 while the badge shows, 0 on Christmas Day, -1 otherwise. */
    static int countdown(SharedPreferences p){
        if(!on(p))return -1;Calendar c=today();int d=md(c);if(d<1125||d>1225)return -1;
        int day=c.get(Calendar.DAY_OF_MONTH);return d<1201?(30-day)+25:25-day;
    }
    static int gold(boolean light){return light?GOLD_LIGHT:GOLD_DARK;}
    static int crimson(boolean light){return light?CRIMSON_LIGHT:CRIMSON_DARK;}
    /** Unfocused card hairline during the season: a quiet gold, not a loud outline. */
    static int edge(boolean light){return light?0x66C9A227:0x59FFD56A;}
    /** Countdown pill copy. The name lives in the greeting, not here. */
    static String badgeText(int until){
        if(until==0)return "Merry Christmas";
        if(until==1)return "1 day until Christmas";
        return until+" days until Christmas";
    }
    /** Everyday "Hello, <name>" (Settings name, else the build greeting from family.json), or a festive prefix in season.
     *  Reuses the existing name slot: "Hello, Example family" becomes "Happy Holidays, Example family" /
     *  "Merry Christmas, Example family". Nothing is hard-coded: the name comes from config or Settings. */
    static String welcome(SharedPreferences p,String name,String built){
        String everyday=(name==null||name.trim().isEmpty())?built:"Hello, "+name.trim();
        if(!theme(p))return everyday;
        String prefix=md(today())==1225?"Merry Christmas":"Happy Holidays";
        if(everyday.startsWith("Hello, "))return prefix+", "+everyday.substring(7);
        return prefix;
    }
}

package app.familytv.launcher;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;

/** Tiny, preloaded earcons: no audio focus, network, music interruption or idle work. */
final class SonicFeedback {
    private final SoundPool pool;
    private int step, open, tick, chime, fanfare, soft;
    private static final float[] VARIATIONS={-.008f,.006f,0,.010f};
    private boolean stepReady, openReady, tickReady, chimeReady, fanfareReady, softReady, released;
    private long lastStep;
    private int variation;
    SonicFeedback(Context context) {
        pool=new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        pool.setOnLoadCompleteListener((p,id,status)-> {
            if(status==0){if(id==step)stepReady=true;if(id==open)openReady=true;if(id==tick)tickReady=true;if(id==chime)chimeReady=true;if(id==fanfare)fanfareReady=true;if(id==soft)softReady=true;}
        });
        step=pool.load(context,R.raw.soft_step,1);
        open=pool.load(context,R.raw.soft_open,1);
        tick=pool.load(context,R.raw.gift_tick,1);
        chime=pool.load(context,R.raw.gift_chime,1);
        fanfare=pool.load(context,R.raw.gift_fanfare,1);
        soft=pool.load(context,R.raw.gift_soft,1);
    }
    void step(float position,int direction) {
        long now=SystemClock.uptimeMillis();
        if(released || !stepReady || now-lastStep<55)return;
        float level=now-lastStep<135?.57f:.76f;
        lastStep=now;
        // A restrained stereo position and tiny timbre variation prevent a harsh machine-gun effect.
        float pan=(Math.max(0,Math.min(1,position))-.5f)*.22f;
        float rate=1+direction*.012f+VARIATIONS[variation++%VARIATIONS.length];
        pool.play(step,level*(1-Math.max(0,pan)),level*(1+Math.min(0,pan)),1,0,rate);
    }
    void open(){if(!released && openReady)pool.play(open,.67f,.67f,2,0,1);}
    /** Short click while the gift wheel is moving. rate is a playback speed, about 0.9–1.3. */
    void tick(float rate){if(!released && tickReady)pool.play(tick,.42f,.42f,1,0,Math.max(.8f,Math.min(1.4f,rate)));}
    /** A small chord when the wheel lands or a trivia answer is right. */
    void chime(){if(!released && chimeReady)pool.play(chime,.62f,.62f,2,0,1);}
    void fanfare(){if(!released && fanfareReady)pool.play(fanfare,.7f,.7f,2,0,1);}
    void soft(){if(!released && softReady)pool.play(soft,.55f,.55f,1,0,1);}
    void release(){released=true;pool.release();}
}

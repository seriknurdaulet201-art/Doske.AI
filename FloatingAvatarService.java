package com.doske.ai;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class FloatingAvatarService extends Service {
    private WindowManager wm; private View avatar; private WindowManager.LayoutParams params;
    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("doske_overlay", "DOSKE AI", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            Notification n = new Notification.Builder(this, "doske_overlay").setContentTitle("DOSKE AI қосулы").setContentText("Қалқымалы аватар іске қосылды").setSmallIcon(android.R.drawable.ic_btn_speak_now).build();
            startForeground(7, n);
        }
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        avatar = new GifAvatar(this);
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(150, 190, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.END; params.x = 12; params.y = 220;
        avatar.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy; boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction()==MotionEvent.ACTION_DOWN) { sx=e.getRawX(); sy=e.getRawY(); ox=params.x; oy=params.y; moved=false; return true; }
                if (e.getAction()==MotionEvent.ACTION_MOVE) { float dx=e.getRawX()-sx, dy=e.getRawY()-sy; if (Math.abs(dx)+Math.abs(dy)>12) moved=true; params.x=ox-(int)dx; params.y=oy+(int)dy; wm.updateViewLayout(avatar,params); return true; }
                if (e.getAction()==MotionEvent.ACTION_UP) { if (!moved) { Intent i=new Intent(thisContext(), MainActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP); i.putExtra("voice_now",true); startActivity(i); } return true; } return true;
            }
        });
        wm.addView(avatar, params);
    }
    private Context thisContext(){ return this; }
    @Override public int onStartCommand(Intent i,int f,int id){ return START_STICKY; }
    @Override public void onDestroy(){ if(wm!=null && avatar!=null) try{wm.removeView(avatar);}catch(Exception ignored){} super.onDestroy(); }
    @Override public IBinder onBind(Intent i){ return null; }

    static class GifAvatar extends View {
        private Movie movie; private long started;
        GifAvatar(Context c){ super(c); try { movie=Movie.decodeStream(c.getAssets().open("avatar.gif")); } catch(Exception ignored){} setLayerType(View.LAYER_TYPE_SOFTWARE,null); }
        @Override protected void onDraw(Canvas c){ super.onDraw(c); if(movie==null){ Paint p=new Paint(3); p.setColor(Color.CYAN); c.drawCircle(getWidth()/2f,getHeight()/2f,55,p); return; } if(started==0) started=SystemClock.uptimeMillis(); int dur=Math.max(1,movie.duration()); movie.setTime((int)((SystemClock.uptimeMillis()-started)%dur)); float scale=Math.min(getWidth()/(float)movie.width(),getHeight()/(float)movie.height()); c.save(); c.scale(scale,scale); movie.draw(c,0,0); c.restore(); postInvalidateOnAnimation(); }
    }
}

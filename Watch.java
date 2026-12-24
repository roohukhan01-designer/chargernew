package com.roohu.charge;
import android.app.*;
import android.content.*;
import android.os.*;
public class Watch extends Service {
  final Handler h = new Handler(Looper.getMainLooper());
  boolean fullDone, lowDone;
  final Runnable full = () -> show("full");
  final BroadcastReceiver r = new BroadcastReceiver() {
    public void onReceive(Context c, Intent i) {
      String a = i.getAction();
      if (Intent.ACTION_POWER_CONNECTED.equals(a)) show("plug");
      else if (Intent.ACTION_BATTERY_CHANGED.equals(a) && i.getIntExtra("plugged", 0) == 0) {
        int pct = i.getIntExtra("level", 0) * 100 / i.getIntExtra("scale", 100);
        if (pct > 20) lowDone = false;
        else if (!lowDone) { lowDone = true; show("low"); }
      }
      else if (Intent.ACTION_POWER_DISCONNECTED.equals(a)) {
        h.removeCallbacks(full); fullDone = false; show("unplug");
      } else if (!fullDone && i.getIntExtra("plugged", 0) != 0
          && i.getIntExtra("level", 0) >= i.getIntExtra("scale", 100)) {
        fullDone = true; h.postDelayed(full, 9000); // lets the plug voice finish
      }
    }
  };
  void show(String mode) {
    startActivity(new Intent(this, Show.class).putExtra("mode", mode).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  }
  @Override public void onCreate() {
    NotificationManager n = getSystemService(NotificationManager.class);
    n.createNotificationChannel(new NotificationChannel("c", "Charge watch", NotificationManager.IMPORTANCE_LOW));
    startForeground(1, new Notification.Builder(this, "c").setContentTitle("Roohu Charge is ready")
      .setSmallIcon(android.R.drawable.ic_lock_idle_charging).build());
    IntentFilter f = new IntentFilter(Intent.ACTION_POWER_CONNECTED);
    f.addAction(Intent.ACTION_POWER_DISCONNECTED);
    f.addAction(Intent.ACTION_BATTERY_CHANGED);
    registerReceiver(r, f);
  }
  @Override public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }
  @Override public void onDestroy() { h.removeCallbacks(full); unregisterReceiver(r); }
  @Override public IBinder onBind(Intent i) { return null; }
}

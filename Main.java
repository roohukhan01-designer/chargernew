package com.roohu.charge;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
public class Main extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(1); l.setGravity(Gravity.CENTER); l.setPadding(60,60,60,60);
    button(l, "1. Allow display over other apps", () ->
      startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
    button(l, "2. Start", () -> {
      startForegroundService(new Intent(this, Watch.class));
      Toast.makeText(this, "Ready. Now plug in your charger.", 1).show();
    });
    for (String[] x : new String[][]{{"Test plugged", "plug"}, {"Test unplugged", "unplug"}, {"Test 100%", "full"}, {"Test low battery", "low"}})
      button(l, x[0], () -> startActivity(new Intent(this, Show.class).putExtra("mode", x[1]).putExtra("test", true)));
    TextView t = new TextView(this);
    t.setText("Made by Roohu\nroohukhan01@gmail.com"); t.setGravity(Gravity.CENTER); t.setPadding(0,60,0,0);
    l.addView(t); setContentView(l);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
  }
  void button(LinearLayout l, String s, Runnable r) {
    Button x = new Button(this); x.setText(s); x.setOnClickListener(v -> r.run()); l.addView(x);
  }
}

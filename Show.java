package com.roohu.charge;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.view.View;
import java.util.Locale;
public class Show extends Activity {
  String mode;
  MediaPlayer mp;
  AudioTrack track;
  final Handler h = new Handler(Looper.getMainLooper());
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(128 | 524288 | 2097152);
    getWindow().getDecorView().setSystemUiVisibility(5894);
    Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    int pct = i == null ? 0 : i.getIntExtra("level", 0) * 100 / i.getIntExtra("scale", 100);
    mode = getIntent().getStringExtra("mode");
    String label = "unplug".equals(mode) ? "Charger removed" : "full".equals(mode) ? "Fully charged" : "low".equals(mode) ? "Low battery" : "⚡ Charging is on";
    View v = new Art(this, pct, label);
    v.setOnClickListener(x -> finish());
    setContentView(v);
    int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
    boolean night = (hour >= 23 || hour < 7) && !getIntent().getBooleanExtra("test", false);
    if (night) h.postDelayed(this::finish, 6000);
    else { chime(); h.postDelayed(this::voice, 1400); }
  }
  void voice() {
    int id = "unplug".equals(mode) ? R.raw.unplug : "full".equals(mode) ? R.raw.full : "low".equals(mode) ? R.raw.low : R.raw.plug;
    mp = MediaPlayer.create(this, id);
    if (mp == null) { finish(); return; }
    mp.start();
    h.postDelayed(this::finish, Math.max(6000, mp.getDuration() + 1000));
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); recreate(); }
  // soft bell tune: notes ring over each other
  void chime() {
    int rate = 44100;
    double[] notes = {523.25, 659.25, 783.99, 987.77, 1174.66};
    short[] d = new short[rate * 2];
    for (int k = 0; k < d.length; k++) {
      double t = (double) k / rate, sum = 0;
      for (int n = 0; n < notes.length; n++) {
        double a = t - n * 0.13;
        if (a < 0) continue;
        double w = 2 * Math.PI * notes[n] * a;
        sum += (Math.sin(w) + 0.25 * Math.sin(2 * w) * Math.exp(-4 * a)) * Math.min(1, a * 60) * Math.exp(-3 * a);
      }
      d[k] = (short) (sum * 4500 * Math.min(1, (2 - t) * 5));
    }
    track = new AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT, d.length * 2, AudioTrack.MODE_STATIC);
    track.write(d, 0, d.length); track.play();
  }
  @Override protected void onDestroy() {
    h.removeCallbacksAndMessages(null);
    if (mp != null) mp.release();
    if (track != null) track.release();
    super.onDestroy();
  }
  static class Art extends View {
    final Paint p = new Paint(3);
    final Path path = new Path();
    final Matrix m = new Matrix();
    final Bitmap bg;
    final Typeface neon, thin, plain;
    final int pct;
    final String label;
    final long start = SystemClock.uptimeMillis();
    Art(Context c, int pct, String label) {
      super(c); this.pct = pct; this.label = label.replace("\u26a1 ", "");
      bg = BitmapFactory.decodeResource(getResources(), R.drawable.scene);
      neon = Typeface.createFromAsset(c.getAssets(), "neon.ttf");
      thin = Typeface.createFromAsset(c.getAssets(), "thin.ttf");
      plain = Typeface.createFromAsset(c.getAssets(), "label.ttf");
    }
    void glow(Canvas c, float x, float y, float r, int color) {
      p.setColor(-1);
      p.setShader(new RadialGradient(x, y, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
      c.drawCircle(x, y, r, p); p.setShader(null);
    }
    // neon writing: coloured halo, then a bright centre
    void write(Canvas c, String s, float x, float y, float size, Typeface f, int color, float a) {
      p.setTypeface(f); p.setTextSize(size); p.setTextAlign(Paint.Align.CENTER);
      p.setColor(color); p.setAlpha((int) (255 * a));
      p.setShadowLayer(size * .35f, 0, 0, color);
      c.drawText(s, x, y, p); c.drawText(s, x, y, p);
      p.setShadowLayer(size * .08f, 0, 0, color);
      p.setColor(-1); p.setAlpha((int) (255 * a));
      c.drawText(s, x, y, p); p.clearShadowLayer(); p.setAlpha(255);
    }
    @Override protected void onDraw(Canvas c) {
      float t = (SystemClock.uptimeMillis() - start) / 1000f;
      float w = getWidth(), ht = getHeight();
      float in = Math.min(1, t / 1.5f);
      // picture fills the screen, camera walks in and looks around
      float scale = Math.max(w / bg.getWidth(), ht / bg.getHeight()) * (1 + .012f * t);
      float bw = bg.getWidth() * scale, bh = bg.getHeight() * scale;
      float left = (w - bw) / 2 + (float) Math.sin(t * .45) * (bw - w) * .4f, top = (ht - bh) / 2;
      m.setScale(scale, scale); m.postTranslate(left, top);
      c.drawColor(0xFF000000);
      p.setStyle(Paint.Style.FILL); p.setColor(-1); p.setAlpha((int) (255 * in));
      c.drawBitmap(bg, m, p);
      // lanterns breathing
      int[][] lamps = {{132,183}, {33,255}, {178,394}, {150,367}, {587,317}, {558,478}, {495,426}};
      for (int i = 0; i < lamps.length; i++)
        glow(c, left + lamps[i][0] * scale, top + lamps[i][1] * scale, 60 * scale,
          Color.argb((int) (80 + 55 * Math.sin(t * 2.5 + i)), 255, 90, 70));
      // light running on the wet road
      for (int i = 0; i < 14; i++) {
        float f = (t * .25f + i * .071f) % 1;
        float y = top + (660 + f * 340) * scale, x = left + (360 + (i * 67 % 200 - 100) * (.2f + f)) * scale;
        p.setColor(i % 2 == 0 ? 0xFF4FE3FF : 0xFFFF7A9C); p.setAlpha((int) (120 * Math.sin(f * 3.14)));
        c.drawRoundRect(x - 30 * f * scale, y, x + 30 * f * scale, y + 3 * scale, 9, 9, p);
      }
      // falling sakura petals, near ones are bigger and faster
      for (int i = 0; i < 70; i++) {
        float d = .4f + (i % 7) / 7f, s = w * .014f * d;
        float y = (t * ht * .09f * d + i * 211) % (ht + 60) - 30;
        float x = (i * 131 % 1000) / 1000f * w + (float) Math.sin(t * 1.3 + i) * w * .05f;
        c.save(); c.translate(x, y); c.rotate(t * 80 * (i % 2 == 0 ? 1 : -1) + i * 37);
        p.setColor(i % 3 == 0 ? 0xFFFFC1DC : 0xFFFF6FA8); p.setAlpha((int) (230 * in));
        path.reset(); path.moveTo(-s, 0); path.quadTo(0, -s, s, 0); path.quadTo(0, s * .7f, -s, 0);
        c.drawPath(path, p); c.restore();
      }
      // dark shade so the words are easy to read
      p.setColor(-1);
      p.setShader(new LinearGradient(0, 0, 0, ht * .34f, 0xDD05061A, 0x0005061A, Shader.TileMode.CLAMP));
      c.drawRect(0, 0, w, ht * .34f, p);
      p.setShader(new LinearGradient(0, ht * .68f, 0, ht, 0x0005061A, 0xEE05061A, Shader.TileMode.CLAMP));
      c.drawRect(0, ht * .68f, w, ht, p); p.setShader(null);
      // name sign switches on with a neon flicker
      float on = t < .6f ? 0 : t < 1.8f ? ((int) (t * 14) % 3 == 0 ? .2f : 1) : .93f + .07f * (float) Math.sin(t * 9);
      write(c, "Roohu", w / 2, ht * .17f, w * .27f, neon, 0xFFFF2E93, on);
      // same name shining in the rain water
      c.save(); c.scale(1, -.55f, 0, ht * .93f);
      write(c, "Roohu", w / 2 + (float) Math.sin(t * 3) * 6, ht * .93f, w * .22f, neon, 0xFF00D9FF, on * .22f);
      c.restore();
      float a = Math.max(0, Math.min(1, t - .5f));
      write(c, Math.round(pct * Math.min(1, t / 1.8f)) + "%", w / 2, ht * .82f, w * .24f, thin, 0xFF00D9FF, a);
      p.setLetterSpacing(.3f);
      write(c, label.toUpperCase(Locale.US), w / 2, ht * .865f, w * .042f, plain, 0xFF7C4DFF, a);
      p.setLetterSpacing(0);
      p.setColor(0x44FFFFFF); c.drawRoundRect(w * .2f, ht * .89f, w * .8f, ht * .89f + 10, 5, 5, p);
      p.setColor(0xFFFF5FA8);
      c.drawRoundRect(w * .2f, ht * .89f, w * (.2f + .6f * pct / 100f * Math.min(1, t / 1.8f)), ht * .89f + 10, 5, 5, p);
      postInvalidateOnAnimation();
    }
  }
}

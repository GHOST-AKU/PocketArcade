package com.ghostaku.arcade;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import java.util.Random;

/** Short-lived overlays in the arcade's 400 x 800 coordinate system. UI thread only. */
final class ArcadeEffects {
  private enum Kind { PIXEL, RING, LABEL, SWEEP, PRESS }

  private static final class Effect {
    Kind kind;
    long start;
    int duration, color;
    float x, y, w, h;
    String label;
  }

  private final Effect[] pool = new Effect[96];
  private final Paint paint = new Paint();
  private final Random random = new Random();
  private int count;
  private boolean enabled;

  ArcadeEffects() {
    for (int i = 0; i < pool.length; i++) pool[i] = new Effect();
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setTypeface(Typeface.DEFAULT_BOLD);
    paint.setTextSize(16);
    paint.setStrokeWidth(2);
  }

  void setEnabled(boolean requested) {
    enabled = requested && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    if (!enabled) clear();
  }

  boolean enabled() { return enabled; }

  void clear() {
    count = 0;
  }

  private void add(Kind kind, float x, float y, float w, float h, int color,
      int duration, int delay, String label) {
    if (!enabled || count == pool.length) return;
    Effect e = pool[count++];
    e.kind = kind;
    e.start = SystemClock.uptimeMillis() + delay;
    e.duration = duration;
    e.x = x;
    e.y = y;
    e.w = w;
    e.h = h;
    e.color = color;
    e.label = label;
  }

  void press(float x, float y, float w, float h, int color) {
    add(Kind.PRESS, x, y, w, h, color, 155, 0, null);
  }

  void ring(float x, float y, float radius, int color) {
    add(Kind.RING, x, y, radius, 0, color, 245, 0, null);
  }

  void sweep(float x, float y, float width, float height, int color) {
    add(Kind.SWEEP, x, y, width, height, color, 260, 0, null);
  }

  void label(float x, float y, String text, int color) {
    add(Kind.LABEL, Math.max(53, Math.min(347, x)), Math.max(215, y), 0, 0,
        color, 560, 0, text);
  }

  void burst(float x, float y, int color, int particles) {
    if (!enabled) return;
    // Reserve space for score labels and controls during long chains.
    for (int i = 0; i < particles && count < pool.length - 10; i++) {
      double angle = (i + random.nextFloat()) * 2 * Math.PI / particles;
      float distance = 14 + random.nextFloat() * 22;
      add(Kind.PIXEL, x, y, (float) Math.cos(angle) * distance,
          (float) Math.sin(angle) * distance - 20, color, 310 + random.nextInt(130), 0, null);
    }
  }

  void celebrate(int primary, int accent) {
    if (!enabled) return;
    for (int i = 0; i < 40; i++) {
      float side = (i & 1) == 0 ? 1 : -1;
      add(Kind.PIXEL, 200 - side * 155, 270, side * (random.nextFloat() * 160 - 20),
          -100 - random.nextFloat() * 100, i % 3 == 0 ? primary : accent,
          780, random.nextInt(190), null);
    }
  }

  /** Returns true only while another frame is needed. No timers or view references. */
  boolean draw(Canvas canvas) {
    if (count == 0) return false;
    long now = SystemClock.uptimeMillis();
    canvas.save();
    canvas.clipRect(0, 0, 400, 800);
    for (int i = 0; i < count; ) {
      Effect e = pool[i];
      float t = (now - e.start) / (float) e.duration;
      if (t >= 1) {
        pool[i] = pool[--count];
        pool[count] = e;
        continue;
      }
      i++;
      if (t < 0) continue;
      float fade = 1 - t, out = 1 - fade * fade;
      paint.setAntiAlias(e.kind == Kind.LABEL);
      paint.setStyle(e.kind == Kind.RING || e.kind == Kind.PRESS
          ? Paint.Style.STROKE : Paint.Style.FILL);
      paint.setColor(e.color);
      paint.setAlpha((int) (fade * 240));
      switch (e.kind) {
        case PIXEL:
          float x = Math.round(e.x + e.w * t);
          float y = Math.round(e.y + e.h * t + 0.00021f * e.duration * e.duration * t * t);
          int size = 2 + (int) (3 * fade);
          canvas.drawRect(x, y, x + size, y + size, paint);
          break;
        case RING:
          float r = 3 + out * e.w;
          canvas.drawRect(e.x - r, e.y - r, e.x + r, e.y + r, paint);
          break;
        case LABEL:
          float baseline = e.y - 30 * out;
          paint.setColor(0xff101425);
          paint.setAlpha((int) (fade * 255));
          canvas.drawText(e.label, e.x + 1, baseline + 2, paint);
          paint.setColor(e.color);
          paint.setAlpha((int) (255 * (1 - t * t)));
          canvas.drawText(e.label, e.x, baseline, paint);
          break;
        case SWEEP:
          float half = e.w * out / 2;
          float mid = e.x + e.w / 2;
          canvas.drawRect(mid - half, e.y - e.h * fade / 2,
              mid + half, e.y + e.h * fade / 2, paint);
          break;
        case PRESS:
          float inset = 4 * fade + 1;
          canvas.drawRect(e.x + inset, e.y + inset, e.x + e.w - inset, e.y + e.h - inset, paint);
          break;
      }
    }
    canvas.restore();
    return count > 0;
  }
}

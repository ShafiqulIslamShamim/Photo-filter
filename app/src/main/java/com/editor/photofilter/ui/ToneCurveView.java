package com.editor.photofilter.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

public class ToneCurveView extends View {

  public enum Channel {
    RGB,
    RED,
    GREEN,
    BLUE
  }

  private Channel activeChannel = Channel.RGB;

  private Paint gridPaint, linePaint, pointPaint;
  private List<PointF> rgbPoints = new ArrayList<>();
  private List<PointF> redPoints = new ArrayList<>();
  private List<PointF> greenPoints = new ArrayList<>();
  private List<PointF> bluePoints = new ArrayList<>();

  private int selectedPointIndex = -1;
  private static final float TOUCH_RADIUS = 50f;

  // Listener
  public interface ToneCurveChangeListener {
    void onCurveChanged(List<PointF> rgb, List<PointF> red, List<PointF> green, List<PointF> blue);
  }

  private ToneCurveChangeListener changeListener;

  public ToneCurveView(Context context, AttributeSet attrs) {
    super(context, attrs);
    init();
  }

  private void init() {
    gridPaint = new Paint();
    gridPaint.setColor(Color.GRAY);
    gridPaint.setStrokeWidth(1f);
    gridPaint.setStyle(Paint.Style.STROKE);

    linePaint = new Paint();
    linePaint.setStrokeWidth(3f);
    linePaint.setStyle(Paint.Style.STROKE);
    linePaint.setAntiAlias(true);

    pointPaint = new Paint();
    pointPaint.setStyle(Paint.Style.FILL);

    // Default curves (linear)
    rgbPoints.add(new PointF(0f, 0f));
    rgbPoints.add(new PointF(1f, 1f));

    redPoints.add(new PointF(0f, 0f));
    redPoints.add(new PointF(1f, 1f));

    greenPoints.add(new PointF(0f, 0f));
    greenPoints.add(new PointF(1f, 1f));

    bluePoints.add(new PointF(0f, 0f));
    bluePoints.add(new PointF(1f, 1f));
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);

    int w = getWidth();
    int h = getHeight();

    // Draw grid
    for (int i = 1; i < 4; i++) {
      float x = i * w / 4f;
      float y = i * h / 4f;
      canvas.drawLine(x, 0, x, h, gridPaint);
      canvas.drawLine(0, y, w, y, gridPaint);
    }
    canvas.drawRect(0, 0, w, h, gridPaint);

    // Pick active curve
    List<PointF> points = getActivePoints();

    // Set channel color
    switch (activeChannel) {
      case RGB:
        linePaint.setColor(Color.WHITE);
        pointPaint.setColor(Color.WHITE);
        break;
      case RED:
        linePaint.setColor(Color.RED);
        pointPaint.setColor(Color.RED);
        break;
      case GREEN:
        linePaint.setColor(Color.GREEN);
        pointPaint.setColor(Color.GREEN);
        break;
      case BLUE:
        linePaint.setColor(Color.BLUE);
        pointPaint.setColor(Color.BLUE);
        break;
    }

    // Draw curve
    Path path = new Path();
    for (int i = 0; i < points.size(); i++) {
      PointF p = points.get(i);
      float px = p.x * w;
      float py = (1 - p.y) * h;
      if (i == 0) path.moveTo(px, py);
      else path.lineTo(px, py);
    }
    canvas.drawPath(path, linePaint);

    // Draw points
    for (PointF p : points) {
      float px = p.x * w;
      float py = (1 - p.y) * h;
      canvas.drawCircle(px, py, 14f, pointPaint);
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    List<PointF> points = getActivePoints();
    int w = getWidth();
    int h = getHeight();

    float x = event.getX();
    float y = event.getY();

    switch (event.getAction()) {
      case MotionEvent.ACTION_DOWN:
        selectedPointIndex = findTouchedPoint(points, x, y, w, h);
        if (selectedPointIndex == -1) {
          // Add new point
          points.add(new PointF(clamp(x / w, 0f, 1f), clamp(1 - (y / h), 0f, 1f)));
          sortPoints(points);
          selectedPointIndex = findTouchedPoint(points, x, y, w, h);
        }
        notifyCurveChanged();
        invalidate();
        return true;

      case MotionEvent.ACTION_MOVE:
        if (selectedPointIndex != -1) {
          PointF p = points.get(selectedPointIndex);
          p.x = clamp(x / w, 0f, 1f);
          p.y = clamp(1 - (y / h), 0f, 1f);
          sortPoints(points);
          notifyCurveChanged();
          invalidate();
        }
        return true;

      case MotionEvent.ACTION_UP:
        selectedPointIndex = -1;
        notifyCurveChanged();
        invalidate();
        return true;
    }
    return super.onTouchEvent(event);
  }

  private void notifyCurveChanged() {
    if (changeListener != null) {
      changeListener.onCurveChanged(
          new ArrayList<>(rgbPoints),
          new ArrayList<>(redPoints),
          new ArrayList<>(greenPoints),
          new ArrayList<>(bluePoints));
    }
  }

  private int findTouchedPoint(List<PointF> points, float x, float y, int w, int h) {
    for (int i = 0; i < points.size(); i++) {
      PointF p = points.get(i);
      float px = p.x * w;
      float py = (1 - p.y) * h;
      if (distance(x, y, px, py) < TOUCH_RADIUS) return i;
    }
    return -1;
  }

  private void sortPoints(List<PointF> points) {
    points.sort((p1, p2) -> Float.compare(p1.x, p2.x));
  }

  private float clamp(float v, float min, float max) {
    return Math.max(min, Math.min(max, v));
  }

  private float distance(float x1, float y1, float x2, float y2) {
    return (float) Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2));
  }

  private List<PointF> getActivePoints() {
    switch (activeChannel) {
      case RED:
        return redPoints;
      case GREEN:
        return greenPoints;
      case BLUE:
        return bluePoints;
      case RGB:
      default:
        return rgbPoints;
    }
  }

  public void setActiveChannel(Channel channel) {
    this.activeChannel = channel;
    invalidate();
  }

  public Channel getActiveChannel() {
    return activeChannel;
  }

  public void setControlPoints(Channel channel, List<PointF> points) {
    List<PointF> targetPoints;
    switch (channel) {
      case RGB:
        targetPoints = rgbPoints;
        break;
      case RED:
        targetPoints = redPoints;
        break;
      case GREEN:
        targetPoints = greenPoints;
        break;
      case BLUE:
        targetPoints = bluePoints;
        break;
      default:
        return;
    }
    targetPoints.clear();
    if (points != null && !points.isEmpty()) {
      targetPoints.addAll(points);
      sortPoints(targetPoints);
    } else {
      // Set default linear curve if points are empty or null
      targetPoints.add(new PointF(0f, 0f));
      targetPoints.add(new PointF(1f, 1f));
    }
    notifyCurveChanged();
    invalidate();
  }

  public void resetActiveChannel() {
    List<PointF> points = getActivePoints();
    points.clear();
    points.add(new PointF(0f, 0f));
    points.add(new PointF(1f, 1f));
    notifyCurveChanged();
    invalidate();
  }

  public List<PointF> getRgbPoints() {
    return new ArrayList<>(rgbPoints);
  }

  public List<PointF> getRedPoints() {
    return new ArrayList<>(redPoints);
  }

  public List<PointF> getGreenPoints() {
    return new ArrayList<>(greenPoints);
  }

  public List<PointF> getBluePoints() {
    return new ArrayList<>(bluePoints);
  }

  public void setToneCurveChangeListener(ToneCurveChangeListener listener) {
    this.changeListener = listener;
  }
}

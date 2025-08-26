package com.editor.photofilter.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PointF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.editor.photofilter.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EditBottomSheet extends BottomSheetDialogFragment {

  public interface EditListener {
    void onExposureChanged(float value);

    void onBrightnessChanged(float value);

    void onContrastChanged(float value);

    void onShadowChanged(float value);

    void onHighlightsChanged(float value);

    void onTemperatureChanged(float value);

    void onTintChanged(float value);

    void onSaturationChanged(float value);

    void onVibranceChanged(float value);

    void onSharpenChanged(float value);

    void onVignetteChanged(float value);

    void onGammaChanged(float value);

    void onPixelationChanged(float value);

    void onKuwaharaChanged(float value);

    void onEmbossChanged(float value);

    void onCrosshatchChanged(float value);

    void onThresholdChanged(float value);

    void onSwirlChanged(float value);

    void onSketchChanged(float value);

    void onColorToneChanged(int color, float intensity);

    void onToneCurveChanged(
        List<PointF> rgb, List<PointF> red, List<PointF> green, List<PointF> blue);
  }

  // ---------- Range & Neutral configuration ----------
  private static class RangeSpec {
    final float min, max, neutral;
    final int seekMax;
    final boolean integer;

    RangeSpec(float min, float max, float neutral) {
      this(min, max, neutral, 1000, false);
    }

    RangeSpec(float min, float max, float neutral, int seekMax, boolean integer) {
      this.min = min;
      this.max = max;
      this.neutral = neutral;
      this.seekMax = seekMax;
      this.integer = integer;
    }
  }

  private static final String[] KEYS_IN_ORDER =
      new String[] {
        "Exposure",
        "Brightness",
        "Contrast",
        "Shadow",
        "Highlights",
        "Temperature",
        "Tint",
        "Saturation",
        "Vibrance",
        "Sharpen",
        "Vignette",
        "Gamma",
        "Pixelation",
        "Kuwahara",
        "Emboss",
        "Crosshatch",
        "Threshold",
        "Swirl",
        "Sketch"
      };

  private static final Map<String, RangeSpec> RANGES = new LinkedHashMap<>();

  static {
    // Light
    RANGES.put("Exposure", new RangeSpec(-10f, 10f, 0f));
    RANGES.put("Brightness", new RangeSpec(-1f, 1f, 0f));
    RANGES.put("Contrast", new RangeSpec(0f, 4f, 1f));
    RANGES.put("Shadow", new RangeSpec(0f, 1f, 0f));
    RANGES.put("Highlights", new RangeSpec(0f, 1f, 1f));

    // Color
    RANGES.put("Temperature", new RangeSpec(4000f, 7000f, 5000f, 3000, true));
    RANGES.put("Tint", new RangeSpec(-200f, 200f, 0f));
    RANGES.put("Saturation", new RangeSpec(0f, 2f, 1f));
    RANGES.put("Vibrance", new RangeSpec(-1.2f, 1.2f, 0f));

    // Effects
    RANGES.put("Sharpen", new RangeSpec(-4f, 4f, 0f));
    RANGES.put("Vignette", new RangeSpec(0f, 1f, 1f));
    RANGES.put("Gamma", new RangeSpec(0f, 3f, 1f));
    RANGES.put("Pixelation", new RangeSpec(1f, 100f, 1f, 990, true));
    RANGES.put("Kuwahara", new RangeSpec(1f, 8f, 1f, 7, true));
    RANGES.put("Emboss", new RangeSpec(0f, 4f, 0f));
    RANGES.put("Crosshatch", new RangeSpec(0f, 0.06f, 0f, 600, false));
    RANGES.put("Threshold", new RangeSpec(0f, 1f, 0f));
    RANGES.put("Swirl", new RangeSpec(-2f, 2f, 0f));

    RANGES.put("Sketch", new RangeSpec(0f, 1f, 0f, 1, true));
  }

  private static final String PREFS_NAME = "edits";

  private final EditListener listener;
  private View allControls;
  private TextView topTitle;
  private View bottomSheetContainer;
  private Drawable originalBgDrawable;

  public EditBottomSheet(EditListener listener) {
    this.listener = listener;
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.bottomsheet_edit, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    allControls = view.findViewById(R.id.allControls);
    topTitle = view.findViewById(R.id.topTitle);

    view.post(
        () -> {
          if (getDialog() != null) {
            bottomSheetContainer =
                getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheetContainer != null)
              originalBgDrawable = bottomSheetContainer.getBackground();
          }
        });

    setupControls(allControls);
    setupColorToneSection(view);
    setupToneCurveSection(view);
  }

  private void setupControls(View root) {
    SharedPreferences prefs =
        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

    for (String key : KEYS_IN_ORDER) {
      int layoutId =
          getResources().getIdentifier("layout" + key, "id", requireContext().getPackageName());
      View layout = root.findViewById(layoutId);
      if (layout == null) continue;

      RangeSpec spec = RANGES.get(key);
      if (spec == null) continue;

      if (key.equals("Sketch")) {
        TextView label = layout.findViewById(R.id.txtSwitchLabel);
        Switch switchOption = layout.findViewById(R.id.switchOption);
        TextView valueTxt = layout.findViewById(R.id.txtSwitchValue);
        Button resetSwitchBtn = layout.findViewById(R.id.btnSwitchReset);
        View switchLayoutRoot = layout.findViewById(R.id.switchLayoutRoot);

        label.setText(key);

        boolean isOn = prefs.getFloat(key, spec.neutral) > 0f;
        switchOption.setChecked(isOn);
        valueTxt.setText(isOn ? "1.00" : "0.00");

        switchOption.setOnCheckedChangeListener(
            (btn, checked) -> {
              float val = checked ? 1f : 0f;
              prefs.edit().putFloat(key, val).apply();
              valueTxt.setText(checked ? "1.00" : "0.00");
              callListener(key, val);
            });

        resetSwitchBtn.setOnClickListener(
            v -> {
              switchOption.setChecked(spec.neutral > 0f);
              float val = switchOption.isChecked() ? 1f : 0f;
              prefs.edit().putFloat(key, val).apply();
              valueTxt.setText(val == 1f ? "1.00" : "0.00");
              callListener(key, val);
            });

        View.OnTouchListener touchEffect =
            (v, event) -> {
              switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                  showOnly(layout);
                  setBottomSheetTransparent(true);
                  break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                  showAll();
                  setBottomSheetTransparent(false);
                  break;
              }
              return false;
            };

        if (switchLayoutRoot != null) switchLayoutRoot.setOnTouchListener(touchEffect);
        switchOption.setOnTouchListener(touchEffect);

        continue;
      }

      TextView label = layout.findViewById(R.id.txtLabel);
      SeekBar seekBar = layout.findViewById(R.id.seekBar);
      TextView valueTxt = layout.findViewById(R.id.txtValue);
      Button resetBtn = layout.findViewById(R.id.btnReset);

      label.setText(key);
      seekBar.setMax(spec.seekMax);

      float saved = prefs.getFloat(key, spec.neutral);
      int progress = valueToProgress(saved, spec);
      seekBar.setProgress(progress);
      valueTxt.setText(formatValue(saved, spec));

      seekBar.setOnSeekBarChangeListener(
          new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
              float v = progressToValue(p, spec);
              if (spec.integer) v = Math.round(v);
              valueTxt.setText(formatValue(v, spec));
              prefs.edit().putFloat(key, v).apply();
              callListener(key, v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
              showOnly(layout);
              setBottomSheetTransparent(true);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
              showAll();
              setBottomSheetTransparent(false);
            }
          });

      resetBtn.setOnClickListener(
          v -> {
            seekBar.setProgress(valueToProgress(spec.neutral, spec));
          });
    }
  }

  private String pointFListToString(List<PointF> points) {
    if (points == null || points.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    for (PointF point : points) {
      sb.append(point.x).append(",").append(point.y).append(";");
    }
    return sb.toString();
  }

  private List<PointF> stringToPointFList(String data) {
    List<PointF> points = new ArrayList<>();
    if (data == null || data.isEmpty()) return points;
    String[] pointStrings = data.split(";");
    for (String pointStr : pointStrings) {
      String[] coords = pointStr.split(",");
      if (coords.length == 2) {
        try {
          float x = Float.parseFloat(coords[0]);
          float y = Float.parseFloat(coords[1]);
          points.add(new PointF(x, y));
        } catch (NumberFormatException e) {
          e.printStackTrace();
        }
      }
    }
    return points;
  }

  private void setupToneCurveSection(View root) {
    SharedPreferences prefs =
        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

    ToneCurveView toneCurveView = root.findViewById(R.id.toneCurveView);
    ImageView toneRgb = root.findViewById(R.id.ToneRgb);
    ImageView toneRed = root.findViewById(R.id.ToneRed);
    ImageView toneGreen = root.findViewById(R.id.ToneGreen);
    ImageView toneBlue = root.findViewById(R.id.ToneBlue);
    Button resetButton = root.findViewById(R.id.toneCurveReset);

    ImageView[] buttons = {toneRgb, toneRed, toneGreen, toneBlue};

    // Load saved tone curve points from SharedPreferences
    List<PointF> rgbPoints = stringToPointFList(prefs.getString("ToneCurveRGB", ""));
    List<PointF> redPoints = stringToPointFList(prefs.getString("ToneCurveRed", ""));
    List<PointF> greenPoints = stringToPointFList(prefs.getString("ToneCurveGreen", ""));
    List<PointF> bluePoints = stringToPointFList(prefs.getString("ToneCurveBlue", ""));

    // Initialize ToneCurveView with saved points
    toneCurveView.setControlPoints(ToneCurveView.Channel.RGB, rgbPoints);
    toneCurveView.setControlPoints(ToneCurveView.Channel.RED, redPoints);
    toneCurveView.setControlPoints(ToneCurveView.Channel.GREEN, greenPoints);
    toneCurveView.setControlPoints(ToneCurveView.Channel.BLUE, bluePoints);

    // Default channel: RGB
    highlightSelectedToneChannel(buttons, 0);
    toneCurveView.setActiveChannel(ToneCurveView.Channel.RGB);

    toneRgb.setOnClickListener(
        v -> {
          toneCurveView.setActiveChannel(ToneCurveView.Channel.RGB);
          highlightSelectedToneChannel(buttons, 0);
        });
    toneRed.setOnClickListener(
        v -> {
          toneCurveView.setActiveChannel(ToneCurveView.Channel.RED);
          highlightSelectedToneChannel(buttons, 1);
        });
    toneGreen.setOnClickListener(
        v -> {
          toneCurveView.setActiveChannel(ToneCurveView.Channel.GREEN);
          highlightSelectedToneChannel(buttons, 2);
        });
    toneBlue.setOnClickListener(
        v -> {
          toneCurveView.setActiveChannel(ToneCurveView.Channel.BLUE);
          highlightSelectedToneChannel(buttons, 3);
        });

    // Live update
    toneCurveView.setToneCurveChangeListener(
        (rgb, red, green, blue) -> {
          if (listener != null) {
            listener.onToneCurveChanged(rgb, red, green, blue);
            // Save to SharedPreferences
            prefs
                .edit()
                .putString("ToneCurveRGB", pointFListToString(rgb))
                .putString("ToneCurveRed", pointFListToString(red))
                .putString("ToneCurveGreen", pointFListToString(green))
                .putString("ToneCurveBlue", pointFListToString(blue))
                .apply();
          }
        });

    // Reset button
    resetButton.setOnClickListener(
        v -> {
          toneCurveView.resetActiveChannel();
          // Clear all tone curve points for the active channel in SharedPreferences
          ToneCurveView.Channel activeChannel = toneCurveView.getActiveChannel();
          String key;
          switch (activeChannel) {
            case RGB:
              key = "ToneCurveRGB";
              break;
            case RED:
              key = "ToneCurveRed";
              break;
            case GREEN:
              key = "ToneCurveGreen";
              break;
            case BLUE:
              key = "ToneCurveBlue";
              break;
            default:
              return;
          }
          prefs.edit().putString(key, "").apply();
          // Notify listener with updated points
          if (listener != null) {
            listener.onToneCurveChanged(
                activeChannel == ToneCurveView.Channel.RGB ? new ArrayList<>() : rgbPoints,
                activeChannel == ToneCurveView.Channel.RED ? new ArrayList<>() : redPoints,
                activeChannel == ToneCurveView.Channel.GREEN ? new ArrayList<>() : greenPoints,
                activeChannel == ToneCurveView.Channel.BLUE ? new ArrayList<>() : bluePoints);
          }
        });
  }

  private void setupColorToneSection(View root) {
    SharedPreferences prefs =
        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

    View colorToneLayout = root.findViewById(R.id.layoutColorTone);
    SeekBar seekColorTone = colorToneLayout.findViewById(R.id.seekColorTone);
    TextView colorToneTxtValue = colorToneLayout.findViewById(R.id.ColorToneTxtValue);
    Button btnColorToneReset = colorToneLayout.findViewById(R.id.btnColorToneReset);

    ImageView[] colorButtons = {
      colorToneLayout.findViewById(R.id.colorRed),
      colorToneLayout.findViewById(R.id.colorOrange),
      colorToneLayout.findViewById(R.id.colorYellow),
      colorToneLayout.findViewById(R.id.colorGreen),
      colorToneLayout.findViewById(R.id.colorBlue),
      colorToneLayout.findViewById(R.id.colorPurple)
    };

    int[] colorValues = {
      Color.RED,
      Color.rgb(255, 165, 0),
      Color.YELLOW,
      Color.GREEN,
      Color.BLUE,
      Color.rgb(128, 0, 128)
    };

    // Load saved color and intensity from SharedPreferences
    final int[] selectedColor = {
      prefs.getInt("ColorToneColor", colorValues[0])
    }; // Default to first color (Red)
    float savedIntensity = prefs.getFloat("ColorTone", 0f);

    // Initialize UI with saved values
    int selectedIndex = 0;
    for (int i = 0; i < colorValues.length; i++) {
      if (colorValues[i] == selectedColor[0]) {
        selectedIndex = i;
        break;
      }
    }
    highlightSelectedColor(colorButtons, selectedIndex);
    seekColorTone.setMax(100);
    seekColorTone.setProgress((int) (savedIntensity * 100));
    colorToneTxtValue.setText(String.format("%.2f", savedIntensity));

    // Set up color button listeners
    for (int i = 0; i < colorButtons.length; i++) {
      int index = i;
      colorButtons[i].setOnClickListener(
          v -> {
            selectedColor[0] = colorValues[index];
            highlightSelectedColor(colorButtons, index);
            prefs.edit().putInt("ColorToneColor", selectedColor[0]).apply(); // Save selected color
            float intensity = seekColorTone.getProgress() / 100f;
            if (listener != null) listener.onColorToneChanged(selectedColor[0], intensity);
          });
    }

    // Set up SeekBar listener
    seekColorTone.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          @Override
          public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            float intensity = progress / 100f;
            colorToneTxtValue.setText(String.format("%.2f", intensity));
            prefs.edit().putFloat("ColorTone", intensity).apply(); // Save intensity
            if (listener != null) listener.onColorToneChanged(selectedColor[0], intensity);
          }

          @Override
          public void onStartTrackingTouch(SeekBar seekBar) {
            showOnly(colorToneLayout);
            setBottomSheetTransparent(true);
          }

          @Override
          public void onStopTrackingTouch(SeekBar seekBar) {
            showAll();
            setBottomSheetTransparent(false);
          }
        });

    // Set up reset button listener
    btnColorToneReset.setOnClickListener(
        v -> {
          seekColorTone.setProgress(0);
          colorToneTxtValue.setText("0.00");
          prefs.edit().putFloat("ColorTone", 0f).apply(); // Save reset intensity
          if (listener != null) listener.onColorToneChanged(selectedColor[0], 0f);
        });
  }

  private void highlightSelectedColor(ImageView[] buttons, int selectedIndex) {
    for (int i = 0; i < buttons.length; i++) {
      buttons[i].setAlpha(i == selectedIndex ? 1f : 0.4f);
    }
  }

  private void highlightSelectedToneChannel(ImageView[] buttons, int selectedIndex) {
    for (int i = 0; i < buttons.length; i++) {
      buttons[i].setAlpha(i == selectedIndex ? 1f : 0.4f);
    }
  }

  private static int valueToProgress(float value, RangeSpec spec) {
    float clamped = Math.max(spec.min, Math.min(spec.max, value));
    float t = (clamped - spec.min) / (spec.max - spec.min);
    return Math.round(t * spec.seekMax);
  }

  private static float progressToValue(int progress, RangeSpec spec) {
    float t = (float) progress / (float) spec.seekMax;
    return spec.min + t * (spec.max - spec.min);
  }

  private static String formatValue(float v, RangeSpec spec) {
    if (spec.integer) return String.valueOf(Math.round(v));
    if (Math.abs(v) >= 100f) return String.format("%.0f", v);
    if (Math.abs(v) >= 10f) return String.format("%.1f", v);
    return String.format("%.2f", v);
  }

  private void callListener(String key, float value) {
    if (listener == null) return;
    switch (key) {
      case "Exposure":
        listener.onExposureChanged(value);
        break;
      case "Brightness":
        listener.onBrightnessChanged(value);
        break;
      case "Contrast":
        listener.onContrastChanged(value);
        break;
      case "Shadow":
        listener.onShadowChanged(value);
        break;
      case "Highlights":
        listener.onHighlightsChanged(value);
        break;

      case "Temperature":
        listener.onTemperatureChanged(value);
        break;
      case "Tint":
        listener.onTintChanged(value);
        break;
      case "Saturation":
        listener.onSaturationChanged(value);
        break;
      case "Vibrance":
        listener.onVibranceChanged(value);
        break;

      case "Sharpen":
        listener.onSharpenChanged(value);
        break;
      case "Vignette":
        listener.onVignetteChanged(value);
        break;
      case "Gamma":
        listener.onGammaChanged(value);
        break;
      case "Pixelation":
        listener.onPixelationChanged(value);
        break;
      case "Kuwahara":
        listener.onKuwaharaChanged(value);
        break;
      case "Emboss":
        listener.onEmbossChanged(value);
        break;
      case "Crosshatch":
        listener.onCrosshatchChanged(value);
        break;
      case "Threshold":
        listener.onThresholdChanged(value);
        break;
      case "Swirl":
        listener.onSwirlChanged(value);
        break;
      case "Sketch":
        listener.onSketchChanged(value);
        break;
    }
  }

  private void showOnly(View target) {
    if (!(allControls instanceof ViewGroup)) return;
    ViewGroup vg = (ViewGroup) allControls;
    for (int i = 0; i < vg.getChildCount(); i++) {
      View child = vg.getChildAt(i);
      child.setVisibility(child == target ? View.VISIBLE : View.INVISIBLE);
    }
    if (topTitle != null) topTitle.setVisibility(View.INVISIBLE);
  }

  private void showAll() {
    if (!(allControls instanceof ViewGroup)) return;
    ViewGroup vg = (ViewGroup) allControls;
    for (int i = 0; i < vg.getChildCount(); i++) {
      vg.getChildAt(i).setVisibility(View.VISIBLE);
    }
    if (topTitle != null) topTitle.setVisibility(View.VISIBLE);
  }

  private void setBottomSheetTransparent(boolean transparent) {
    if (bottomSheetContainer == null) return;
    if (transparent) {
      bottomSheetContainer.setBackgroundColor(Color.TRANSPARENT);
    } else if (originalBgDrawable != null) {
      bottomSheetContainer.setBackground(originalBgDrawable);
    }
  }
}

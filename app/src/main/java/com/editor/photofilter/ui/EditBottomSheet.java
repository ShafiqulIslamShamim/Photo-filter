package com.editor.photofilter.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.ArrayMap;
import android.view.LayoutInflater;
import android.view.*;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.editor.photofilter.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.LinkedHashMap;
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
    }

    // ---------- Range & Neutral configuration (edit here to change UI ranges) ----------
    // seekMax: resolution of the slider (higher = finer control). integer==true forces whole steps.
    private static class RangeSpec {
        final float min, max, neutral;
        final int seekMax;
        final boolean integer;
        RangeSpec(float min, float max, float neutral) { this(min, max, neutral, 1000, false); }
        RangeSpec(float min, float max, float neutral, int seekMax, boolean integer) {
            this.min = min; this.max = max; this.neutral = neutral; this.seekMax = seekMax; this.integer = integer;
        }
    }

    // Order here = order in the bottom sheet (expects matching layout IDs like layoutExposure, etc.)
    private static final String[] KEYS_IN_ORDER = new String[]{
            "Exposure","Brightness","Contrast","Shadow","Highlights",
            "Temperature","Tint","Saturation","Vibrance",
            "Sharpen","Vignette","Gamma","Pixelation","Kuwahara",
            "Emboss","Crosshatch","Threshold","Swirl","Sketch"
    };

    // Per-control ranges & neutral values (sourced from GPUImage docs; tweak as you like).
    private static final Map<String, RangeSpec> RANGES = new LinkedHashMap<>();
    static {
        // Light
        RANGES.put("Exposure",   new RangeSpec(-10f, 10f, 0f));      // neutral 0
        RANGES.put("Brightness", new RangeSpec(-1f, 1f, 0f));        // neutral 0
        RANGES.put("Contrast",   new RangeSpec(0f, 4f, 1f));         // neutral 1
        RANGES.put("Shadow",     new RangeSpec(0f, 1f, 0f));         // neutral 0
        RANGES.put("Highlights", new RangeSpec(0f, 1f, 1f));         // neutral 1

        // Color
        RANGES.put("Temperature", new RangeSpec(4000f, 7000f, 5000f, 3000, true)); // Kelvin; neutral 5000K
        RANGES.put("Tint",        new RangeSpec(-200f, 200f, 0f));                 // neutral 0
        RANGES.put("Saturation",  new RangeSpec(0f, 2f, 1f));                      // neutral 1
        RANGES.put("Vibrance",    new RangeSpec(-1.2f, 1.2f, 0f));                 // neutral 0

        // Effects
        RANGES.put("Sharpen",     new RangeSpec(-4f, 4f, 0f));                     // neutral 0
        RANGES.put("Vignette",    new RangeSpec(0f, 1f, 1f));                      // using 'end'; neutral 1 = off
        RANGES.put("Gamma",       new RangeSpec(0f, 3f, 1f));                      // neutral 1
        RANGES.put("Pixelation",  new RangeSpec(1f, 100f, 1f, 990, true));         // neutral 1 (off)
        RANGES.put("Kuwahara",    new RangeSpec(1f, 8f, 1f, 7, true));             // radius; >1 to enable
        RANGES.put("Emboss",      new RangeSpec(0f, 4f, 0f));                      // neutral 0 = off
        RANGES.put("Crosshatch",  new RangeSpec(0f, 0.06f, 0f, 600, false));       // spacing; 0 = off
        RANGES.put("Threshold",   new RangeSpec(0f, 1f, 0f));                      // 0 = off
        RANGES.put("Swirl",       new RangeSpec(-2f, 2f, 0f));                     // angle; 0 = off

        // Sketch is a switch; still store 0/1
        RANGES.put("Sketch",      new RangeSpec(0f, 1f, 0f, 1, true));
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

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_edit, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        allControls = view.findViewById(R.id.allControls);
        topTitle = view.findViewById(R.id.topTitle); // add this

        view.post(() -> {
            if (getDialog() != null) {
                bottomSheetContainer = getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
                if (bottomSheetContainer != null) originalBgDrawable = bottomSheetContainer.getBackground();
            }
        });

        setupControls(allControls);
    }

    private void setupControls(View root) {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        for (String key : KEYS_IN_ORDER) {
            int layoutId = getResources().getIdentifier("layout" + key, "id", requireContext().getPackageName());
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

    // Load saved value
    boolean isOn = prefs.getFloat(key, spec.neutral) > 0f;
    switchOption.setChecked(isOn);
    valueTxt.setText(isOn ? "1.00" : "0.00");

    // 🔹 Switch toggle listener
    switchOption.setOnCheckedChangeListener((btn, checked) -> {
        float val = checked ? 1f : 0f;
        prefs.edit().putFloat(key, val).apply();
        valueTxt.setText(checked ? "1.00" : "0.00");
        callListener(key, val);
    });

    // 🔹 Reset button
    resetSwitchBtn.setOnClickListener(v -> {
        switchOption.setChecked(spec.neutral > 0f); // neutral (0f = off)
        float val = switchOption.isChecked() ? 1f : 0f;
        prefs.edit().putFloat(key, val).apply();
        valueTxt.setText(val == 1f ? "1.00" : "0.00");
        callListener(key, val);
    });

    // 🔹 Common touch listener (layout + switch)
    View.OnTouchListener touchEffect = (v, event) -> {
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
        return false; // false রাখুন → default কাজ (Switch toggle) চলবে
    };

    if (switchLayoutRoot != null) {
        switchLayoutRoot.setOnTouchListener(touchEffect);
    }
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

            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                    float v = progressToValue(p, spec);
                    if (spec.integer) v = Math.round(v);
                    valueTxt.setText(formatValue(v, spec));
                    prefs.edit().putFloat(key, v).apply();
                    callListener(key, v);
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {
                    showOnly(layout);
                    setBottomSheetTransparent(true);
                }
                @Override public void onStopTrackingTouch(SeekBar seekBar) {
                    showAll();
                    setBottomSheetTransparent(false);
                }
            });

            resetBtn.setOnClickListener(v -> {
                seekBar.setProgress(valueToProgress(spec.neutral, spec));
            });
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
        if (Math.abs(v) >= 10f)  return String.format("%.1f", v);
        return String.format("%.2f", v);
    }

    private void callListener(String key, float value) {
        if (listener == null) return;
        switch (key) {
            case "Exposure":   listener.onExposureChanged(value); break;
            case "Brightness": listener.onBrightnessChanged(value); break;
            case "Contrast":   listener.onContrastChanged(value); break;
            case "Shadow":     listener.onShadowChanged(value); break;
            case "Highlights": listener.onHighlightsChanged(value); break;

            case "Temperature": listener.onTemperatureChanged(value); break;
            case "Tint":        listener.onTintChanged(value); break;
            case "Saturation":  listener.onSaturationChanged(value); break;
            case "Vibrance":    listener.onVibranceChanged(value); break;

            case "Sharpen":     listener.onSharpenChanged(value); break;
            case "Vignette":    listener.onVignetteChanged(value); break;
            case "Gamma":       listener.onGammaChanged(value); break;
            case "Pixelation":  listener.onPixelationChanged(value); break;
            case "Kuwahara":    listener.onKuwaharaChanged(value); break;
            case "Emboss":      listener.onEmbossChanged(value); break;
            case "Crosshatch":  listener.onCrosshatchChanged(value); break;
            case "Threshold":   listener.onThresholdChanged(value); break;
            case "Swirl":       listener.onSwirlChanged(value); break;
            case "Sketch":      listener.onSketchChanged(value); break;
        }
    }

    private void showOnly(View target) {
    if (!(allControls instanceof ViewGroup)) return;
    ViewGroup vg = (ViewGroup) allControls;
    for (int i = 0; i < vg.getChildCount(); i++) {
        View child = vg.getChildAt(i);
        child.setVisibility(child == target ? View.VISIBLE : View.INVISIBLE);
    }
    if (topTitle != null) topTitle.setVisibility(View.INVISIBLE); // 🔹 টপ টাইটেল হাইড
}

    private void showAll() {
    if (!(allControls instanceof ViewGroup)) return;
    ViewGroup vg = (ViewGroup) allControls;
    for (int i = 0; i < vg.getChildCount(); i++) {
        vg.getChildAt(i).setVisibility(View.VISIBLE);
    }
    if (topTitle != null) topTitle.setVisibility(View.VISIBLE); // 🔹 টপ টাইটেল শো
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
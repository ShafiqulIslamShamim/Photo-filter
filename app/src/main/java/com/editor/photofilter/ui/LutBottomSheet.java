package com.editor.photofilter.ui;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.editor.photofilter.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;

public class LutBottomSheet extends BottomSheetDialogFragment {

    public interface LutListener {
        void onPickLut();
        void onIntensityChanged(float intensity);
        void onRemoveLut();
    }

    private LutListener listener;
    private float initialIntensity;

    public LutBottomSheet(LutListener listener, float initialIntensity) {
        this.listener = listener;
        this.initialIntensity = initialIntensity;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.bottomsheet_lut, container, false);

        View rootLayout = view.findViewById(R.id.bottomsheet_root);
        MaterialButton btnPick = view.findViewById(R.id.btnPickLut);
        MaterialButton btnRemove = view.findViewById(R.id.btnRemoveLut);
        Slider slider = view.findViewById(R.id.sliderIntensity);

        // Store dynamic theme background of root
        Drawable originalRootBg = rootLayout.getBackground();
        // Will store parent background dynamically when first touched
        final Drawable[] originalParentBg = {null};

        slider.setValue(initialIntensity);

        btnPick.setOnClickListener(v -> {
            if (listener != null) listener.onPickLut();
        });

        btnRemove.setOnClickListener(v -> {
            if (listener != null) listener.onRemoveLut();
            dismiss();
        });

        slider.addOnChangeListener((s, value, fromUser) -> {
            if (listener != null) listener.onIntensityChanged(value);
        });

        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                // Get the real BottomSheet container (parent of our root layout)
                View parent = (View) rootLayout.getParent();
                if (originalParentBg[0] == null && parent != null) {
                    originalParentBg[0] = parent.getBackground();
                }

                // Hide all except slider
                for (int i = 0; i < ((ViewGroup) rootLayout).getChildCount(); i++) {
                    View child = ((ViewGroup) rootLayout).getChildAt(i);
                    if (child != slider) {
                        child.setVisibility(View.INVISIBLE);
                    }
                }

                // Remove both root and parent backgrounds
                rootLayout.setBackground(null);
                if (parent != null) parent.setBackground(null);
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                // Show back everything
                for (int i = 0; i < ((ViewGroup) rootLayout).getChildCount(); i++) {
                    View child = ((ViewGroup) rootLayout).getChildAt(i);
                    child.setVisibility(View.VISIBLE);
                }

                // Restore both root and parent backgrounds
                rootLayout.setBackground(originalRootBg);
                View parent = (View) rootLayout.getParent();
                if (parent != null && originalParentBg[0] != null) {
                    parent.setBackground(originalParentBg[0]);
                }
            }
        });

        return view;
    }
}
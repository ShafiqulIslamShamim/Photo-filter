package com.editor.videofilter.ui;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.editor.photofilter.R; // adjust if your video module has a separate R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;

public class VideoLutBottomSheet extends BottomSheetDialogFragment {

  public interface VideoLutListener {
    void onPickVideoLut();

    void onVideoLutIntensityChanged(float intensity);

    void onRemoveVideoLut();
  }

  private VideoLutListener listener;
  private float initialIntensity;

  public VideoLutBottomSheet(VideoLutListener listener, float initialIntensity) {
    this.listener = listener;
    this.initialIntensity = initialIntensity;
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {

    View view = inflater.inflate(R.layout.bottomsheet_video_lut, container, false);

    View rootLayout = view.findViewById(R.id.videoBottomSheetRoot);
    MaterialButton btnPick = view.findViewById(R.id.btnPickVideoLut);
    MaterialButton btnRemove = view.findViewById(R.id.btnRemoveVideoLut);
    Slider slider = view.findViewById(R.id.sliderVideoLutIntensity);

    // Store dynamic theme background of root
    Drawable originalRootBg = rootLayout.getBackground();
    final Drawable[] originalParentBg = {null};

    slider.setValue(initialIntensity);

    btnPick.setOnClickListener(
        v -> {
          if (listener != null) listener.onPickVideoLut();
        });

    btnRemove.setOnClickListener(
        v -> {
          if (listener != null) listener.onRemoveVideoLut();
          dismiss();
        });

    slider.addOnChangeListener(
        (s, value, fromUser) -> {
          if (listener != null) listener.onVideoLutIntensityChanged(value);
        });

    slider.addOnSliderTouchListener(
        new Slider.OnSliderTouchListener() {
          @Override
          public void onStartTrackingTouch(@NonNull Slider slider) {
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

            rootLayout.setBackground(null);
            if (parent != null) parent.setBackground(null);
          }

          @Override
          public void onStopTrackingTouch(@NonNull Slider slider) {
            // Restore children
            for (int i = 0; i < ((ViewGroup) rootLayout).getChildCount(); i++) {
              View child = ((ViewGroup) rootLayout).getChildAt(i);
              child.setVisibility(View.VISIBLE);
            }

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

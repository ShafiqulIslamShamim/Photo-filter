package com.editor.photofilter;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PointF;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.exifinterface.media.ExifInterface;
import com.editor.photofilter.ui.EditBottomSheet;
import com.editor.photofilter.ui.LutBottomSheet;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import jp.co.cyberagent.android.gpuimage.GPUImage;
import jp.co.cyberagent.android.gpuimage.GPUImageView;
import jp.co.cyberagent.android.gpuimage.filter.*;

public class SecondActivity extends AppCompatActivity {

  private static final int REQUEST_CODE_OPEN_FOLDER = 3001;
  private static final String PREFS_NAME = "edits";

  private ImageView originalView;
  private GPUImageView filteredView;

  // LUT
  private GPUImageLookupFilter lookupFilter;

  // Light
  private GPUImageExposureFilter exposureFilter;
  private GPUImageBrightnessFilter brightnessFilter;
  private GPUImageContrastFilter contrastFilter;
  private GPUImageHighlightShadowFilter shadowHighlightFilter;

  // Color
  private GPUImageWhiteBalanceFilter whiteBalanceFilter;
  private GPUImageSaturationFilter saturationFilter;
  private GPUImageVibranceFilter vibranceFilter;

  // Effects
  private GPUImageSharpenFilter sharpenFilter;
  private GPUImageVignetteFilter vignetteFilter;
  private GPUImageGammaFilter gammaFilter;
  private GPUImagePixelationFilter pixelationFilter;
  private GPUImageKuwaharaFilter kuwaharaFilter;
  private GPUImageEmbossFilter embossFilter;
  private GPUImageCrosshatchFilter crosshatchFilter;
  private GPUImageThresholdEdgeDetectionFilter thresholdFilter;
  private GPUImageSwirlFilter swirlFilter;
  private GPUImageSketchFilter sketchFilter;

  private GPUImageRGBFilter colorToneFilter;
  private GPUImageToneCurveFilter toneCurveFilter;

  // State
  private Uri currentImageUri;
  private Uri saveFolderUri = null;
  private boolean sketchEnabled;
  private float currentIntensity = 1.0f;

  private float exposureValue;
  private float brightnessValue;
  private float contrastValue;
  private float shadowsValue;
  private float highlightsValue;

  private float temperatureValue;
  private float tintValue;
  private float saturationValue;
  private float vibranceValue;

  private float sharpenValue;
  private float vignetteEndValue;
  private float gammaValue;
  private float pixelationValue;
  private int kuwaharaValue;
  private float embossValue;
  private float crosshatchSpacing;
  private float thresholdValue;
  private float swirlAngle;

  private float colorToneValue;
  private int colorToneColor;

  // Tone Curve State
  private List<PointF> toneCurveRgbPoints;
  private List<PointF> toneCurveRedPoints;
  private List<PointF> toneCurveGreenPoints;
  private List<PointF> toneCurveBluePoints;

  private final ActivityResultLauncher<String> lutPicker =
      registerForActivityResult(
          new ActivityResultContracts.GetContent(),
          uri -> {
            if (uri != null) applyLutFromUri(uri);
          });

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    applyLocalTheme();
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_second);

    MaterialToolbar toolbar = findViewById(R.id.topAppBar);
    toolbar.setNavigationOnClickListener(v -> finish());

    // Reset button in toolbar
    toolbar.setOnMenuItemClickListener(
        item -> {
          if (item.getItemId() == R.id.action_reset) {
            resetAllEdits();
            return true;
          } else if (item.getItemId() == R.id.action_save) {
            if (saveFolderUri == null) {
              pickSaveFolder();
            } else {
              saveEditedImageToFolder();
            }
            return true;
          }
          return false;
        });

    originalView = findViewById(R.id.originalView);
    filteredView = findViewById(R.id.filteredView);
    filteredView.setScaleType(GPUImage.ScaleType.CENTER_INSIDE);

    BottomNavigationView bottomNavigation = findViewById(R.id.bottom_navigation);

    // Load image with aspect ratio adjustment
    currentImageUri = getIntent().getData();
    if (currentImageUri != null) {
      try (InputStream in = getContentResolver().openInputStream(currentImageUri)) {
        Bitmap bmp = BitmapFactory.decodeStream(in);
        originalView.setImageBitmap(bmp);
        filteredView.setImage(bmp);

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        float aspectRatio = (float) bmp.getHeight() / bmp.getWidth();
        int calculatedHeight = (int) (screenWidth * aspectRatio);

        FrameLayout.LayoutParams params =
            new FrameLayout.LayoutParams(screenWidth, calculatedHeight);
        params.gravity = Gravity.CENTER;
        originalView.setLayoutParams(params);
        filteredView.setLayoutParams(params);
        filteredView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
      } catch (Exception e) {
        e.printStackTrace();
      }
    }

    // Init filters
    initFilters();
    loadPrefsAndApply();

    bottomNavigation.setOnItemSelectedListener(
        item -> {
          if (item.getItemId() == R.id.nav_filter) {
            LutBottomSheet sheet =
                new LutBottomSheet(
                    new LutBottomSheet.LutListener() {
                      @Override
                      public void onPickLut() {
                        lutPicker.launch("image/*");
                      }

                      @Override
                      public void onIntensityChanged(float intensity) {
                        currentIntensity = intensity;
                        if (lookupFilter != null) {
                          lookupFilter.setIntensity(intensity);
                          updatePreview();
                        }
                      }

                      @Override
                      public void onRemoveLut() {
                        lookupFilter = null;
                        updatePreview();
                      }
                    },
                    currentIntensity);
            sheet.show(getSupportFragmentManager(), "lutSheet");
            return true;
          } else if (item.getItemId() == R.id.nav_edit) {
            EditBottomSheet sheet =
                new EditBottomSheet(
                    new EditBottomSheet.EditListener() {
                      private final SharedPreferences prefs =
                          getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

                      private void save(String key, float v) {
                        prefs.edit().putFloat(key, v).apply();
                      }

                      private void saveColor(String key, int color) {
                        prefs.edit().putInt(key, color).apply();
                      }

                      // Light
                      @Override
                      public void onExposureChanged(float v) {
                        exposureValue = v;
                        exposureFilter.setExposure(v);
                        save("Exposure", v);
                        updatePreview();
                      }

                      @Override
                      public void onBrightnessChanged(float v) {
                        brightnessValue = v;
                        brightnessFilter.setBrightness(v);
                        save("Brightness", v);
                        updatePreview();
                      }

                      @Override
                      public void onContrastChanged(float v) {
                        contrastValue = v;
                        contrastFilter.setContrast(v);
                        save("Contrast", v);
                        updatePreview();
                      }

                      @Override
                      public void onShadowChanged(float v) {
                        shadowsValue = v;
                        shadowHighlightFilter.setShadows(v);
                        save("Shadow", v);
                        updatePreview();
                      }

                      @Override
                      public void onHighlightsChanged(float v) {
                        highlightsValue = v;
                        shadowHighlightFilter.setHighlights(v);
                        save("Highlights", v);
                        updatePreview();
                      }

                      // Color
                      @Override
                      public void onTemperatureChanged(float v) {
                        temperatureValue = v;
                        whiteBalanceFilter.setTemperature(v);
                        save("Temperature", v);
                        updatePreview();
                      }

                      @Override
                      public void onTintChanged(float v) {
                        tintValue = v;
                        whiteBalanceFilter.setTint(v);
                        save("Tint", v);
                        updatePreview();
                      }

                      @Override
                      public void onSaturationChanged(float v) {
                        saturationValue = v;
                        saturationFilter.setSaturation(v);
                        save("Saturation", v);
                        updatePreview();
                      }

                      @Override
                      public void onVibranceChanged(float v) {
                        vibranceValue = v;
                        vibranceFilter.setVibrance(v);
                        save("Vibrance", v);
                        updatePreview();
                      }

                      // Effects
                      @Override
                      public void onSharpenChanged(float v) {
                        sharpenValue = v;
                        sharpenFilter.setSharpness(v);
                        save("Sharpen", v);
                        updatePreview();
                      }

                      @Override
                      public void onVignetteChanged(float v) {
                        vignetteEndValue = v;
                        vignetteFilter.setVignetteEnd(v);
                        save("Vignette", v);
                        updatePreview();
                      }

                      @Override
                      public void onGammaChanged(float v) {
                        gammaValue = v;
                        gammaFilter.setGamma(v);
                        save("Gamma", v);
                        updatePreview();
                      }

                      @Override
                      public void onPixelationChanged(float v) {
                        pixelationValue = v;
                        pixelationFilter.setPixel(v);
                        save("Pixelation", v);
                        updatePreview();
                      }

                      @Override
                      public void onKuwaharaChanged(float v) {
                        kuwaharaValue = Math.round(v);
                        kuwaharaFilter.setRadius(kuwaharaValue);
                        save("Kuwahara", v);
                        updatePreview();
                      }

                      @Override
                      public void onEmbossChanged(float v) {
                        embossValue = v;
                        embossFilter.setIntensity(v);
                        save("Emboss", v);
                        updatePreview();
                      }

                      @Override
                      public void onCrosshatchChanged(float v) {
                        crosshatchSpacing = v;
                        crosshatchFilter.setCrossHatchSpacing(v);
                        save("Crosshatch", v);
                        updatePreview();
                      }

                      @Override
                      public void onThresholdChanged(float v) {
                        thresholdValue = v;
                        thresholdFilter.setThreshold(v);
                        save("Threshold", v);
                        updatePreview();
                      }

                      @Override
                      public void onSwirlChanged(float v) {
                        swirlAngle = v;
                        swirlFilter.setAngle(v);
                        save("Swirl", v);
                        updatePreview();
                      }

                      @Override
                      public void onSketchChanged(float v) {
                        sketchEnabled = v > 0f;
                        prefs.edit().putFloat("Sketch", sketchEnabled ? 1f : 0f).apply();
                        updatePreview();
                      }

                      // Color Tone
                      @Override
                      public void onColorToneChanged(int c, float v) {
                        colorToneValue = v;
                        colorToneColor = c;
                        applyColorTone(colorToneFilter, c, v);
                        save("ColorTone", v);
                        saveColor("ColorToneColor", c);
                        updatePreview();
                      }

                      // Tone Curve
                      @Override
                      public void onToneCurveChanged(
                          List<PointF> rgb,
                          List<PointF> red,
                          List<PointF> green,
                          List<PointF> blue) {
                        toneCurveRgbPoints = rgb != null ? new ArrayList<>(rgb) : new ArrayList<>();
                        toneCurveRedPoints = red != null ? new ArrayList<>(red) : new ArrayList<>();
                        toneCurveGreenPoints =
                            green != null ? new ArrayList<>(green) : new ArrayList<>();
                        toneCurveBluePoints =
                            blue != null ? new ArrayList<>(blue) : new ArrayList<>();
                        applyToneCurve(
                            toneCurveFilter,
                            toneCurveRgbPoints,
                            toneCurveRedPoints,
                            toneCurveGreenPoints,
                            toneCurveBluePoints);
                        prefs
                            .edit()
                            .putString("ToneCurveRGB", pointFListToString(toneCurveRgbPoints))
                            .putString("ToneCurveRed", pointFListToString(toneCurveRedPoints))
                            .putString("ToneCurveGreen", pointFListToString(toneCurveGreenPoints))
                            .putString("ToneCurveBlue", pointFListToString(toneCurveBluePoints))
                            .apply();
                        updatePreview();
                      }
                    });
            sheet.show(getSupportFragmentManager(), "editSheet");
            return true;
          }
          return false;
        });

    // Long press compare button
    toolbar.post(
        () -> {
          MenuItem compareItem = toolbar.getMenu().findItem(R.id.action_compare);
          if (compareItem != null) {
            View actionView = compareItem.getActionView();
            if (actionView != null) {
              View compareBtn = actionView.findViewById(R.id.btn_compare);
              if (compareBtn != null) {
                compareBtn.setOnTouchListener(
                    (v, event) -> {
                      switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                          showOriginalOnly();
                          return true;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                          showFiltered();
                          return true;
                      }
                      return false;
                    });
              }
            }
          }
        });

    updatePreview(); // Initial preview update
  }

  private void applyToneCurve(
      GPUImageToneCurveFilter toneCurveFilter,
      List<PointF> rgb,
      List<PointF> red,
      List<PointF> green,
      List<PointF> blue) {
    if (toneCurveFilter == null) return;

    if (rgb != null && !rgb.isEmpty()) {
      toneCurveFilter.setRgbCompositeControlPoints(rgb.toArray(new PointF[0]));
    }
    if (red != null && !red.isEmpty()) {
      toneCurveFilter.setRedControlPoints(red.toArray(new PointF[0]));
    }
    if (green != null && !green.isEmpty()) {
      toneCurveFilter.setGreenControlPoints(green.toArray(new PointF[0]));
    }
    if (blue != null && !blue.isEmpty()) {
      toneCurveFilter.setBlueControlPoints(blue.toArray(new PointF[0]));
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

  private void applyColorTone(GPUImageRGBFilter colorToneFilter, int color, float intensity) {
    if (colorToneFilter == null) return;

    float r = Color.red(color) / 255f;
    float g = Color.green(color) / 255f;
    float b = Color.blue(color) / 255f;

    float blend = Math.max(0f, Math.min(1f, intensity));

    colorToneFilter.setRed(1.0f + (r - 1.0f) * blend);
    colorToneFilter.setGreen(1.0f + (g - 1.0f) * blend);
    colorToneFilter.setBlue(1.0f + (b - 1.0f) * blend);
  }

  private void initFilters() {
    exposureFilter = new GPUImageExposureFilter();
    brightnessFilter = new GPUImageBrightnessFilter();
    contrastFilter = new GPUImageContrastFilter();
    shadowHighlightFilter = new GPUImageHighlightShadowFilter();

    whiteBalanceFilter = new GPUImageWhiteBalanceFilter();
    saturationFilter = new GPUImageSaturationFilter();
    vibranceFilter = new GPUImageVibranceFilter();

    sharpenFilter = new GPUImageSharpenFilter();
    vignetteFilter = new GPUImageVignetteFilter();
    gammaFilter = new GPUImageGammaFilter();
    pixelationFilter = new GPUImagePixelationFilter();
    kuwaharaFilter = new GPUImageKuwaharaFilter();
    embossFilter = new GPUImageEmbossFilter();
    crosshatchFilter = new GPUImageCrosshatchFilter();
    thresholdFilter = new GPUImageThresholdEdgeDetectionFilter();
    swirlFilter = new GPUImageSwirlFilter();
    sketchFilter = new GPUImageSketchFilter();

    colorToneFilter = new GPUImageRGBFilter();
    toneCurveFilter = new GPUImageToneCurveFilter();
  }

  private void loadPrefsAndApply() {
    SharedPreferences p = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

    // Light
    exposureValue = p.getFloat("Exposure", 0f);
    brightnessValue = p.getFloat("Brightness", 0f);
    contrastValue = p.getFloat("Contrast", 1f);
    shadowsValue = p.getFloat("Shadow", 0f);
    highlightsValue = p.getFloat("Highlights", 1f);
    exposureFilter.setExposure(exposureValue);
    brightnessFilter.setBrightness(brightnessValue);
    contrastFilter.setContrast(contrastValue);
    shadowHighlightFilter.setShadows(shadowsValue);
    shadowHighlightFilter.setHighlights(highlightsValue);

    // Color
    temperatureValue = p.getFloat("Temperature", 5000f);
    tintValue = p.getFloat("Tint", 0f);
    saturationValue = p.getFloat("Saturation", 1f);
    vibranceValue = p.getFloat("Vibrance", 0f);
    whiteBalanceFilter.setTemperature(temperatureValue);
    whiteBalanceFilter.setTint(tintValue);
    saturationFilter.setSaturation(saturationValue);
    vibranceFilter.setVibrance(vibranceValue);

    // Effects
    sharpenValue = p.getFloat("Sharpen", 0f);
    vignetteEndValue = p.getFloat("Vignette", 1f);
    gammaValue = p.getFloat("Gamma", 1f);
    pixelationValue = p.getFloat("Pixelation", 1f);
    kuwaharaValue = Math.round(p.getFloat("Kuwahara", 1f));
    embossValue = p.getFloat("Emboss", 0f);
    crosshatchSpacing = p.getFloat("Crosshatch", 0f);
    thresholdValue = p.getFloat("Threshold", 0f);
    swirlAngle = p.getFloat("Swirl", 0f);
    sketchEnabled = p.getFloat("Sketch", 0f) > 0f;

    sharpenFilter.setSharpness(sharpenValue);
    vignetteFilter.setVignetteEnd(vignetteEndValue);
    gammaFilter.setGamma(gammaValue);
    pixelationFilter.setPixel(pixelationValue);
    kuwaharaFilter.setRadius(kuwaharaValue);
    embossFilter.setIntensity(embossValue);
    crosshatchFilter.setCrossHatchSpacing(crosshatchSpacing);
    thresholdFilter.setThreshold(thresholdValue);
    swirlFilter.setAngle(swirlAngle);

    // Color Tone
    colorToneValue = p.getFloat("ColorTone", 0f);
    colorToneColor = p.getInt("ColorToneColor", Color.RED);
    applyColorTone(colorToneFilter, colorToneColor, colorToneValue);

    // Tone Curve
    toneCurveRgbPoints = stringToPointFList(p.getString("ToneCurveRGB", ""));
    toneCurveRedPoints = stringToPointFList(p.getString("ToneCurveRed", ""));
    toneCurveGreenPoints = stringToPointFList(p.getString("ToneCurveGreen", ""));
    toneCurveBluePoints = stringToPointFList(p.getString("ToneCurveBlue", ""));
    if (!toneCurveRgbPoints.isEmpty()
        || !toneCurveRedPoints.isEmpty()
        || !toneCurveGreenPoints.isEmpty()
        || !toneCurveBluePoints.isEmpty()) {
      applyToneCurve(
          toneCurveFilter,
          toneCurveRgbPoints,
          toneCurveRedPoints,
          toneCurveGreenPoints,
          toneCurveBluePoints);
    }
  }

  private void applyLutFromUri(Uri lutUri) {
    if (lutUri == null) {
      lookupFilter = null;
      updatePreview();
      return;
    }
    try (InputStream in = getContentResolver().openInputStream(lutUri)) {
      Bitmap lutBitmap = BitmapFactory.decodeStream(in);
      if (lutBitmap != null) {
        lookupFilter = new GPUImageLookupFilter();
        lookupFilter.setBitmap(lutBitmap);
        lookupFilter.setIntensity(currentIntensity);
      } else {
        lookupFilter = null;
      }
      updatePreview();
    } catch (Exception e) {
      e.printStackTrace();
      lookupFilter = null;
      updatePreview();
    }
  }

  private void updatePreview() {
    GPUImageFilter filterChain = buildActiveFilter();
    filteredView.setFilter(filterChain);
    filteredView.requestRender();
    new Handler(Looper.getMainLooper())
        .postDelayed(
            () -> {
              filteredView.requestRender();
            },
            100);
    Log.d("PreviewUpdate", "Filter updated and rendered");
  }

  private void clearGPUImageView() {
    if (filteredView != null) {
      filteredView.setFilter(new GPUImageFilter());
      filteredView.requestRender();
    }
  }

  private void showOriginalOnly() {
    originalView.setVisibility(View.VISIBLE);
    filteredView.setVisibility(View.GONE);
  }

  private void showFiltered() {
    originalView.setVisibility(View.GONE);
    filteredView.setVisibility(View.VISIBLE);
    filteredView.requestRender();
  }

  private void resetAllEdits() {
    new MaterialAlertDialogBuilder(this)
        .setTitle("Reset Edits")
        .setMessage("Are you sure you want to reset all edits? This action cannot be undone.")
        .setPositiveButton(
            "Reset",
            (dialog, which) -> {
              getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply();
              lookupFilter = null;
              currentIntensity = 1.0f;
              exposureValue = 0f;
              brightnessValue = 0f;
              contrastValue = 1f;
              shadowsValue = 0f;
              highlightsValue = 1f;
              temperatureValue = 5000f;
              tintValue = 0f;
              saturationValue = 1f;
              vibranceValue = 0f;
              sharpenValue = 0f;
              vignetteEndValue = 1f;
              gammaValue = 1f;
              pixelationValue = 1f;
              kuwaharaValue = 1;
              embossValue = 0f;
              crosshatchSpacing = 0f;
              thresholdValue = 0f;
              swirlAngle = 0f;
              sketchEnabled = false;
              colorToneValue = 0f;
              colorToneColor = Color.RED;
              toneCurveRgbPoints = new ArrayList<>();
              toneCurveRedPoints = new ArrayList<>();
              toneCurveGreenPoints = new ArrayList<>();
              toneCurveBluePoints = new ArrayList<>();

              initFilters();
              if (currentImageUri != null) {
                try (InputStream in = getContentResolver().openInputStream(currentImageUri)) {
                  Bitmap bmp = BitmapFactory.decodeStream(in);
                  filteredView.setImage(bmp);
                } catch (Exception e) {
                  e.printStackTrace();
                }
              }
              updatePreview();
            })
        .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
        .show();
  }

  private void pickSaveFolder() {
    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
    intent.addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION
            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    startActivityForResult(intent, REQUEST_CODE_OPEN_FOLDER);
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == REQUEST_CODE_OPEN_FOLDER && resultCode == RESULT_OK) {
      if (data != null && data.getData() != null) {
        Uri treeUri = data.getData();
        final int takeFlags =
            data.getFlags()
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        getContentResolver().takePersistableUriPermission(treeUri, takeFlags);
        String docId = DocumentsContract.getTreeDocumentId(treeUri);
        saveFolderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
        Log.d("SaveDebug", "Normalized saveFolderUri = " + saveFolderUri);
        saveEditedImageToFolder();
      }
    }
  }

  private void saveEditedImageToFolder() {
    if (currentImageUri == null || saveFolderUri == null) {
      Toast.makeText(this, "No image or folder selected", Toast.LENGTH_SHORT).show();
      return;
    }

    View dialogView = getLayoutInflater().inflate(R.layout.dialog_saving, null);
    AlertDialog savingDialog =
        new MaterialAlertDialogBuilder(this).setView(dialogView).setCancelable(false).create();
    savingDialog.show();

    Bitmap editedBitmap = null;
    try {
      BitmapFactory.Options opts = new BitmapFactory.Options();
      opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
      InputStream in = getContentResolver().openInputStream(currentImageUri);
      Bitmap originalBitmap = BitmapFactory.decodeStream(in, null, opts);
      if (in != null) in.close();

      if (originalBitmap == null) {
        savingDialog.dismiss();
        Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
        return;
      }

      GPUImage gpuImage = new GPUImage(this);
      gpuImage.setImage(originalBitmap);
      gpuImage.setFilter(createSaveFilter());
      editedBitmap = gpuImage.getBitmapWithFilterApplied();
      gpuImage.deleteImage();

      if (editedBitmap == null) {
        savingDialog.dismiss();
        Toast.makeText(this, "Failed to apply filters", Toast.LENGTH_SHORT).show();
        return;
      }
    } catch (Exception e) {
      e.printStackTrace();
      savingDialog.dismiss();
      Toast.makeText(this, "Error processing image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
      return;
    }

    Bitmap finalEditedBitmap = editedBitmap;
    new AsyncTask<Void, Void, String>() {
      @Override
      protected String doInBackground(Void... voids) {
        try {
          String baseName = getFileNameFromUri(currentImageUri);
          if (baseName == null) baseName = "EditedImage.jpg";
          String nameOnly =
              baseName.contains(".") ? baseName.substring(0, baseName.lastIndexOf(".")) : baseName;
          String extension =
              baseName.contains(".") ? baseName.substring(baseName.lastIndexOf(".")) : ".jpg";
          int suffix = 0;
          String finalName;
          do {
            finalName =
                (suffix == 0)
                    ? (nameOnly + extension)
                    : (nameOnly + "(" + suffix + ")" + extension);
            suffix++;
          } while (fileExistsInFolder(saveFolderUri, finalName));

          Uri newFileUri = createFileInFolder(saveFolderUri, finalName);
          if (newFileUri == null) return "Failed to create file";

          OutputStream out = getContentResolver().openOutputStream(newFileUri);
          if (out == null) return "Failed to open output stream";

          finalEditedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out);
          out.flush();
          out.close();

          copyExif(currentImageUri, newFileUri);

          return "Saved as "
              + finalName
              + " ("
              + finalEditedBitmap.getWidth()
              + "x"
              + finalEditedBitmap.getHeight()
              + ")";
        } catch (Exception e) {
          e.printStackTrace();
          return "Error saving image: " + e.getMessage();
        } finally {
          if (finalEditedBitmap != null && !finalEditedBitmap.isRecycled()) {
            finalEditedBitmap.recycle();
          }
        }
      }

      @Override
      protected void onPostExecute(String result) {
        savingDialog.dismiss();
        Toast.makeText(SecondActivity.this, result, Toast.LENGTH_LONG).show();
      }
    }.execute();
  }

  private boolean hasToneCurveChanges() {
    return !toneCurveRgbPoints.isEmpty()
        || !toneCurveRedPoints.isEmpty()
        || !toneCurveGreenPoints.isEmpty()
        || !toneCurveBluePoints.isEmpty();
  }

  private GPUImageFilter createSaveFilter() {
    List<GPUImageFilter> filters = new ArrayList<>();
    if (lookupFilter != null) {
      GPUImageLookupFilter newLookup = new GPUImageLookupFilter();
      newLookup.setBitmap(lookupFilter.getBitmap());
      newLookup.setIntensity(currentIntensity);
      filters.add(newLookup);
    }
    if (exposureValue != 0f) {
      GPUImageExposureFilter newExposure = new GPUImageExposureFilter();
      newExposure.setExposure(exposureValue);
      filters.add(newExposure);
    }
    if (brightnessValue != 0f) {
      GPUImageBrightnessFilter newBrightness = new GPUImageBrightnessFilter();
      newBrightness.setBrightness(brightnessValue);
      filters.add(newBrightness);
    }
    if (contrastValue != 1f) {
      GPUImageContrastFilter newContrast = new GPUImageContrastFilter();
      newContrast.setContrast(contrastValue);
      filters.add(newContrast);
    }
    if (shadowsValue != 0f || highlightsValue != 1f) {
      GPUImageHighlightShadowFilter newShadowHighlight = new GPUImageHighlightShadowFilter();
      newShadowHighlight.setShadows(shadowsValue);
      newShadowHighlight.setHighlights(highlightsValue);
      filters.add(newShadowHighlight);
    }
    if (temperatureValue != 5000f || tintValue != 0f) {
      GPUImageWhiteBalanceFilter newWhiteBalance = new GPUImageWhiteBalanceFilter();
      newWhiteBalance.setTemperature(temperatureValue);
      newWhiteBalance.setTint(tintValue);
      filters.add(newWhiteBalance);
    }
    if (saturationValue != 1f) {
      GPUImageSaturationFilter newSaturation = new GPUImageSaturationFilter();
      newSaturation.setSaturation(saturationValue);
      filters.add(newSaturation);
    }
    if (vibranceValue != 0f) {
      GPUImageVibranceFilter newVibrance = new GPUImageVibranceFilter();
      newVibrance.setVibrance(vibranceValue);
      filters.add(newVibrance);
    }
    if (sharpenValue != 0f) {
      GPUImageSharpenFilter newSharpen = new GPUImageSharpenFilter();
      newSharpen.setSharpness(sharpenValue);
      filters.add(newSharpen);
    }
    if (vignetteEndValue != 1f) {
      GPUImageVignetteFilter newVignette = new GPUImageVignetteFilter();
      newVignette.setVignetteEnd(vignetteEndValue);
      filters.add(newVignette);
    }
    if (gammaValue != 1f) {
      GPUImageGammaFilter newGamma = new GPUImageGammaFilter();
      newGamma.setGamma(gammaValue);
      filters.add(newGamma);
    }
    if (pixelationValue > 1f) {
      GPUImagePixelationFilter newPixelation = new GPUImagePixelationFilter();
      newPixelation.setPixel(pixelationValue);
      filters.add(newPixelation);
    }
    if (kuwaharaValue > 1) {
      GPUImageKuwaharaFilter newKuwahara = new GPUImageKuwaharaFilter();
      newKuwahara.setRadius(kuwaharaValue);
      filters.add(newKuwahara);
    }
    if (embossValue > 0f) {
      GPUImageEmbossFilter newEmboss = new GPUImageEmbossFilter();
      newEmboss.setIntensity(embossValue);
      filters.add(newEmboss);
    }
    if (crosshatchSpacing > 0f) {
      GPUImageCrosshatchFilter newCrosshatch = new GPUImageCrosshatchFilter();
      newCrosshatch.setCrossHatchSpacing(crosshatchSpacing);
      filters.add(newCrosshatch);
    }
    if (thresholdValue > 0f) {
      GPUImageThresholdEdgeDetectionFilter newThreshold =
          new GPUImageThresholdEdgeDetectionFilter();
      newThreshold.setThreshold(thresholdValue);
      filters.add(newThreshold);
    }
    if (swirlAngle != 0f) {
      GPUImageSwirlFilter newSwirl = new GPUImageSwirlFilter();
      newSwirl.setAngle(swirlAngle);
      filters.add(newSwirl);
    }
    if (sketchEnabled) {
      filters.add(new GPUImageSketchFilter());
    }
    if (colorToneValue > 0f) {
      GPUImageRGBFilter newColorTone = new GPUImageRGBFilter();
      applyColorTone(newColorTone, colorToneColor, colorToneValue);
      filters.add(newColorTone);
    }
    if (hasToneCurveChanges()) {
      GPUImageToneCurveFilter newToneCurve = new GPUImageToneCurveFilter();
      applyToneCurve(
          newToneCurve,
          toneCurveRgbPoints,
          toneCurveRedPoints,
          toneCurveGreenPoints,
          toneCurveBluePoints);
      filters.add(newToneCurve);
    }
    return filters.isEmpty() ? new GPUImageFilter() : new GPUImageFilterGroup(filters);
  }

  private GPUImageFilter buildActiveFilter() {
    List<GPUImageFilter> filters = new ArrayList<>();
    if (lookupFilter != null) filters.add(lookupFilter);
    if (exposureValue != 0f) filters.add(exposureFilter);
    if (brightnessValue != 0f) filters.add(brightnessFilter);
    if (contrastValue != 1f) filters.add(contrastFilter);
    if (shadowsValue != 0f || highlightsValue != 1f) filters.add(shadowHighlightFilter);
    if (temperatureValue != 5000f || tintValue != 0f) filters.add(whiteBalanceFilter);
    if (saturationValue != 1f) filters.add(saturationFilter);
    if (vibranceValue != 0f) filters.add(vibranceFilter);
    if (sharpenValue != 0f) filters.add(sharpenFilter);
    if (vignetteEndValue != 1f) filters.add(vignetteFilter);
    if (gammaValue != 1f) filters.add(gammaFilter);
    if (pixelationValue > 1f) filters.add(pixelationFilter);
    if (kuwaharaValue > 1) filters.add(kuwaharaFilter);
    if (embossValue > 0f) filters.add(embossFilter);
    if (crosshatchSpacing > 0f) filters.add(crosshatchFilter);
    if (thresholdValue > 0f) filters.add(thresholdFilter);
    if (swirlAngle != 0f) filters.add(swirlFilter);
    if (sketchEnabled) filters.add(sketchFilter);
    if (colorToneValue > 0f) filters.add(colorToneFilter);
    if (hasToneCurveChanges()) filters.add(toneCurveFilter);
    return filters.isEmpty() ? new GPUImageFilter() : new GPUImageFilterGroup(filters);
  }

  private boolean fileExistsInFolder(Uri folderUri, String fileName) {
    try {
      Uri childrenUri =
          DocumentsContract.buildChildDocumentsUriUsingTree(
              folderUri, DocumentsContract.getTreeDocumentId(folderUri));
      Cursor cursor =
          getContentResolver()
              .query(
                  childrenUri,
                  new String[] {DocumentsContract.Document.COLUMN_DISPLAY_NAME},
                  null,
                  null,
                  null);
      if (cursor != null) {
        while (cursor.moveToNext()) {
          String name = cursor.getString(0);
          if (fileName.equalsIgnoreCase(name)) {
            cursor.close();
            return true;
          }
        }
        cursor.close();
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
    return false;
  }

  private Uri createFileInFolder(Uri folderUri, String fileName) {
    try {
      if (DocumentsContract.isDocumentUri(this, folderUri)) {
        String docId = DocumentsContract.getTreeDocumentId(folderUri);
        folderUri = DocumentsContract.buildDocumentUriUsingTree(folderUri, docId);
      }
      String extension =
          fileName.contains(".") ? fileName.substring(fileName.lastIndexOf(".")) : ".jpg";
      String mimeType = "image/jpeg";
      if (extension.equalsIgnoreCase(".png")) mimeType = "image/png";
      else if (extension.equalsIgnoreCase(".webp")) mimeType = "image/webp";
      return DocumentsContract.createDocument(getContentResolver(), folderUri, mimeType, fileName);
    } catch (Exception e) {
      e.printStackTrace();
      return null;
    }
  }

  private void copyExif(Uri sourceUri, Uri destUri) {
    try {
      InputStream in = getContentResolver().openInputStream(sourceUri);
      File tempFile = File.createTempFile("exif", ".jpg", getCacheDir());
      FileOutputStream tempOut = new FileOutputStream(tempFile);
      byte[] buf = new byte[1024];
      int len;
      while ((len = in.read(buf)) > 0) tempOut.write(buf, 0, len);
      in.close();
      tempOut.close();
      ExifInterface oldExif = new ExifInterface(tempFile.getAbsolutePath());
      ExifInterface newExif =
          new ExifInterface(
              getContentResolver().openFileDescriptor(destUri, "rw").getFileDescriptor());
      String[] tags = {
        ExifInterface.TAG_APERTURE_VALUE, ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_EXPOSURE_TIME, ExifInterface.TAG_F_NUMBER, ExifInterface.TAG_FLASH,
        ExifInterface.TAG_FOCAL_LENGTH, ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_DATESTAMP, ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_TIMESTAMP, ExifInterface.TAG_ISO_SPEED_RATINGS,
            ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL, ExifInterface.TAG_ORIENTATION, ExifInterface.TAG_SUBSEC_TIME,
        ExifInterface.TAG_WHITE_BALANCE
      };
      for (String tag : tags) {
        String val = oldExif.getAttribute(tag);
        if (val != null) newExif.setAttribute(tag, val);
      }
      newExif.saveAttributes();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private String getFileNameFromUri(Uri uri) {
    String result = null;
    Cursor cursor = getContentResolver().query(uri, null, null, null, null);
    try {
      if (cursor != null && cursor.moveToFirst()) {
        int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
        if (index >= 0) result = cursor.getString(index);
      }
    } finally {
      if (cursor != null) cursor.close();
    }
    return result;
  }

  private void applyLocalTheme() {
    String themePref = SharedPrefValues.getValue("theme_preference", "0");
    switch (themePref) {
      case "2": // Dark
        setTheme(R.style.AppThemeDark);
        break;
      case "3": // Light
        setTheme(R.style.AppThemeLight);
        break;
      default: // System/default
        setTheme(R.style.AppTheme);
        break;
    }
  }

  private void applySystemBarIconColors(Window window) {
    String themePref = SharedPrefValues.getValue("theme_preference", "0");

    boolean isLightTheme;

    switch (themePref) {
      case "2": // Dark theme
        isLightTheme = false;
        break;
      case "3": // Light theme
        isLightTheme = true;
        break;
      default:
        int nightModeFlags =
            getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        isLightTheme = (nightModeFlags != Configuration.UI_MODE_NIGHT_YES);
        break;
    }

    WindowCompat.setDecorFitsSystemWindows(window, false);
    window.setStatusBarColor(Color.TRANSPARENT);
    window.setNavigationBarColor(Color.TRANSPARENT);

    WindowInsetsControllerCompat insetsController =
        WindowCompat.getInsetsController(window, window.getDecorView());

    if (insetsController != null) {
      insetsController.setAppearanceLightStatusBars(isLightTheme);
      insetsController.setAppearanceLightNavigationBars(isLightTheme);
    }
  }
}

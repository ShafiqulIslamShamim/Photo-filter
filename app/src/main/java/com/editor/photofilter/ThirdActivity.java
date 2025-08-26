package com.editor.photofilter;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.daasuu.gpuv.composer.FillMode;
import com.daasuu.gpuv.composer.GPUMp4Composer;
import com.daasuu.gpuv.egl.filter.GlFilter;
import com.daasuu.gpuv.egl.filter.GlFilterGroup;
import com.daasuu.gpuv.player.GPUPlayerView;
import com.editor.videofilter.ui.GlGpuImageLookupFilter;
import com.editor.videofilter.ui.VideoLutBottomSheet;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.SimpleExoPlayer; // Updated import
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ThirdActivity extends AppCompatActivity
    implements VideoLutBottomSheet.VideoLutListener {

  private static final String MIME_MP4 = "video/mp4";

  private MaterialToolbar toolbar;
  private GPUPlayerView gpuPlayerView;
  private SimpleExoPlayer player; // Updated to SimpleExoPlayer

  private Uri videoUri;
  private Bitmap lutBitmap;
  private float lutIntensity = 1f;

  private GlFilter activePreviewFilter = new GlFilter();

  // SAF – pick LUT image
  private final ActivityResultLauncher<String[]> pickLutLauncher =
      registerForActivityResult(
          new ActivityResultContracts.OpenDocument(),
          uri -> {
            if (uri != null) {
              getContentResolver()
                  .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
              loadLutFromUri(uri);
            }
          });

  // SAF – create/save filtered video
  private final ActivityResultLauncher<Intent> createVideoLauncher =
      registerForActivityResult(
          new ActivityResultContracts.StartActivityForResult(),
          result -> {
            if (result.getData() == null || result.getResultCode() != RESULT_OK) return;
            Uri destDocUri = result.getData().getData();
            if (destDocUri != null) {
              exportWithComposerThenCopyTo(destDocUri);
            }
          });

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_third);

    toolbar = findViewById(R.id.videoTopAppBar);
    toolbar.setNavigationOnClickListener(v -> finish());

    setupToolbarMenuActions();

    gpuPlayerView = findViewById(R.id.filteredVideoView);

    videoUri = getIntent() != null ? getIntent().getData() : null;
    if (videoUri == null) {
      Toast.makeText(this, "No video Uri", Toast.LENGTH_SHORT).show();
      finish();
      return;
    }

    initPlayer();

    applyPreviewFilter(buildCurrentFilter());

    // Bottom nav → Filter
    BottomNavigationView bottomNav = findViewById(R.id.videoBottomNav);
    bottomNav.setOnItemSelectedListener(
        item -> {
          if (item.getItemId() == R.id.nav_filter_video) {
            openLutSheet();
            return true;
          }
          return false;
        });
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (gpuPlayerView != null) gpuPlayerView.onResume();
    if (player != null) player.play();
  }

  @Override
  protected void onPause() {
    if (player != null) player.pause();
    if (gpuPlayerView != null) gpuPlayerView.onPause();
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    if (player != null) {
      player.release();
      player = null;
    }
    if (lutBitmap != null && !lutBitmap.isRecycled()) {
      lutBitmap.recycle();
      lutBitmap = null;
    }
    super.onDestroy();
  }

  // ---------------------------
  // ExoPlayer + GPUPlayer setup
  // ---------------------------
  private void initPlayer() {
    player = new SimpleExoPlayer.Builder(this).build(); // Use SimpleExoPlayer
    player.setMediaItem(MediaItem.fromUri(videoUri));
    player.prepare();
    player.setPlayWhenReady(true);

    try {
      gpuPlayerView.setSimpleExoPlayer(player); // Compatible with older GPUPlayerView
    } catch (Exception e) {
      Toast.makeText(this, "Failed to set player: " + e.getMessage(), Toast.LENGTH_LONG).show();
      finish();
      return;
    }
  }

  // --------------------------------
  // Building/setting the preview LUT
  // --------------------------------
  private GlFilter buildCurrentFilter() {
    if (lutBitmap == null) {
      return new GlFilter();
    }
    GlGpuImageLookupFilter lut = new GlGpuImageLookupFilter(lutBitmap);
    lut.setIntensity(lutIntensity);
    return new GlFilterGroup(lut);
  }

  private void applyPreviewFilter(GlFilter filter) {
    activePreviewFilter = filter;
    gpuPlayerView.setGlFilter(filter);
  }

  // ------------------------
  // Menu: compare/reset/save
  // ------------------------
  private void setupToolbarMenuActions() {
    //     toolbar.inflateMenu(R.menu.top_app_video_menu);

    // Compare (press & hold)
    toolbar.post(
        () -> {
          MenuItem compareItem = toolbar.getMenu().findItem(R.id.action_video_compare);
          if (compareItem != null && compareItem.getActionView() != null) {
            View compareBtn = compareItem.getActionView().findViewById(R.id.btn_compare);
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
        });

    // Reset
    MenuItem resetItem = toolbar.getMenu().findItem(R.id.action_video_reset);
    if (resetItem != null && resetItem.getActionView() != null) {
      View resetBtn = resetItem.getActionView().findViewById(R.id.btn_reset);
      if (resetBtn != null) {
        resetBtn.setOnClickListener(
            v -> {
              lutBitmap = null;
              lutIntensity = 1f;
              applyPreviewFilter(new GlFilter());
              Toast.makeText(this, "Reset to original", Toast.LENGTH_SHORT).show();
            });
      }
    }

    // Save
    MenuItem saveItem = toolbar.getMenu().findItem(R.id.action_video_save);
    if (saveItem != null && saveItem.getActionView() != null) {
      View saveBtn = saveItem.getActionView().findViewById(R.id.btn_save);
      if (saveBtn != null) {
        saveBtn.setOnClickListener(v -> launchCreateDocument());
      }
    }
  }

  private void showOriginalOnly() {
    gpuPlayerView.setGlFilter(new GlFilter());
  }

  private void showFiltered() {
    gpuPlayerView.setGlFilter(activePreviewFilter);
  }

  // ---------------------
  // LUT bottom sheet hook
  // ---------------------
  private void openLutSheet() {
    VideoLutBottomSheet sheet = new VideoLutBottomSheet(this, lutIntensity);
    sheet.show(getSupportFragmentManager(), "video_lut_sheet");
  }

  @Override
  public void onPickVideoLut() {
    pickLutLauncher.launch(new String[] {"image/*"});
  }

  @Override
  public void onVideoLutIntensityChanged(float intensity) {
    lutIntensity = intensity;
    applyPreviewFilter(buildCurrentFilter());
  }

  @Override
  public void onRemoveVideoLut() {
    lutBitmap = null;
    applyPreviewFilter(new GlFilter());
    Toast.makeText(this, "LUT removed", Toast.LENGTH_SHORT).show();
  }

  // -------------
  // SAF – load LUT
  // -------------
  private void loadLutFromUri(Uri uri) {
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      Bitmap bmp = BitmapFactory.decodeStream(in);
      if (bmp == null) {
        Toast.makeText(this, "Failed to decode LUT", Toast.LENGTH_SHORT).show();
        return;
      }
      if (lutBitmap != null && !lutBitmap.isRecycled()) lutBitmap.recycle();
      lutBitmap = bmp;
      applyPreviewFilter(buildCurrentFilter());
      Toast.makeText(this, "LUT loaded", Toast.LENGTH_SHORT).show();
    } catch (Exception e) {
      Toast.makeText(this, "Error loading LUT: " + e.getMessage(), Toast.LENGTH_SHORT).show();
    }
  }

  // -------------
  // SAF – export
  // -------------
  private void launchCreateDocument() {
    String suggested = "filtered_" + System.currentTimeMillis() + ".mp4";

    Intent intent =
        new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(MIME_MP4)
            .putExtra(Intent.EXTRA_TITLE, suggested);

    createVideoLauncher.launch(intent);
  }

  private void exportWithComposerThenCopyTo(Uri destDocUri) {
    File tmpOut = new File(getCacheDir(), "export_" + System.currentTimeMillis() + ".mp4");

    int outW = 0, outH = 0;
    try {
      MediaMetadataRetriever mmr = new MediaMetadataRetriever();
      mmr.setDataSource(this, videoUri);
      String w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
      String h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
      if (w != null) outW = Integer.parseInt(w);
      if (h != null) outH = Integer.parseInt(h);
      mmr.release();
    } catch (Throwable ignored) {
    }

    GlFilter exportFilter = buildCurrentFilter();

    new GPUMp4Composer(getPathForComposer(videoUri), tmpOut.getAbsolutePath())
        .fillMode(FillMode.PRESERVE_ASPECT_FIT)
        .size(outW > 0 && outH > 0 ? outW : 0, outH > 0 && outH > 0 ? outH : 0)
        .filter(exportFilter)
        .listener(
            new GPUMp4Composer.Listener() {
              @Override
              public void onProgress(double progress) {}

              @Override
              public void onCompleted() {
                runOnUiThread(
                    () -> {
                      try {
                        copyFileToDocumentUri(tmpOut, destDocUri);
                        Toast.makeText(ThirdActivity.this, "Saved", Toast.LENGTH_SHORT).show();
                      } catch (Exception e) {
                        Toast.makeText(
                                ThirdActivity.this,
                                "Copy failed: " + e.getMessage(),
                                Toast.LENGTH_LONG)
                            .show();
                      } finally {
                        tmpOut.delete();
                      }
                    });
              }

              @Override
              public void onCanceled() {}

              @Override
              public void onFailed(Exception exception) {
                runOnUiThread(
                    () -> {
                      Toast.makeText(
                              ThirdActivity.this,
                              "Export failed: " + exception.getMessage(),
                              Toast.LENGTH_LONG)
                          .show();
                      tmpOut.delete();
                    });
              }
            })
        .start();
  }

  private void copyFileToDocumentUri(File src, Uri destDocUri) throws Exception {
    try (InputStream in = new FileInputStream(src);
        java.io.OutputStream out = getContentResolver().openOutputStream(destDocUri, "w")) {
      if (out == null) throw new IllegalStateException("Cannot open output stream");
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
      out.flush();
    }
  }

  private String getPathForComposer(Uri uri) {
    if ("file".equalsIgnoreCase(uri.getScheme())) return uri.getPath();
    try {
      File tmp = new File(getCacheDir(), "src_" + System.currentTimeMillis() + ".mp4");
      try (InputStream in = getContentResolver().openInputStream(uri);
          FileOutputStream out = new FileOutputStream(tmp)) {
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
        out.flush();
      }
      return tmp.getAbsolutePath();
    } catch (Exception e) {
      return uri.getPath();
    }
  }
}

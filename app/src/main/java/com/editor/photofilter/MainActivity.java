package com.editor.photofilter;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.util.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.appbar.MaterialToolbar;

public class MainActivity extends AppCompatActivity {

  private static final int PICK_IMAGE_REQUEST = 1;
  private static final String TAG = "MainActivity";

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    applyLocalTheme();
    super.onCreate(savedInstanceState);
    applySystemBarIconColors(getWindow());
    OTAUpdateHelper.checkForUpdatesIfDue(this);

    boolean logcat = SharedPrefValues.getValue("enable_logcat", false);
    if (logcat) {
      StoragePermissionHelper.checkAndRequestStoragePermission(this);
      if (StoragePermissionHelper.isPermissionGranted(this)) {
        LogcatSaver.RunLog(this); // Pass context since LogcatSaver now uses SAF
      }
    }

    setContentView(R.layout.activity_main);

    // ✅ Apply insets to root view
    View rootView = findViewById(android.R.id.content);
    ViewCompat.setOnApplyWindowInsetsListener(
        rootView,
        (v, insets) -> {
          Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
          return insets;
        });

    MaterialToolbar toolbar = findViewById(R.id.topAppBar);
    setSupportActionBar(toolbar);

    RelativeLayout rootLayout = findViewById(R.id.rootLayout);
    rootLayout.setOnClickListener(
        v -> {
          Intent intent = new Intent(Intent.ACTION_PICK);
          intent.setType("image/* video/*");
          startActivityForResult(intent, PICK_IMAGE_REQUEST);
        });

    // logDynamicColors(this);

  }

  private void logDynamicColors(Context context) {
    int[] attrs =
        new int[] {
          com.google.android.material.R.attr.colorPrimary,
          com.google.android.material.R.attr.colorOnPrimary,
          com.google.android.material.R.attr.colorPrimaryContainer,
          com.google.android.material.R.attr.colorOnPrimaryContainer,
          com.google.android.material.R.attr.colorPrimaryInverse,
          com.google.android.material.R.attr.colorPrimaryFixed,
          com.google.android.material.R.attr.colorPrimaryFixedDim,
          com.google.android.material.R.attr.colorOnPrimaryFixed,
          com.google.android.material.R.attr.colorOnPrimaryFixedVariant,
          com.google.android.material.R.attr.colorSecondary,
          com.google.android.material.R.attr.colorOnSecondary,
          com.google.android.material.R.attr.colorSecondaryContainer,
          com.google.android.material.R.attr.colorOnSecondaryContainer,
          com.google.android.material.R.attr.colorSecondaryFixed,
          com.google.android.material.R.attr.colorSecondaryFixedDim,
          com.google.android.material.R.attr.colorOnSecondaryFixed,
          com.google.android.material.R.attr.colorOnSecondaryFixedVariant,
          com.google.android.material.R.attr.colorTertiary,
          com.google.android.material.R.attr.colorOnTertiary,
          com.google.android.material.R.attr.colorTertiaryContainer,
          com.google.android.material.R.attr.colorOnTertiaryContainer,
          com.google.android.material.R.attr.colorTertiaryFixed,
          com.google.android.material.R.attr.colorTertiaryFixedDim,
          com.google.android.material.R.attr.colorOnTertiaryFixed,
          com.google.android.material.R.attr.colorOnTertiaryFixedVariant,
          com.google.android.material.R.attr.colorError,
          com.google.android.material.R.attr.colorOnError,
          com.google.android.material.R.attr.colorErrorContainer,
          com.google.android.material.R.attr.colorOnErrorContainer,
          com.google.android.material.R.attr.colorOutline,
          com.google.android.material.R.attr.colorOutlineVariant,
          android.R.attr.colorBackground, // Use android namespace for background
          com.google.android.material.R.attr.colorOnBackground,
          com.google.android.material.R.attr.colorSurface,
          com.google.android.material.R.attr.colorOnSurface,
          com.google.android.material.R.attr.colorSurfaceVariant,
          com.google.android.material.R.attr.colorOnSurfaceVariant,
          com.google.android.material.R.attr.colorSurfaceInverse,
          com.google.android.material.R.attr.colorOnSurfaceInverse,
          com.google.android.material.R.attr.colorSurfaceBright,
          com.google.android.material.R.attr.colorSurfaceDim,
          com.google.android.material.R.attr.colorSurfaceContainer,
          com.google.android.material.R.attr.colorSurfaceContainerLow,
          com.google.android.material.R.attr.colorSurfaceContainerLowest,
          com.google.android.material.R.attr.colorSurfaceContainerHigh,
          com.google.android.material.R.attr.colorSurfaceContainerHighest
        };

    String[] names =
        new String[] {
          "colorPrimary",
          "colorOnPrimary",
          "colorPrimaryContainer",
          "colorOnPrimaryContainer",
          "colorPrimaryInverse",
          "colorPrimaryFixed",
          "colorPrimaryFixedDim",
          "colorOnPrimaryFixed",
          "colorOnPrimaryFixedVariant",
          "colorSecondary",
          "colorOnSecondary",
          "colorSecondaryContainer",
          "colorOnSecondaryContainer",
          "colorSecondaryFixed",
          "colorSecondaryFixedDim",
          "colorOnSecondaryFixed",
          "colorOnSecondaryFixedVariant",
          "colorTertiary",
          "colorOnTertiary",
          "colorTertiaryContainer",
          "colorOnTertiaryContainer",
          "colorTertiaryFixed",
          "colorTertiaryFixedDim",
          "colorOnTertiaryFixed",
          "colorOnTertiaryFixedVariant",
          "colorError",
          "colorOnError",
          "colorErrorContainer",
          "colorOnErrorContainer",
          "colorOutline",
          "colorOutlineVariant",
          "colorBackground",
          "colorOnBackground",
          "colorSurface",
          "colorOnSurface",
          "colorSurfaceVariant",
          "colorOnSurfaceVariant",
          "colorSurfaceInverse",
          "colorOnSurfaceInverse",
          "colorSurfaceBright",
          "colorSurfaceDim",
          "colorSurfaceContainer",
          "colorSurfaceContainerLow",
          "colorSurfaceContainerLowest",
          "colorSurfaceContainerHigh",
          "colorSurfaceContainerHighest"
        };

    for (int i = 0; i < attrs.length; i++) {
      int color = getThemeColor(context, attrs[i]);
      String hex = String.format("#%08X", color);
      Log.d("ThemeColors", names[i] + ": " + hex);
    }
  }

  private int getThemeColor(Context context, int attrResId) {
    TypedValue typedValue = new TypedValue();
    Resources.Theme theme = context.getTheme();
    if (theme.resolveAttribute(attrResId, typedValue, true)) {
      return typedValue.data;
    } else {
      Log.e("ThemeColors", "Attribute not found: " + attrResId);
      return 0xFF00FF; // fallback magenta
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
      Uri uri = data.getData();
      if (uri != null) {
        // Get MIME type
        String type = getContentResolver().getType(uri);

        Intent intent;
        if (type != null && type.startsWith("image/")) {
          // It's an image → go to SecondActivity
          intent = new Intent(MainActivity.this, SecondActivity.class);
        } else if (type != null && type.startsWith("video/")) {
          // It's a video → go to ThirdActivity
          intent = new Intent(MainActivity.this, ThirdActivity.class);
        } else {
          // Unknown type → just return or handle gracefully
          return;
        }

        intent.setData(uri);
        startActivity(intent);
      }
    }

    // Handle folder picker result
    if (requestCode == StoragePermissionHelper.REQUEST_CODE_OLD_STORAGE) {
      StoragePermissionHelper.handleFolderPickerResult(this, requestCode, resultCode, data);

      boolean logcat = SharedPrefValues.getValue("enable_logcat", false);
      if (logcat && StoragePermissionHelper.isPermissionGranted(this)) {
        LogcatSaver.RunLog(this);
      }
    }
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
        // Follow system theme
        int nightModeFlags =
            getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        isLightTheme = (nightModeFlags != Configuration.UI_MODE_NIGHT_YES);
        break;
    }

    // Apply system UI bar settings
    WindowCompat.setDecorFitsSystemWindows(window, false);
    window.setStatusBarColor(Color.TRANSPARENT);
    window.setNavigationBarColor(Color.TRANSPARENT);

    WindowInsetsControllerCompat insetsController =
        WindowCompat.getInsetsController(window, window.getDecorView());

    if (insetsController != null) {
      // true = dark icons, false = light icons
      insetsController.setAppearanceLightStatusBars(isLightTheme);
      insetsController.setAppearanceLightNavigationBars(isLightTheme);
    }
  }

  @Override
  public void onRequestPermissionsResult(
      int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);

    if (requestCode == StoragePermissionHelper.REQUEST_CODE_OLD_STORAGE) {
      boolean granted = true;
      for (int result : grantResults) {
        if (result != PackageManager.PERMISSION_GRANTED) {
          granted = false;
          break;
        }
      }

      boolean logcat = SharedPrefValues.getValue("enable_logcat", false);
      if (granted && logcat && StoragePermissionHelper.isPermissionGranted(this)) {
        LogcatSaver.RunLog(this);
      }
    }
  }

  @Override
  public boolean onCreateOptionsMenu(Menu menu) {
    int menuId = getResources().getIdentifier("main_menu", "menu", getPackageName());
    if (menuId == 0) {
      Log.e(TAG, "Menu resource 'main_menu' not found");
      return false;
    }

    getMenuInflater().inflate(menuId, menu);

    // Settings button
    int settingsId = getResources().getIdentifier("settings", "id", getPackageName());
    int settingsIconId = getResources().getIdentifier("ic_settings", "drawable", getPackageName());
    if (settingsId != 0 && settingsIconId != 0) {
      menu.findItem(settingsId).setIcon(settingsIconId);
    } else {
      Log.e(TAG, "Menu item 'settings' or drawable 'ic_settings' not found");
    }

    // Reset button
    int ResetId = getResources().getIdentifier("action_reset", "id", getPackageName());
    int ResetIconId = getResources().getIdentifier("ic_reset", "drawable", getPackageName());
    if (ResetId != 0 && ResetIconId != 0) {
      menu.findItem(ResetId).setIcon(ResetIconId);
    } else {
      Log.e(TAG, "Menu item 'Reset' or drawable 'ic_reset' not found");
    }

    return true;
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {

    int id = item.getItemId();

    int settingsId = getResources().getIdentifier("settings", "id", getPackageName());

    if (id == settingsId) {
      startActivity(new Intent(this, SettingsActivity.class));
      return true;
    }

    if (id == R.id.action_reset) {
      // Restart the activity
      Intent intent = new Intent(this, MainActivity.class);
      intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
      finish(); // Close the current instance
      startActivity(intent); // Start a new instance
      return true;
    }

    return super.onOptionsItemSelected(item);
  }
}

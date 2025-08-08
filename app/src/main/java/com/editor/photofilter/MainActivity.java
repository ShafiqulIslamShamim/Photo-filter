package com.editor.photofilter;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import com.google.android.material.appbar.MaterialToolbar;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
    setSupportActionBar(toolbar);
        
        RelativeLayout rootLayout = findViewById(R.id.rootLayout);
rootLayout.setOnClickListener(v -> {
    Intent intent = new Intent(Intent.ACTION_PICK);
                intent.setType("image/* video/*");
                startActivityForResult(intent, PICK_IMAGE_REQUEST);
});

        
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            Intent intent = new Intent(MainActivity.this, SecondActivity.class);
            intent.setData(imageUri);
            startActivity(intent);
        }
    }
}
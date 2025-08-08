package com.editor.photofilter;

import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.google.android.material.appbar.MaterialToolbar;

public class SecondActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);
        
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        
toolbar.setNavigationOnClickListener(v -> {
    // Go back when back button is pressed
    finish();
});

        ImageView imagePreview = findViewById(R.id.imagePreview);
        BottomNavigationView bottomNavigation = findViewById(R.id.bottom_navigation);

        // সিলেক্টেড ইমেজ সেট করুন
        Uri imageUri = getIntent().getData();
        if (imageUri != null) {
            imagePreview.setImageURI(imageUri);
        }

        // বটম ন্যাভিগেশন হ্যান্ডল করুন
        bottomNavigation.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_filter) {
            // ফিল্টার লজিক যোগ করুন
            return true;
        } else if (id == R.id.nav_edit) {
            // এডিট লজিক যোগ করুন
            return true;
        }
        return false;
    }
});
    }
}
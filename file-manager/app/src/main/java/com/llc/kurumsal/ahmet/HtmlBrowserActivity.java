package com.llc.kurumsal.ahmet;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;

public class HtmlBrowserActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String filePath = getIntent().getStringExtra("file_path");
        if (filePath == null) {
            finish();
            return;
        }
        File file = new File(filePath);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(24, 32, 24, 24);
        topBar.setBackgroundColor(Color.parseColor("#1D4ED8"));

        Button backBtn = new Button(this);
        backBtn.setText("Geri");
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText("Ahmet In Browser");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(17);
        titleView.setPadding(16, 0, 16, 0);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(titleView);

        Button openElsewhereBtn = new Button(this);
        openElsewhereBtn.setText("Başka yerde aç");
        openElsewhereBtn.setOnClickListener(v -> {
            try {
                Uri contentUri = FileProvider.getUriForFile(
                        this, getPackageName() + ".fileprovider", file);
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(contentUri, "text/html");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(intent, "Başka yerde aç"));
            } catch (Exception e) {
                Toast.makeText(this, "Harici uygulama açılamadı", Toast.LENGTH_SHORT).show();
            }
        });
        topBar.addView(openElsewhereBtn);

        root.addView(topBar);

        WebView webView = new WebView(this);
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl(Uri.fromFile(file).toString());

        root.addView(webView);
        setContentView(root);
    }
}

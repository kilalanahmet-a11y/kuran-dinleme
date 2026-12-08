package com.llc.kurumsal.ahmet;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.MimeTypeMap;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERMS = 101;

    private LinearLayout permissionBanner;
    private LinearLayout folderHeader;
    private LinearLayout mediaFilterBar;
    private TextView pathText;
    private ListView listView;

    private File currentDir;
    private int currentTab = 0; // 0: Klasörler, 1: Medyalar, 2: Dosyalar
    private String mediaFilter = "ALL"; // ALL, VIDEO, AUDIO, IMAGE

    private final List<File> displayedFiles = new ArrayList<>();
    private ArrayAdapter<File> adapter;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        currentDir = Environment.getExternalStorageDirectory();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));

        // Top App Bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(32, 40, 32, 24);
        topBar.setBackgroundColor(Color.parseColor("#1E3A8A"));

        TextView appTitle = new TextView(this);
        appTitle.setText("File Manager by Ahmet LLC");
        appTitle.setTextColor(Color.WHITE);
        appTitle.setTextSize(19);
        topBar.addView(appTitle);
        root.addView(topBar);

        // Permission Banner
        permissionBanner = new LinearLayout(this);
        permissionBanner.setOrientation(LinearLayout.HORIZONTAL);
        permissionBanner.setGravity(Gravity.CENTER_VERTICAL);
        permissionBanner.setPadding(24, 16, 24, 16);
        permissionBanner.setBackgroundColor(Color.parseColor("#FEF3C7"));

        TextView permMsg = new TextView(this);
        permMsg.setText("Tüm dosyalara erişim izni gerekli.");
        permMsg.setTextColor(Color.parseColor("#92400E"));
        permMsg.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        permissionBanner.addView(permMsg);

        Button grantBtn = new Button(this);
        grantBtn.setText("İzin Ver");
        grantBtn.setOnClickListener(v -> requestAllPermissions());
        permissionBanner.addView(grantBtn);
        root.addView(permissionBanner);

        // 3 Tabs
        TabLayout tabLayout = new TabLayout(this);
        tabLayout.setBackgroundColor(Color.WHITE);
        tabLayout.setSelectedTabIndicatorColor(Color.parseColor("#1E3A8A"));
        tabLayout.setTabTextColors(Color.parseColor("#64748B"), Color.parseColor("#1E3A8A"));
        tabLayout.addTab(tabLayout.newTab().setText("Klasörler"));
        tabLayout.addTab(tabLayout.newTab().setText("Medyalar"));
        tabLayout.addTab(tabLayout.newTab().setText("Dosyalar"));
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                refreshCurrentTab();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {
                refreshCurrentTab();
            }
        });
        root.addView(tabLayout);

        // Folder navigation header
        folderHeader = new LinearLayout(this);
        folderHeader.setOrientation(LinearLayout.HORIZONTAL);
        folderHeader.setGravity(Gravity.CENTER_VERTICAL);
        folderHeader.setPadding(20, 12, 20, 12);
        folderHeader.setBackgroundColor(Color.parseColor("#E2E8F0"));

        Button upBtn = new Button(this);
        upBtn.setText("Üst Klasör");
        upBtn.setOnClickListener(v -> {
            if (currentDir != null && currentDir.getParentFile() != null && currentDir.getParentFile().canRead()) {
                currentDir = currentDir.getParentFile();
                loadFolder(currentDir);
            }
        });
        folderHeader.addView(upBtn);

        pathText = new TextView(this);
        pathText.setPadding(16, 0, 0, 0);
        pathText.setTextColor(Color.parseColor("#1E293B"));
        pathText.setTextSize(13);
        folderHeader.addView(pathText);
        root.addView(folderHeader);

        // Media filter bar
        mediaFilterBar = new LinearLayout(this);
        mediaFilterBar.setOrientation(LinearLayout.HORIZONTAL);
        mediaFilterBar.setPadding(16, 12, 16, 12);
        mediaFilterBar.setBackgroundColor(Color.parseColor("#E2E8F0"));
        addFilterButton("Tümü", "ALL");
        addFilterButton("Video", "VIDEO");
        addFilterButton("Ses", "AUDIO");
        addFilterButton("Görsel", "IMAGE");
        root.addView(mediaFilterBar);

        // File List
        listView = new ListView(this);
        listView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(listView);

        adapter = new ArrayAdapter<File>(this, android.R.layout.simple_list_item_2, android.R.id.text1, displayedFiles) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView t1 = view.findViewById(android.R.id.text1);
                TextView t2 = view.findViewById(android.R.id.text2);
                File f = displayedFiles.get(position);
                String prefix = f.isDirectory() ? "[Klasör] " : "[Dosya] ";
                t1.setText(prefix + f.getName());
                t1.setTextColor(Color.parseColor("#0F172A"));
                String info = f.isDirectory()
                        ? dateFormat.format(new Date(f.lastModified()))
                        : formatSize(f.length()) + " • " + dateFormat.format(new Date(f.lastModified()));
                t2.setText(info);
                t2.setTextColor(Color.parseColor("#64748B"));
                return view;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            File selected = displayedFiles.get(position);
            if (selected.isDirectory()) {
                currentDir = selected;
                loadFolder(currentDir);
            } else {
                openFile(selected);
            }
        });

        setContentView(root);
        checkAndUpdatePermissionsUI();
        refreshCurrentTab();
    }

    private void addFilterButton(String label, final String filterKey) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setOnClickListener(v -> {
            mediaFilter = filterKey;
            loadMedia();
        });
        mediaFilterBar.addView(btn);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkAndUpdatePermissionsUI();
        refreshCurrentTab();
    }

    private boolean hasAllAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void checkAndUpdatePermissionsUI() {
        permissionBanner.setVisibility(hasAllAccess() ? View.GONE : View.VISIBLE);
    }

    private void requestAllPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        }
        List<String> perms = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.READ_MEDIA_IMAGES);
            perms.add(Manifest.permission.READ_MEDIA_VIDEO);
            perms.add(Manifest.permission.READ_MEDIA_AUDIO);
        } else {
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }
        ActivityCompat.requestPermissions(this, perms.toArray(new String[0]), REQ_PERMS);
    }

    private void refreshCurrentTab() {
        folderHeader.setVisibility(currentTab == 0 ? View.VISIBLE : View.GONE);
        mediaFilterBar.setVisibility(currentTab == 1 ? View.VISIBLE : View.GONE);
        if (currentTab == 0) {
            loadFolder(currentDir);
        } else if (currentTab == 1) {
            loadMedia();
        } else {
            loadRecentFiles();
        }
    }

    private void loadFolder(File dir) {
        displayedFiles.clear();
        if (dir != null) {
            pathText.setText(dir.getAbsolutePath());
            File[] children = dir.listFiles();
            if (children != null) {
                Arrays.sort(children, (a, b) -> {
                    if (a.isDirectory() && !b.isDirectory()) return -1;
                    if (!a.isDirectory() && b.isDirectory()) return 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                });
                displayedFiles.addAll(Arrays.asList(children));
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void loadMedia() {
        displayedFiles.clear();
        if ("ALL".equals(mediaFilter) || "VIDEO".equals(mediaFilter)) {
            queryMediaStore(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, 100);
        }
        if ("ALL".equals(mediaFilter) || "AUDIO".equals(mediaFilter)) {
            queryMediaStore(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, 100);
        }
        if ("ALL".equals(mediaFilter) || "IMAGE".equals(mediaFilter)) {
            queryMediaStore(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, 100);
        }
        adapter.notifyDataSetChanged();
    }

    private void loadRecentFiles() {
        displayedFiles.clear();
        queryMediaStore(MediaStore.Files.getContentUri("external"), 100);
        adapter.notifyDataSetChanged();
    }

    private void queryMediaStore(Uri uri, int limit) {
        String[] projection = { MediaStore.MediaColumns.DATA };
        String sortOrder = MediaStore.MediaColumns.DATE_MODIFIED + " DESC";
        try (Cursor cursor = getContentResolver().query(uri, projection, null, null, sortOrder)) {
            if (cursor != null) {
                int dataIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA);
                int count = 0;
                while (cursor.moveToNext() && count < limit) {
                    String path = cursor.getString(dataIdx);
                    if (path != null) {
                        File f = new File(path);
                        if (f.exists() && f.isFile()) {
                            displayedFiles.add(f);
                            count++;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void openFile(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".webm")
                || name.endsWith(".avi") || name.endsWith(".3gp")) {
            Intent i = new Intent(this, VideoPlayerActivity.class);
            i.putExtra("file_path", file.getAbsolutePath());
            startActivity(i);
        } else if (name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".ogg")
                || name.endsWith(".m4a") || name.endsWith(".aac") || name.endsWith(".flac")) {
            Intent i = new Intent(this, AudioPlayerActivity.class);
            i.putExtra("file_path", file.getAbsolutePath());
            startActivity(i);
        } else if (name.endsWith(".html") || name.endsWith(".htm")) {
            Intent i = new Intent(this, HtmlBrowserActivity.class);
            i.putExtra("file_path", file.getAbsolutePath());
            startActivity(i);
        } else if (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png")
                || name.endsWith(".gif") || name.endsWith(".webp")) {
            ImageView img = new ImageView(this);
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
            img.setImageBitmap(bmp);
            img.setAdjustViewBounds(true);
            new AlertDialog.Builder(this)
                    .setTitle(file.getName())
                    .setView(img)
                    .setPositiveButton("Kapat", null)
                    .show();
        } else {
            String details = "Ad: " + file.getName()
                    + "\nYol: " + file.getAbsolutePath()
                    + "\nBoyut: " + formatSize(file.length())
                    + "\nDeğiştirilme: " + dateFormat.format(new Date(file.lastModified()));
            new AlertDialog.Builder(this)
                    .setTitle("Dosya Bilgisi")
                    .setMessage(details)
                    .setPositiveButton("Başka yerde aç", (d, w) -> openExternally(file))
                    .setNegativeButton("Kapat", null)
                    .show();
        }
    }

    private void openExternally(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            String ext = MimeTypeMap.getFileExtensionFromUrl(Uri.fromFile(file).toString());
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime == null) mime = "*/*";
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, mime);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Başka yerde aç"));
        } catch (Exception e) {
            Toast.makeText(this, "Dosya açılamadı", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String unit = "KMGTPE".charAt(exp - 1) + "B";
        return String.format(Locale.getDefault(), "%.1f %s", bytes / Math.pow(1024, exp), unit);
    }
}

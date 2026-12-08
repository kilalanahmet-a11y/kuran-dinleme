package com.ahmet.browser;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "browser_in_ahmet_prefs";
    private static final String KEY_API_KEY = "GMNI_API_KEY";
    private static final String KEY_MODEL = "gemini_model";
    private static final String KEY_AUTO_TRANSLATE = "auto_translate";
    private static final String KEY_SHORTCUTS = "shortcuts_json";
    private static final String KEY_BOOKMARKS = "bookmarks_json";

    private SharedPreferences prefs;

    private FrameLayout rootContainer;
    private LinearLayout apiKeyScreen;
    private LinearLayout browserScreen;

    private EditText urlInput;
    private Button tabsButton;
    private Button bookmarkButton;
    private Button menuButton;
    private ProgressBar progressBar;

    private FrameLayout contentArea;
    private ScrollView homeView;
    private GridLayout shortcutsGrid;
    private FrameLayout webViewContainer;

    private LinearLayout translateBar;
    private Button translateButton;
    private TextView translateStatusText;

    private final List<TabItem> tabs = new ArrayList<>();
    private int currentTabIndex = -1;
    private boolean isTranslating = false;

    private static class TabItem {
        WebView webView;
        String url = "";
        String title = "Yeni Sekme";
        boolean showingHome = true;
    }

    private static class LinkItem {
        String title;
        String url;

        LinkItem(String title, String url) {
            this.title = title;
            this.url = url;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        rootContainer = new FrameLayout(this);
        rootContainer.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        rootContainer.setBackgroundColor(Color.parseColor("#0F172A"));

        buildApiKeyScreen();
        buildBrowserScreen();

        rootContainer.addView(browserScreen);
        rootContainer.addView(apiKeyScreen);
        setContentView(rootContainer);

        String savedKey = prefs.getString(KEY_API_KEY, "");
        if (TextUtils.isEmpty(savedKey)) {
            showApiKeyScreen();
        } else {
            showBrowserScreen();
        }
    }

    private void buildApiKeyScreen() {
        apiKeyScreen = new LinearLayout(this);
        apiKeyScreen.setOrientation(LinearLayout.VERTICAL);
        apiKeyScreen.setGravity(Gravity.CENTER);
        apiKeyScreen.setPadding(dp(24), dp(24), dp(24), dp(24));
        apiKeyScreen.setBackgroundColor(Color.parseColor("#0F172A"));
        apiKeyScreen.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(24), dp(20), dp(24));
        card.setBackground(roundedBg("#1E293B", 16));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Browser in Ahmet");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(null, Typeface.BOLD);
        card.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Yapay zekâ destekli web sayfası çevirisi için GMNI_API_KEY anahtarınızı girin.");
        subtitle.setTextColor(Color.parseColor("#94A3B8"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        subtitle.setPadding(0, dp(8), 0, dp(16));
        card.addView(subtitle);

        final EditText keyInput = new EditText(this);
        keyInput.setHint("GMNI_API_KEY");
        keyInput.setHintTextColor(Color.parseColor("#64748B"));
        keyInput.setTextColor(Color.WHITE);
        keyInput.setSingleLine(true);
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        keyInput.setBackground(roundedBg("#0F172A", 10));
        String existingKey = prefs.getString(KEY_API_KEY, "");
        if (!TextUtils.isEmpty(existingKey)) {
            keyInput.setText(existingKey);
        }
        card.addView(keyInput);

        Button saveBtn = new Button(this);
        saveBtn.setText("Kaydet ve Devam Et");
        saveBtn.setAllCaps(false);
        saveBtn.setTextColor(Color.WHITE);
        saveBtn.setBackground(roundedBg("#2563EB", 10));
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        btnParams.topMargin = dp(16);
        saveBtn.setLayoutParams(btnParams);
        saveBtn.setOnClickListener(v -> {
            String key = keyInput.getText().toString().trim();
            if (key.isEmpty()) {
                Toast.makeText(this, "Lütfen geçerli bir GMNI_API_KEY girin.", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString(KEY_API_KEY, key).apply();
            showBrowserScreen();
        });
        card.addView(saveBtn);

        apiKeyScreen.addView(card);
    }

    private void buildBrowserScreen() {
        browserScreen = new LinearLayout(this);
        browserScreen.setOrientation(LinearLayout.VERTICAL);
        browserScreen.setBackgroundColor(Color.parseColor("#0F172A"));
        browserScreen.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(8), dp(8), dp(8), dp(8));
        topBar.setBackgroundColor(Color.parseColor("#1E293B"));

        urlInput = new EditText(this);
        urlInput.setHint("Ara veya URL yaz...");
        urlInput.setHintTextColor(Color.parseColor("#94A3B8"));
        urlInput.setTextColor(Color.WHITE);
        urlInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        urlInput.setSingleLine(true);
        urlInput.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        urlInput.setBackground(roundedBg("#0F172A", 20));
        LinearLayout.LayoutParams urlParams = new LinearLayout.LayoutParams(0, dp(40), 1f);
        urlParams.rightMargin = dp(6);
        urlInput.setLayoutParams(urlParams);
        urlInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                navigateToInput(urlInput.getText().toString());
                return true;
            }
            return false;
        });
        topBar.addView(urlInput);

        tabsButton = createTopBarButton("1");
        tabsButton.setOnClickListener(v -> showTabsDialog());
        topBar.addView(tabsButton);

        bookmarkButton = createTopBarButton("☆");
        bookmarkButton.setOnClickListener(v -> toggleCurrentBookmark());
        topBar.addView(bookmarkButton);

        menuButton = createTopBarButton("⋮");
        menuButton.setOnClickListener(this::showOverflowMenu);
        topBar.addView(menuButton);

        browserScreen.addView(topBar);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);
        browserScreen.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        contentArea = new FrameLayout(this);
        contentArea.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        webViewContainer = new FrameLayout(this);
        webViewContainer.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        buildHomeView();
        contentArea.addView(webViewContainer);
        contentArea.addView(homeView);
        browserScreen.addView(contentArea);

        translateBar = new LinearLayout(this);
        translateBar.setOrientation(LinearLayout.HORIZONTAL);
        translateBar.setGravity(Gravity.CENTER_VERTICAL);
        translateBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        translateBar.setBackgroundColor(Color.parseColor("#1E293B"));

        translateButton = new Button(this);
        translateButton.setText("Sayfayı Çevir");
        translateButton.setAllCaps(false);
        translateButton.setTextColor(Color.WHITE);
        translateButton.setBackground(roundedBg("#2563EB", 10));
        translateButton.setPadding(dp(16), dp(6), dp(16), dp(6));
        translateButton.setOnClickListener(v -> translateCurrentPage());
        translateBar.addView(translateButton);

        translateStatusText = new TextView(this);
        translateStatusText.setText("Model: " + getSelectedModelLabel());
        translateStatusText.setTextColor(Color.parseColor("#CBD5E1"));
        translateStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        statusParams.leftMargin = dp(12);
        translateStatusText.setLayoutParams(statusParams);
        translateBar.addView(translateStatusText);

        browserScreen.addView(translateBar);
    }

    private Button createTopBarButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setPadding(0, 0, 0, 0);
        btn.setBackground(roundedBg("#334155", 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(38), dp(38));
        lp.leftMargin = dp(4);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void buildHomeView() {
        homeView = new ScrollView(this);
        homeView.setBackgroundColor(Color.parseColor("#0F172A"));
        homeView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        homeContent.setPadding(dp(16), dp(24), dp(16), dp(24));

        TextView header = new TextView(this);
        header.setText("Hızlı Kısayollar");
        header.setTextColor(Color.WHITE);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.setTypeface(null, Typeface.BOLD);
        header.setPadding(0, 0, 0, dp(14));
        homeContent.addView(header);

        shortcutsGrid = new GridLayout(this);
        shortcutsGrid.setColumnCount(2);
        shortcutsGrid.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        homeContent.addView(shortcutsGrid);

        Button addShortcutBtn = new Button(this);
        addShortcutBtn.setText("+ Kısayol Ekle");
        addShortcutBtn.setAllCaps(false);
        addShortcutBtn.setTextColor(Color.WHITE);
        addShortcutBtn.setBackground(roundedBg("#334155", 12));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        addParams.topMargin = dp(16);
        addShortcutBtn.setLayoutParams(addParams);
        addShortcutBtn.setOnClickListener(v -> showAddShortcutDialog());
        homeContent.addView(addShortcutBtn);

        homeView.addView(homeContent);
        renderShortcuts();
    }

    private void renderShortcuts() {
        shortcutsGrid.removeAllViews();
        List<LinkItem> shortcuts = loadShortcuts();
        for (int i = 0; i < shortcuts.size(); i++) {
            final int index = i;
            final LinkItem item = shortcuts.get(i);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setPadding(dp(14), dp(16), dp(14), dp(16));
            tile.setBackground(roundedBg("#1E293B", 12));

            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0;
            gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(6), dp(6), dp(6), dp(6));
            tile.setLayoutParams(gp);

            TextView titleView = new TextView(this);
            titleView.setText(item.title);
            titleView.setTextColor(Color.WHITE);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            titleView.setTypeface(null, Typeface.BOLD);
            titleView.setMaxLines(1);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            tile.addView(titleView);

            TextView urlView = new TextView(this);
            urlView.setText(item.url.replace("https://", "").replace("http://", ""));
            urlView.setTextColor(Color.parseColor("#94A3B8"));
            urlView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            urlView.setMaxLines(1);
            urlView.setEllipsize(TextUtils.TruncateAt.END);
            urlView.setPadding(0, dp(4), 0, 0);
            tile.addView(urlView);

            tile.setOnClickListener(v -> openUrlInCurrentTab(item.url));
            tile.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Kısayolu Sil")
                        .setMessage(item.title + " kısayolu kaldırılsın mı?")
                        .setPositiveButton("Sil", (d, w) -> {
                            List<LinkItem> list = loadShortcuts();
                            if (index >= 0 && index < list.size()) {
                                list.remove(index);
                                saveLinkList(KEY_SHORTCUTS, list);
                                renderShortcuts();
                            }
                        })
                        .setNegativeButton("İptal", null)
                        .show();
                return true;
            });

            shortcutsGrid.addView(tile);
        }
    }

    private void showAddShortcutDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(12), dp(20), dp(4));

        final EditText titleInput = new EditText(this);
        titleInput.setHint("Başlık (ör. Haberler)");
        layout.addView(titleInput);

        final EditText linkInput = new EditText(this);
        linkInput.setHint("URL (ör. https://example.com)");
        layout.addView(linkInput);

        new AlertDialog.Builder(this)
                .setTitle("Kısayol Ekle")
                .setView(layout)
                .setPositiveButton("Ekle", (dialog, which) -> {
                    String t = titleInput.getText().toString().trim();
                    String u = normalizeUrl(linkInput.getText().toString().trim());
                    if (t.isEmpty() || u.isEmpty()) {
                        Toast.makeText(this, "Başlık ve URL boş olamaz.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    List<LinkItem> shortcuts = loadShortcuts();
                    shortcuts.add(new LinkItem(t, u));
                    saveLinkList(KEY_SHORTCUTS, shortcuts);
                    renderShortcuts();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showApiKeyScreen() {
        apiKeyScreen.setVisibility(View.VISIBLE);
        browserScreen.setVisibility(View.GONE);
    }

    private void showBrowserScreen() {
        apiKeyScreen.setVisibility(View.GONE);
        browserScreen.setVisibility(View.VISIBLE);
        if (tabs.isEmpty()) {
            createNewTab(true);
        }
        updateUiForCurrentTab();
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void createNewTab(boolean switchToNew) {
        TabItem tab = new TabItem();
        WebView wv = new WebView(this);
        wv.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        WebSettings settings = wv.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        wv.addJavascriptInterface(new DomBridge(tab), "AhmetDomBridge");

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                tab.url = url != null ? url : "";
                tab.title = view.getTitle() != null ? view.getTitle() : tab.url;
                if (getCurrentTab() == tab && !tab.showingHome) {
                    urlInput.setText(tab.url);
                    updateBookmarkIcon();
                    if (prefs.getBoolean(KEY_AUTO_TRANSLATE, false)) {
                        translateCurrentPage();
                    }
                }
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (getCurrentTab() == tab && !tab.showingHome) {
                    if (newProgress < 100) {
                        progressBar.setVisibility(View.VISIBLE);
                        progressBar.setProgress(newProgress);
                    } else {
                        progressBar.setVisibility(View.GONE);
                    }
                }
            }
        });

        tab.webView = wv;
        tabs.add(tab);
        webViewContainer.addView(wv);

        if (switchToNew || currentTabIndex == -1) {
            switchToTab(tabs.size() - 1);
        } else {
            updateTabsButton();
        }
    }

    private void switchToTab(int index) {
        if (index < 0 || index >= tabs.size()) {
            return;
        }
        currentTabIndex = index;
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).webView.setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        updateUiForCurrentTab();
    }

    private TabItem getCurrentTab() {
        if (currentTabIndex < 0 || currentTabIndex >= tabs.size()) {
            return null;
        }
        return tabs.get(currentTabIndex);
    }

    private void updateUiForCurrentTab() {
        updateTabsButton();
        TabItem tab = getCurrentTab();
        if (tab == null) {
            return;
        }
        if (tab.showingHome) {
            homeView.setVisibility(View.VISIBLE);
            webViewContainer.setVisibility(View.GONE);
            urlInput.setText("");
            progressBar.setVisibility(View.GONE);
        } else {
            homeView.setVisibility(View.GONE);
            webViewContainer.setVisibility(View.VISIBLE);
            urlInput.setText(tab.url);
        }
        updateBookmarkIcon();
        translateStatusText.setText("Model: " + getSelectedModelLabel());
    }

    private void updateTabsButton() {
        tabsButton.setText(String.valueOf(tabs.size()));
    }

    private void showTabsDialog() {
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < tabs.size(); i++) {
            TabItem t = tabs.get(i);
            String prefix = (i == currentTabIndex) ? "● " : "";
            String name = t.showingHome ? "Ana Sayfa" : (TextUtils.isEmpty(t.title) ? t.url : t.title);
            labels.add(prefix + (i + 1) + ". " + name);
        }

        new AlertDialog.Builder(this)
                .setTitle("Sekmeler (" + tabs.size() + ")")
                .setItems(labels.toArray(new String[0]), (d, which) -> switchToTab(which))
                .setPositiveButton("+ Yeni Sekme", (d, w) -> createNewTab(true))
                .setNeutralButton("Sekmeyi Kapat", (d, w) -> {
                    if (tabs.size() <= 1) {
                        TabItem only = getCurrentTab();
                        if (only != null) {
                            only.showingHome = true;
                            only.url = "";
                            only.title = "Yeni Sekme";
                            only.webView.loadUrl("about:blank");
                            updateUiForCurrentTab();
                        }
                    } else if (currentTabIndex >= 0 && currentTabIndex < tabs.size()) {
                        TabItem removed = tabs.remove(currentTabIndex);
                        webViewContainer.removeView(removed.webView);
                        removed.webView.destroy();
                        if (currentTabIndex >= tabs.size()) {
                            currentTabIndex = tabs.size() - 1;
                        }
                        switchToTab(currentTabIndex);
                    }
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    private void navigateToInput(String rawInput) {
        String trimmed = rawInput != null ? rawInput.trim() : "";
        if (trimmed.isEmpty()) {
            return;
        }
        String targetUrl;
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            targetUrl = trimmed;
        } else if (trimmed.contains(".") && !trimmed.contains(" ")) {
            targetUrl = "https://" + trimmed;
        } else {
            try {
                targetUrl = "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8");
            } catch (Exception e) {
                targetUrl = "https://www.google.com";
            }
        }
        openUrlInCurrentTab(targetUrl);
    }

    private void openUrlInCurrentTab(String url) {
        TabItem tab = getCurrentTab();
        if (tab == null) {
            createNewTab(true);
            tab = getCurrentTab();
        }
        tab.showingHome = false;
        tab.url = url;
        updateUiForCurrentTab();
        tab.webView.loadUrl(url);
    }

    private void showOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "Yeni Sekme");
        popup.getMenu().add(0, 2, 1, "Yer İşaretleri");
        popup.getMenu().add(0, 3, 2, "Yer İmlerini Sıfırla");

        boolean autoTranslate = prefs.getBoolean(KEY_AUTO_TRANSLATE, false);
        popup.getMenu().add(0, 4, 3, "Otomatik Çeviri: " + (autoTranslate ? "Açık" : "Kapalı"));
        popup.getMenu().add(0, 5, 4, "Gemini Modeli (" + getSelectedModelLabel() + ")");
        popup.getMenu().add(0, 6, 5, "GMNI_API_KEY Ayarları");

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    createNewTab(true);
                    return true;
                case 2:
                    showBookmarksDialog();
                    return true;
                case 3:
                    resetBookmarksAndShortcuts();
                    return true;
                case 4:
                    boolean next = !prefs.getBoolean(KEY_AUTO_TRANSLATE, false);
                    prefs.edit().putBoolean(KEY_AUTO_TRANSLATE, next).apply();
                    Toast.makeText(this, "Otomatik Çeviri: " + (next ? "Açık" : "Kapalı"), Toast.LENGTH_SHORT).show();
                    return true;
                case 5:
                    showModelSelectionDialog();
                    return true;
                case 6:
                    showApiKeySettingsDialog();
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    private void toggleCurrentBookmark() {
        TabItem tab = getCurrentTab();
        if (tab == null || tab.showingHome || TextUtils.isEmpty(tab.url)) {
            Toast.makeText(this, "Yer imine eklenecek açık bir sayfa yok.", Toast.LENGTH_SHORT).show();
            return;
        }
        List<LinkItem> bookmarks = loadBookmarks();
        int existingIndex = -1;
        for (int i = 0; i < bookmarks.size(); i++) {
            if (tab.url.equals(bookmarks.get(i).url)) {
                existingIndex = i;
                break;
            }
        }
        if (existingIndex >= 0) {
            bookmarks.remove(existingIndex);
            Toast.makeText(this, "Yer imlerinden kaldırıldı.", Toast.LENGTH_SHORT).show();
        } else {
            String title = TextUtils.isEmpty(tab.title) ? tab.url : tab.title;
            bookmarks.add(new LinkItem(title, tab.url));
            Toast.makeText(this, "Yer imlerine eklendi.", Toast.LENGTH_SHORT).show();
        }
        saveLinkList(KEY_BOOKMARKS, bookmarks);
        updateBookmarkIcon();
    }

    private void updateBookmarkIcon() {
        TabItem tab = getCurrentTab();
        if (tab == null || tab.showingHome || TextUtils.isEmpty(tab.url)) {
            bookmarkButton.setText("☆");
            return;
        }
        List<LinkItem> bookmarks = loadBookmarks();
        boolean saved = false;
        for (LinkItem item : bookmarks) {
            if (tab.url.equals(item.url)) {
                saved = true;
                break;
            }
        }
        bookmarkButton.setText(saved ? "★" : "☆");
    }

    private void showBookmarksDialog() {
        final List<LinkItem> bookmarks = loadBookmarks();
        if (bookmarks.isEmpty()) {
            Toast.makeText(this, "Kayıtlı yer işareti yok.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] titles = new String[bookmarks.size()];
        for (int i = 0; i < bookmarks.size(); i++) {
            titles[i] = bookmarks.get(i).title + "\n" + bookmarks.get(i).url;
        }
        new AlertDialog.Builder(this)
                .setTitle("Yer İşaretleri")
                .setItems(titles, (d, which) -> openUrlInCurrentTab(bookmarks.get(which).url))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private void resetBookmarksAndShortcuts() {
        new AlertDialog.Builder(this)
                .setTitle("Yer İmlerini Sıfırla")
                .setMessage("Tüm yer işaretleri temizlensin ve kısayollar varsayılana döndürülsün mü?")
                .setPositiveButton("Sıfırla", (d, w) -> {
                    prefs.edit()
                            .remove(KEY_BOOKMARKS)
                            .remove(KEY_SHORTCUTS)
                            .apply();
                    renderShortcuts();
                    updateBookmarkIcon();
                    Toast.makeText(this, "Yer imleri sıfırlandı.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showModelSelectionDialog() {
        final List<String> options = GeminiTranslator.getAvailableOptions();
        String[] labels = new String[options.size()];
        String current = prefs.getString(KEY_MODEL, GeminiTranslator.AUTO_MODE);
        int checkedItem = 0;

        for (int i = 0; i < options.size(); i++) {
            String opt = options.get(i);
            labels[i] = GeminiTranslator.AUTO_MODE.equals(opt) ? "Auto Mode (Otomatik Sıralı)" : opt;
            if (opt.equals(current)) {
                checkedItem = i;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Gemini Modeli")
                .setSingleChoiceItems(labels, checkedItem, (dialog, which) -> {
                    String selected = options.get(which);
                    prefs.edit().putString(KEY_MODEL, selected).apply();
                    translateStatusText.setText("Model: " + getSelectedModelLabel());
                    dialog.dismiss();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showApiKeySettingsDialog() {
        final EditText input = new EditText(this);
        input.setHint("GMNI_API_KEY");
        input.setSingleLine(true);
        input.setText(prefs.getString(KEY_API_KEY, ""));

        new AlertDialog.Builder(this)
                .setTitle("GMNI_API_KEY Ayarları")
                .setView(input)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String newKey = input.getText().toString().trim();
                    if (newKey.isEmpty()) {
                        Toast.makeText(this, "API anahtarı boş bırakılamaz.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit().putString(KEY_API_KEY, newKey).apply();
                    Toast.makeText(this, "GMNI_API_KEY güncellendi.", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Giriş Ekranını Aç", (d, w) -> showApiKeyScreen())
                .setNegativeButton("İptal", null)
                .show();
    }

    private String getSelectedModelLabel() {
        String model = prefs.getString(KEY_MODEL, GeminiTranslator.AUTO_MODE);
        return GeminiTranslator.AUTO_MODE.equals(model) ? "Auto Mode" : model;
    }

    private void translateCurrentPage() {
        TabItem tab = getCurrentTab();
        if (tab == null || tab.showingHome) {
            Toast.makeText(this, "Çevirmek için önce bir web sayfası açın.", Toast.LENGTH_SHORT).show();
            return;
        }
        String apiKey = prefs.getString(KEY_API_KEY, "");
        if (TextUtils.isEmpty(apiKey)) {
            showApiKeyScreen();
            return;
        }
        if (isTranslating) {
            return;
        }

        isTranslating = true;
        translateButton.setEnabled(false);
        translateStatusText.setText("DOM metinleri toplanıyor...");

        String collectJs = "(function(){"
                + "var nodes=[];"
                + "var texts=[];"
                + "var skip={SCRIPT:1,STYLE:1,NOSCRIPT:1,TEXTAREA:1,INPUT:1,CODE:1,PRE:1};"
                + "var w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null,false);"
                + "var n;"
                + "while(n=w.nextNode()){"
                + "  var p=n.parentElement;"
                + "  if(!p||skip[p.tagName])continue;"
                + "  var t=n.nodeValue;"
                + "  if(!t||!t.trim()||t.trim().length<2)continue;"
                + "  nodes.push(n);"
                + "  texts.push(t);"
                + "  if(nodes.length>=150)break;"
                + "}"
                + "window.__ahmetDomNodes=nodes;"
                + "AhmetDomBridge.onDomCollected(JSON.stringify(texts));"
                + "})();";

        tab.webView.evaluateJavascript(collectJs, null);
    }

    private class DomBridge {
        private final TabItem tab;

        DomBridge(TabItem tab) {
            this.tab = tab;
        }

        @JavascriptInterface
        public void onDomCollected(final String jsonTexts) {
            runOnUiThread(() -> {
                List<String> texts = new ArrayList<>();
                try {
                    JSONArray arr = new JSONArray(jsonTexts);
                    for (int i = 0; i < arr.length(); i++) {
                        texts.add(arr.optString(i, ""));
                    }
                } catch (Exception e) {
                    finishTranslation("DOM verisi okunamadı.");
                    return;
                }

                if (texts.isEmpty()) {
                    finishTranslation("Çevrilecek metin bulunamadı.");
                    return;
                }

                String apiKey = prefs.getString(KEY_API_KEY, "");
                String selectedModel = prefs.getString(KEY_MODEL, GeminiTranslator.AUTO_MODE);
                translateStatusText.setText("Çevriliyor (" + getSelectedModelLabel() + ")...");

                GeminiTranslator.translateNodesAsync(
                        apiKey,
                        selectedModel,
                        tab.title,
                        tab.url,
                        texts,
                        new GeminiTranslator.TranslationCallback() {
                            @Override
                            public void onSuccess(List<String> translatedTexts, String usedModel) {
                                JSONArray out = new JSONArray();
                                for (String s : translatedTexts) {
                                    out.put(s != null ? s : "");
                                }
                                String escaped = JSONObject.quote(out.toString());
                                String applyJs = "(function(){"
                                        + "var nodes=window.__ahmetDomNodes||[];"
                                        + "var arr=JSON.parse(" + escaped + ");"
                                        + "for(var i=0;i<nodes.length&&i<arr.length;i++){"
                                        + "  nodes[i].nodeValue=arr[i];"
                                        + "}"
                                        + "})();";
                                tab.webView.evaluateJavascript(applyJs, null);
                                finishTranslation("Çevrildi (" + usedModel + ")");
                            }

                            @Override
                            public void onError(String errorMessage) {
                                finishTranslation("Hata: " + errorMessage);
                            }
                        });
            });
        }
    }

    private void finishTranslation(String statusMessage) {
        isTranslating = false;
        translateButton.setEnabled(true);
        translateStatusText.setText(statusMessage);
    }

    private List<LinkItem> loadShortcuts() {
        String json = prefs.getString(KEY_SHORTCUTS, "");
        if (TextUtils.isEmpty(json)) {
            List<LinkItem> defaults = new ArrayList<>();
            defaults.add(new LinkItem("Google AI Studio", "https://aistudio.google.com"));
            defaults.add(new LinkItem("YouTube", "https://www.youtube.com"));
            defaults.add(new LinkItem("Google", "https://www.google.com"));
            defaults.add(new LinkItem("Instagram", "https://www.instagram.com"));
            return defaults;
        }
        return parseLinkList(json);
    }

    private List<LinkItem> loadBookmarks() {
        return parseLinkList(prefs.getString(KEY_BOOKMARKS, ""));
    }

    private List<LinkItem> parseLinkList(String json) {
        List<LinkItem> list = new ArrayList<>();
        if (TextUtils.isEmpty(json)) {
            return list;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                list.add(new LinkItem(obj.optString("title", ""), obj.optString("url", "")));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private void saveLinkList(String key, List<LinkItem> list) {
        JSONArray arr = new JSONArray();
        try {
            for (LinkItem item : list) {
                JSONObject obj = new JSONObject();
                obj.put("title", item.title);
                obj.put("url", item.url);
                arr.put(obj);
            }
        } catch (Exception ignored) {
        }
        prefs.edit().putString(key, arr.toString()).apply();
    }

    private String normalizeUrl(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "";
        }
        if (raw.startsWith("http://") || raw.startsWith("https://")) {
            return raw;
        }
        return "https://" + raw;
    }

    private GradientDrawable roundedBg(String hexColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(hexColor));
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics());
    }

    @Override
    public void onBackPressed() {
        if (apiKeyScreen.getVisibility() == View.VISIBLE) {
            super.onBackPressed();
            return;
        }
        TabItem tab = getCurrentTab();
        if (tab != null && !tab.showingHome) {
            if (tab.webView.canGoBack()) {
                tab.webView.goBack();
            } else {
                tab.showingHome = true;
                tab.url = "";
                tab.title = "Yeni Sekme";
                updateUiForCurrentTab();
            }
            return;
        }
        super.onBackPressed();
    }
              }

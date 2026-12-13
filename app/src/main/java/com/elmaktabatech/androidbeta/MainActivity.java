package com.elmaktabatech.androidbeta;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String STORE_URL = "https://elmaktabatech.com/";
    private static final String ACCOUNT_URL = STORE_URL + "my-account/";
    private static final String CONTACT_URL = STORE_URL + "our-contacts/";
    private static final String OFFERS_URL = STORE_URL + "product-category/عرض-اليوم/";
    private static final String SAVED_PREFS = "elmaktaba_app";
    private static final String SAVED_KEY = "saved_pages";

    private static final int BLACK = Color.rgb(9, 9, 9);
    private static final int SURFACE = Color.rgb(24, 24, 24);
    private static final int SURFACE_LIGHT = Color.rgb(34, 34, 34);
    private static final int GOLD = Color.rgb(245, 197, 24);
    private static final int WHITE = Color.WHITE;
    private static final int MUTED = Color.rgb(176, 176, 176);

    private FrameLayout contentFrame;
    private View homeView;
    private View savedView;
    private LinearLayout webPanel;
    private FrameLayout webFrame;
    private WebView webView;
    private ProgressBar progressBar;
    private View errorPanel;
    private TextView pageTitle;
    private TextView savePageButton;
    private LinearLayout bottomNav;
    private String activeTab = "home";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BLACK);
        getWindow().setNavigationBarColor(BLACK);
        getWindow().getDecorView().setSystemUiVisibility(0);
        CookieManager.getInstance().setAcceptCookie(true);

        LinearLayout appRoot = new LinearLayout(this);
        appRoot.setOrientation(LinearLayout.VERTICAL);
        appRoot.setBackgroundColor(BLACK);
        appRoot.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(appRoot);

        contentFrame = new FrameLayout(this);
        appRoot.addView(contentFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        createWebPanel();
        homeView = createHomeView();
        savedView = createSavedView();

        contentFrame.addView(homeView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        contentFrame.addView(webPanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        contentFrame.addView(savedView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));

        bottomNav = createBottomNavigation();
        appRoot.addView(bottomNav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(68)
        ));

        showHome();
        configureWebView();

        if (savedInstanceState != null && webView.restoreState(savedInstanceState) != null) {
            // Keep the browser state if Android recreated the activity.
        }
    }

    private View createHomeView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BLACK);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(18), dp(18), dp(24));
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(page);

        // Brand header with the supplied official logo asset.
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.elmaktaba_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(logo, new LinearLayout.LayoutParams(dp(66), dp(66)));

        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        brandText.setPadding(dp(12), 0, 0, 0);
        TextView brand = text("المكتبة تك", 22, WHITE, true);
        TextView tagline = text("كل ما تحتاجه في عالم التكنولوجيا", 12, MUTED, false);
        brandText.addView(brand);
        brandText.addView(tagline);
        header.addView(brandText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView beta = text("BETA", 10, GOLD, true);
        beta.setGravity(Gravity.CENTER);
        beta.setPadding(dp(10), dp(6), dp(10), dp(6));
        beta.setBackground(roundRect(SURFACE_LIGHT, GOLD, 1, 20));
        header.addView(beta);
        page.addView(header);

        addSpace(page, 18);

        // Native search field; submits to the store's product search.
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setHint("بتدور على منتج معين؟");
        search.setPadding(dp(14), 0, dp(14), 0);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setBackground(roundRect(SURFACE, Color.rgb(55, 55, 55), 1, 14));
        searchRow.addView(search, new LinearLayout.LayoutParams(
                0, dp(50), 1f
        ));
        TextView searchButton = actionText("بحث", GOLD, BLACK);
        LinearLayout.LayoutParams searchButtonParams = new LinearLayout.LayoutParams(
                dp(70), dp(50)
        );
        searchButtonParams.rightMargin = dp(8);
        searchRow.addView(searchButton, searchButtonParams);

        Runnable doSearch = () -> {
            String query = search.getText() == null ? "" : search.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "اكتب اسم المنتج الأول", Toast.LENGTH_SHORT).show();
                return;
            }
            String url = STORE_URL + "?s=" + Uri.encode(query) + "&post_type=product";
            openInWebView(url, "shop");
        };
        searchButton.setOnClickListener(v -> doSearch.run());
        search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                doSearch.run();
                return true;
            }
            return false;
        });
        page.addView(searchRow);

        addSpace(page, 18);

        // Branded native hero area — separate from the website's homepage.
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        hero.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(38, 34, 20), Color.rgb(17, 17, 17), Color.rgb(12, 12, 12)}
        ));
        GradientDrawable heroBg = (GradientDrawable) hero.getBackground();
        heroBg.setCornerRadius(dp(20));
        heroBg.setStroke(dp(1), Color.rgb(112, 88, 15));

        TextView eyebrow = text("تجربة المكتبة تك على الموبايل", 11, GOLD, true);
        hero.addView(eyebrow);
        addSpace(hero, 10);

        TextView headline = text("كل التكنولوجيا اللي بتحبها\nفي مكان واحد", 24, WHITE, true);
        headline.setLineSpacing(dp(2), 1f);
        hero.addView(headline);

        addSpace(hero, 8);
        TextView heroSub = text("ساعات ذكية، سماعات، شواحن وإكسسوارات بضمان ودعم فني", 13, MUTED, false);
        heroSub.setLineSpacing(dp(3), 1f);
        hero.addView(heroSub);

        addSpace(hero, 18);
        TextView shopNow = actionText("ابدأ التسوق  ←", GOLD, BLACK);
        shopNow.setGravity(Gravity.CENTER);
        shopNow.setPadding(dp(18), dp(12), dp(18), dp(12));
        shopNow.setBackground(roundRect(GOLD, GOLD, 0, 12));
        shopNow.setOnClickListener(v -> openInWebView(STORE_URL, "shop"));
        hero.addView(shopNow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        page.addView(hero);

        addSpace(page, 16);

        // Trust points visible on the existing store homepage.
        LinearLayout promises = new LinearLayout(this);
        promises.setOrientation(LinearLayout.HORIZONTAL);
        promises.setGravity(Gravity.CENTER);
        promises.addView(promiseChip("✓", "ضمان"), weighted(1));
        promises.addView(promiseChip("◉", "دعم فني"), weighted(1));
        promises.addView(promiseChip("⌖", "مصر كلها"), weighted(1));
        page.addView(promises);

        addSpace(page, 22);
        page.addView(sectionTitle("تسوق حسب القسم", "اختار اللي بتدور عليه"));

        addSpace(page, 10);
        addCategoryRow(page,
                categoryCard("الساعات الذكية", "⌚", STORE_URL + "product-category/smartwatches/"),
                categoryCard("الإيربود", "🎧", STORE_URL + "product-category/airpod/")
        );
        addCategoryRow(page,
                categoryCard("الباور بنك", "🔋", STORE_URL + "product-category/powerbank/"),
                categoryCard("الهيدفون والسماعات", "🎵", STORE_URL + "product-category/headphones-and-headphones/")
        );
        addCategoryRow(page,
                categoryCard("الكابلات والشواحن", "🔌", STORE_URL + "product-category/cables-and-chargers/"),
                categoryCard("إكسسوارات السيارات", "🚗", STORE_URL + "product-category/automotive-accessories/")
        );
        addCategoryRow(page,
                categoryCard("الصبات", "🔊", STORE_URL + "product-category/sabat/"),
                categoryCard("إكسسوارات التصوير", "📷", STORE_URL + "product-category/photography-accessories/")
        );

        addSpace(page, 20);

        // Offers shortcut is an app-designed card, while offers remain sourced from the live store.
        LinearLayout offers = infoCard("عروض المكتبة تك", "شوف العروض المتاحة حاليًا على المتجر", "شوف العروض");
        offers.setOnClickListener(v -> openInWebView(OFFERS_URL, "shop"));
        page.addView(offers);

        addSpace(page, 12);

        // App-only local saved-pages feature.
        LinearLayout saved = infoCard("احفظ المنتجات اللي مهتم بيها",
                "من أي صفحة منتج اضغط ♡ حفظ، وهتلاقيها هنا في المحفوظات حتى ترجع لها بسهولة.",
                "افتح المحفوظات");
        saved.setOnClickListener(v -> showSaved());
        page.addView(saved);

        addSpace(page, 12);

        LinearLayout contact = infoCard("محتاج مساعدة؟",
                "فريق المكتبة تك موجود للرد على استفساراتك.",
                "تواصل معنا");
        contact.setOnClickListener(v -> openInWebView(CONTACT_URL, "shop"));
        page.addView(contact);

        addSpace(page, 18);
        TextView footer = text("المكتبة تك  •  كل ما تحتاجه في عالم التكنولوجيا", 11, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        page.addView(footer);

        return scroll;
    }

    private void createWebPanel() {
        webPanel = new LinearLayout(this);
        webPanel.setOrientation(LinearLayout.VERTICAL);
        webPanel.setBackgroundColor(BLACK);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(12), 0, dp(12), 0);
        toolbar.setBackgroundColor(Color.rgb(18, 18, 18));

        TextView back = text("‹", 32, WHITE, true);
        back.setGravity(Gravity.CENTER);
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(42), dp(52)));
        back.setOnClickListener(v -> {
            if (webView != null && webView.canGoBack()) webView.goBack();
            else showHome();
        });

        pageTitle = text("المتجر", 15, WHITE, true);
        toolbar.addView(pageTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f
        ));
        pageTitle.setGravity(Gravity.CENTER_VERTICAL);

        savePageButton = actionText("♡ حفظ", GOLD, WHITE);
        savePageButton.setGravity(Gravity.CENTER);
        savePageButton.setPadding(dp(12), dp(8), dp(12), dp(8));
        savePageButton.setBackground(roundRect(SURFACE_LIGHT, Color.rgb(80, 67, 25), 1, 12));
        savePageButton.setOnClickListener(v -> saveCurrentPage());
        toolbar.addView(savePageButton);
        webPanel.addView(toolbar);

        webFrame = new FrameLayout(this);
        webPanel.addView(webFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        webView = new WebView(this);
        webFrame.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(
                android.content.res.ColorStateList.valueOf(GOLD)
        );
        webFrame.addView(progressBar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3), Gravity.TOP
        ));
        progressBar.bringToFront();

        createErrorPanel();
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        webView.setBackgroundColor(WHITE);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleNavigation(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleNavigation(Uri.parse(url));
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setProgress(8);
                errorPanel.setVisibility(View.GONE);
                pageTitle.setText("جاري التحميل...");
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
                String title = view.getTitle();
                pageTitle.setText(title == null || title.trim().isEmpty() ? "المتجر" : title);
                savePageButton.setText(isCurrentPageSaved() ? "♥ محفوظ" : "♡ حفظ");
            }

            @Override
            public void onReceivedError(
                    WebView view, WebResourceRequest request, WebResourceError error
            ) {
                if (request.isForMainFrame()) showError();
            }

            @Override
            public void onReceivedSslError(
                    WebView view, SslErrorHandler handler, SslError error
            ) {
                handler.cancel();
                showError();
            }

            @Override
            public boolean onRenderProcessGone(
                    WebView view, android.webkit.RenderProcessGoneDetail detail
            ) {
                if (webFrame != null) webFrame.removeView(view);
                view.destroy();
                webView = new WebView(MainActivity.this);
                webFrame.addView(webView, 0, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ));
                configureWebView();
                showError();
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }
        });
    }

    private boolean handleNavigation(Uri uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();

        if ("https".equals(scheme) || "http".equals(scheme)) {
            if ("elmaktabatech.com".equals(host) || "www.elmaktabatech.com".equals(host)) {
                return false;
            }
            openExternal(uri);
            return true;
        }
        if ("about".equals(scheme)) return false;
        openExternal(uri);
        return true;
    }

    private void openExternal(Uri uri) {
        try {
            Intent intent;
            if ("intent".equals(uri.getScheme())) {
                intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                if (intent.resolveActivity(getPackageManager()) == null) {
                    String fallback = intent.getStringExtra("browser_fallback_url");
                    if (fallback != null) {
                        intent = new Intent(Intent.ACTION_VIEW, Uri.parse(fallback));
                    }
                }
            } else {
                intent = new Intent(Intent.ACTION_VIEW, uri);
            }

            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                Toast.makeText(this, "لا يوجد تطبيق مناسب لفتح الرابط", Toast.LENGTH_SHORT).show();
            }
        } catch (ActivityNotFoundException | java.net.URISyntaxException | SecurityException e) {
            Toast.makeText(this, "تعذر فتح الرابط الخارجي", Toast.LENGTH_SHORT).show();
        }
    }

    private View createSavedView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BLACK);
        scroll.setFillViewport(true);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(22), dp(18), dp(24));
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(page);

        TextView title = text("المحفوظات", 24, WHITE, true);
        page.addView(title);
        addSpace(page, 6);
        page.addView(text("الصفحات والمنتجات اللي حفظتها من داخل التطبيق", 13, MUTED, false));
        addSpace(page, 18);

        JSONArray saved = readSavedPages();
        if (saved.length() == 0) {
            LinearLayout empty = infoCard("لسه مفيش صفحات محفوظة",
                    "افتح أي منتج من المتجر واضغط زر ♡ حفظ في الشريط العلوي، وهتلاقيه هنا.",
                    "ابدأ التسوق");
            empty.setOnClickListener(v -> openInWebView(STORE_URL, "shop"));
            page.addView(empty);
        } else {
            for (int i = saved.length() - 1; i >= 0; i--) {
                JSONObject item = saved.optJSONObject(i);
                if (item == null) continue;
                final String url = item.optString("url", "");
                final String itemTitle = item.optString("title", "صفحة محفوظة");
                page.addView(savedItemCard(itemTitle, url));
                addSpace(page, 10);
            }
        }

        TextView note = text("المحفوظات مخزنة على الموبايل ده فقط، ومش بتظهر على الموقع أو على أجهزة تانية.", 11, MUTED, false);
        note.setLineSpacing(dp(2), 1f);
        page.addView(note);
        return scroll;
    }

    private View savedItemCard(String title, String url) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(roundRect(SURFACE, Color.rgb(48, 48, 48), 1, 14));

        TextView name = text(title, 15, WHITE, true);
        name.setMaxLines(2);
        card.addView(name);

        TextView address = text(url, 10, MUTED, false);
        address.setMaxLines(1);
        card.addView(address);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView open = actionText("افتح الصفحة", BLACK, GOLD);
        open.setGravity(Gravity.CENTER);
        open.setPadding(dp(14), dp(9), dp(14), dp(9));
        open.setBackground(roundRect(GOLD, GOLD, 0, 10));
        open.setOnClickListener(v -> openInWebView(url, "shop"));
        TextView remove = actionText("حذف", WHITE, SURFACE_LIGHT);
        remove.setGravity(Gravity.CENTER);
        remove.setPadding(dp(14), dp(9), dp(14), dp(9));
        remove.setBackground(roundRect(SURFACE_LIGHT, SURFACE_LIGHT, 0, 10));
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        removeParams.rightMargin = dp(8);
        remove.setOnClickListener(v -> {
            removeSavedPage(url);
            showSaved();
        });
        actions.addView(open);
        actions.addView(remove, removeParams);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        actionParams.topMargin = dp(12);
        card.addView(actions, actionParams);
        return card;
    }

    private void createErrorPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(28), dp(28), dp(28), dp(28));
        panel.setBackgroundColor(WHITE);

        TextView message = text("تعذر تحميل الصفحة. تأكد من اتصال الإنترنت وحاول مرة أخرى.", 16, Color.rgb(35, 35, 35), false);
        message.setGravity(Gravity.CENTER);
        message.setTextDirection(View.TEXT_DIRECTION_RTL);
        panel.addView(message);

        Button retry = new Button(this);
        retry.setText("إعادة المحاولة");
        retry.setTextColor(BLACK);
        retry.setOnClickListener(v -> {
            if (webView != null) {
                errorPanel.setVisibility(View.GONE);
                webView.reload();
            }
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        buttonParams.topMargin = dp(16);
        panel.addView(retry, buttonParams);

        errorPanel = panel;
        errorPanel.setVisibility(View.GONE);
        webFrame.addView(errorPanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }

    private void showError() {
        if (progressBar != null) progressBar.setVisibility(View.GONE);
        if (errorPanel != null) errorPanel.setVisibility(View.VISIBLE);
    }

    private LinearLayout createBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(4), dp(5), dp(4), dp(5));
        nav.setBackgroundColor(Color.rgb(17, 17, 17));

        addNavItem(nav, "home", "⌂", "الرئيسية", () -> showHome());
        addNavItem(nav, "shop", "▦", "تسوق", () -> openInWebView(STORE_URL, "shop"));
        addNavItem(nav, "saved", "♡", "المحفوظات", () -> showSaved());
        addNavItem(nav, "account", "◉", "حسابي", () -> openInWebView(ACCOUNT_URL, "account"));
        return nav;
    }

    private void addNavItem(LinearLayout nav, String key, String icon, String label, Runnable action) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(3), dp(4), dp(3), dp(4));
        TextView iconView = text(icon, 20, MUTED, true);
        iconView.setGravity(Gravity.CENTER);
        TextView labelView = text(label, 10, MUTED, false);
        labelView.setGravity(Gravity.CENTER);
        item.addView(iconView);
        item.addView(labelView);
        item.setTag(key);
        item.setOnClickListener(v -> action.run());
        nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }

    private void updateBottomNavigation(String selected) {
        if (bottomNav == null) return;
        for (int i = 0; i < bottomNav.getChildCount(); i++) {
            View child = bottomNav.getChildAt(i);
            boolean active = selected.equals(child.getTag());
            child.setBackground(roundRect(active ? Color.rgb(49, 41, 17) : Color.TRANSPARENT,
                    Color.TRANSPARENT, 0, 12));
            if (child instanceof LinearLayout) {
                LinearLayout item = (LinearLayout) child;
                for (int j = 0; j < item.getChildCount(); j++) {
                    TextView text = (TextView) item.getChildAt(j);
                    text.setTextColor(active ? GOLD : MUTED);
                }
            }
        }
    }

    private void showHome() {
        activeTab = "home";
        homeView.setVisibility(View.VISIBLE);
        webPanel.setVisibility(View.GONE);
        savedView.setVisibility(View.GONE);
        updateBottomNavigation(activeTab);
    }

    private void showSaved() {
        activeTab = "saved";
        View newSaved = createSavedView();
        contentFrame.removeView(savedView);
        savedView = newSaved;
        contentFrame.addView(savedView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        homeView.setVisibility(View.GONE);
        webPanel.setVisibility(View.GONE);
        savedView.setVisibility(View.VISIBLE);
        updateBottomNavigation(activeTab);
    }

    private void openInWebView(String url, String tab) {
        activeTab = tab;
        homeView.setVisibility(View.GONE);
        savedView.setVisibility(View.GONE);
        webPanel.setVisibility(View.VISIBLE);
        updateBottomNavigation(tab);
        if (webView == null) {
            Toast.makeText(this, "تعذر فتح المتجر. حاول مرة أخرى.", Toast.LENGTH_SHORT).show();
            return;
        }
        String current = webView.getUrl();
        if (current == null || !current.equals(url)) {
            webView.loadUrl(url);
        }
    }

    private void saveCurrentPage() {
        if (webView == null || webView.getUrl() == null) {
            Toast.makeText(this, "مفيش صفحة مفتوحة للحفظ", Toast.LENGTH_SHORT).show();
            return;
        }
        String url = webView.getUrl();
        String title = webView.getTitle();
        if (title == null || title.trim().isEmpty()) title = "صفحة من المكتبة تك";

        JSONArray saved = readSavedPages();
        for (int i = 0; i < saved.length(); i++) {
            JSONObject item = saved.optJSONObject(i);
            if (item != null && url.equals(item.optString("url"))) {
                Toast.makeText(this, "الصفحة محفوظة بالفعل", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        try {
            JSONObject item = new JSONObject();
            item.put("url", url);
            item.put("title", title);
            saved.put(item);
            getSharedPreferences(SAVED_PREFS, MODE_PRIVATE).edit()
                    .putString(SAVED_KEY, saved.toString()).apply();
            savePageButton.setText("♥ محفوظ");
            Toast.makeText(this, "اتحفظت في المحفوظات على موبايلك", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "حصلت مشكلة أثناء الحفظ", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isCurrentPageSaved() {
        if (webView == null || webView.getUrl() == null) return false;
        String currentUrl = webView.getUrl();
        JSONArray saved = readSavedPages();
        for (int i = 0; i < saved.length(); i++) {
            JSONObject item = saved.optJSONObject(i);
            if (item != null && currentUrl.equals(item.optString("url"))) return true;
        }
        return false;
    }

    private JSONArray readSavedPages() {
        String raw = getSharedPreferences(SAVED_PREFS, MODE_PRIVATE).getString(SAVED_KEY, "[]");
        try {
            return new JSONArray(raw);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void removeSavedPage(String url) {
        JSONArray old = readSavedPages();
        JSONArray updated = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !url.equals(item.optString("url"))) updated.put(item);
        }
        getSharedPreferences(SAVED_PREFS, MODE_PRIVATE).edit()
                .putString(SAVED_KEY, updated.toString()).apply();
        Toast.makeText(this, "اتحذفت من المحفوظات", Toast.LENGTH_SHORT).show();
    }

    private LinearLayout categoryCard(String label, String emoji, String url) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(10), dp(13), dp(10), dp(13));
        card.setBackground(roundRect(SURFACE, Color.rgb(48, 48, 48), 1, 14));
        TextView icon = text(emoji, 25, GOLD, true);
        icon.setGravity(Gravity.CENTER);
        card.addView(icon);
        addSpace(card, 5);
        TextView title = text(label, 12, WHITE, true);
        title.setGravity(Gravity.CENTER);
        card.addView(title);
        card.setOnClickListener(v -> openInWebView(url, "shop"));
        return card;
    }

    private void addCategoryRow(LinearLayout parent, LinearLayout first, LinearLayout second) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(first, new LinearLayout.LayoutParams(0, dp(104), 1f));
        LinearLayout.LayoutParams secondParams = new LinearLayout.LayoutParams(0, dp(104), 1f);
        secondParams.rightMargin = dp(10);
        row.addView(second, secondParams);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(10);
        parent.addView(row, rowParams);
    }

    private LinearLayout promiseChip(String icon, String label) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(4), dp(9), dp(4), dp(9));
        chip.setBackground(roundRect(SURFACE, Color.rgb(46, 46, 46), 1, 12));
        TextView iconText = text(icon, 16, GOLD, true);
        iconText.setGravity(Gravity.CENTER);
        TextView labelText = text(label, 10, WHITE, false);
        labelText.setGravity(Gravity.CENTER);
        chip.addView(iconText);
        chip.addView(labelText);
        return chip;
    }

    private LinearLayout infoCard(String title, String description, String action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(roundRect(SURFACE, Color.rgb(48, 48, 48), 1, 14));

        TextView titleView = text(title, 16, WHITE, true);
        card.addView(titleView);
        addSpace(card, 5);
        TextView descView = text(description, 12, MUTED, false);
        descView.setLineSpacing(dp(2), 1f);
        card.addView(descView);
        addSpace(card, 10);
        TextView actionView = text(action + "  ←", 12, GOLD, true);
        card.addView(actionView);
        return card;
    }

    private LinearLayout sectionTitle(String title, String subtitle) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.addView(text(title, 18, WHITE, true));
        addSpace(block, 3);
        block.addView(text(subtitle, 11, MUTED, false));
        return block;
    }

    private TextView actionText(String value, int color, int backgroundColor) {
        TextView view = text(value, 13, color, true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(roundRect(backgroundColor, backgroundColor, 0, 10));
        return view;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        return view;
    }

    private GradientDrawable roundRect(int color, int strokeColor, int strokeWidthDp, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        if (strokeWidthDp > 0) drawable.setStroke(dp(strokeWidthDp), strokeColor);
        return drawable;
    }

    private LinearLayout.LayoutParams weighted(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    private void addSpace(LinearLayout parent, int dpHeight) {
        View spacer = new View(this);
        parent.addView(spacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(dpHeight)
        ));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webPanel.getVisibility() == View.VISIBLE) {
            if (webView != null && webView.canGoBack()) {
                webView.goBack();
            } else {
                showHome();
            }
        } else if (savedView.getVisibility() == View.VISIBLE) {
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}

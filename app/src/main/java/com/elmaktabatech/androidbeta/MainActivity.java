package com.elmaktabatech.androidbeta;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.text.Html;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.util.LruCache;

public class MainActivity extends Activity {
    // Premium Tech identity: deep black surfaces, crisp white text, signature gold actions.
    private static final int BG = Color.rgb(9, 9, 9);
    private static final int SURFACE = Color.rgb(20, 20, 20);
    private static final int SURFACE_ALT = Color.rgb(31, 31, 31);
    private static final int BRAND_GOLD = Color.rgb(245, 197, 24);
    private static final int INK = Color.rgb(248, 248, 248);
    private static final int MUTED = Color.rgb(168, 168, 168);
    private static final int PRIMARY = Color.rgb(245, 197, 24);
    private static final int PRIMARY_SOFT = Color.rgb(48, 39, 13);
    private static final int BORDER = Color.rgb(53, 53, 53);
    private static final String PREFS = "elmaktaba_native_v030";
    private static final String FAVORITES = "favorite_products";

    private final ExecutorService io = Executors.newFixedThreadPool(4);
    private final LruCache<String, Bitmap> imageCache = new LruCache<>(8 * 1024 * 1024);

    private LinearLayout appRoot;
    private FrameLayout pageFrame;
    private LinearLayout bottomNav;
    private String currentScreen = "home";
    private int selectedCategoryId = 0;
    private String selectedCategoryName = "";
    private StoreProduct selectedProduct;
    // Keep detached page views so Back restores the exact previous screen and scroll position.
    private final ArrayList<View> pageHistory = new ArrayList<>();
    private final ArrayList<String> pageHistoryScreens = new ArrayList<>();
    private boolean navigatingRootTab = false;
    private String currentRootTab = "home";
    private String lastActiveNavKey = "";
    private final ArrayList<WebView> modelViewers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        appRoot = new LinearLayout(this);
        appRoot.setOrientation(LinearLayout.VERTICAL);
        appRoot.setBackgroundColor(BG);
        appRoot.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(appRoot);

        pageFrame = new FrameLayout(this);
        appRoot.addView(pageFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));
        bottomNav = createBottomNavigation();
        appRoot.addView(bottomNav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(66)
        ));

        showHome();
    }

    // ----------------------------- Navigation -----------------------------

    private void showPage(View view, String screen) {
        if (!navigatingRootTab && pageFrame.getChildCount() > 0) {
            View previous = pageFrame.getChildAt(0);
            if (previous != view) {
                if (pageHistory.size() >= 20) {
                    pageHistory.remove(0);
                    pageHistoryScreens.remove(0);
                }
                pageHistory.add(previous);
                pageHistoryScreens.add(currentScreen);
            }
        }

        pageFrame.animate().cancel();
        pageFrame.removeAllViews();
        currentScreen = screen;
        view.setAlpha(0f);
        view.setScaleX(0.985f);
        view.setScaleY(0.985f);
        view.setTranslationX(dp(18));
        pageFrame.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(0f)
                .setInterpolator(new DecelerateInterpolator(1.5f))
                .setDuration(280L)
                .start();
        updateBottomNavigation();
    }

    private void showRootTab(String tab, Runnable action) {
        pageHistory.clear();
        pageHistoryScreens.clear();
        currentRootTab = tab;
        navigatingRootTab = true;
        try {
            action.run();
        } finally {
            navigatingRootTab = false;
        }
    }

    private boolean restorePreviousPage() {
        if (pageHistory.isEmpty()) return false;

        int last = pageHistory.size() - 1;
        View previous = pageHistory.remove(last);
        currentScreen = pageHistoryScreens.remove(last);

        pageFrame.animate().cancel();
        pageFrame.removeAllViews();
        previous.setAlpha(0f);
        previous.setScaleX(0.99f);
        previous.setScaleY(0.99f);
        previous.setTranslationX(-dp(14));
        pageFrame.addView(previous, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ));
        previous.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(0f)
                .setInterpolator(new DecelerateInterpolator(1.4f))
                .setDuration(240L)
                .start();
        updateBottomNavigation();
        return true;
    }

    private void animateEntrance(View view, int order) {
        view.setAlpha(0f);
        view.setScaleX(0.975f);
        view.setScaleY(0.975f);
        view.setTranslationY(dp(12));
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setInterpolator(new DecelerateInterpolator(1.35f))
                .setStartDelay(Math.min(order * 42L, 210L))
                .setDuration(280L)
                .start();
    }

    private void showHome() {
        showPage(createScrollPage(), "home");
        ScrollView scroll = (ScrollView) pageFrame.getChildAt(0);
        LinearLayout body = (LinearLayout) scroll.getChildAt(0);
        addBrandHeader(body);
        addSpace(body, 16);
        addSearch(body);
        addSpace(body, 16);
        View hero = createHero();
        animateEntrance(hero, 0);
        body.addView(hero);
        addSpace(body, 22);
        body.addView(sectionTitle("تسوق حسب القسم", "أقسام المتجر"));
        addSpace(body, 10);

        LinearLayout categoryContainer = new LinearLayout(this);
        categoryContainer.setOrientation(LinearLayout.VERTICAL);
        body.addView(categoryContainer);
        TextView categoryStatus = text("جاري تحميل الأقسام...", 12, MUTED, false);
        body.addView(categoryStatus);
        loadCategories(categories -> runOnUiThread(() -> {
            categoryContainer.removeAllViews();
            categoryStatus.setVisibility(View.GONE);
            if (categories.isEmpty()) {
                categoryStatus.setVisibility(View.VISIBLE);
                categoryStatus.setText("تعذر تحميل الأقسام من المتجر. سنحتاج مراجعة إتاحة واجهة بيانات المتجر.");
                return;
            }
            int visibleCount = Math.min(categories.size(), 8);
            for (int i = 0; i < visibleCount; i += 2) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                row.addView(createCategoryCard(categories.get(i)), weighted(1));
                if (i + 1 < visibleCount) {
                    LinearLayout.LayoutParams second = weighted(1);
                    second.rightMargin = dp(9);
                    row.addView(createCategoryCard(categories.get(i + 1)), second);
                } else {
                    row.addView(new View(this), weighted(1));
                }
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                rowParams.bottomMargin = dp(9);
                categoryContainer.addView(row, rowParams);
            }
            TextView all = actionText("عرض كل الأقسام  ←", BG, BRAND_GOLD);
            all.setPadding(dp(12), dp(13), dp(12), dp(13));
            all.setGravity(Gravity.CENTER);
            all.setOnClickListener(v -> showCategories());
            applyPressFeedback(all);
            animateEntrance(all, visibleCount / 2);
            categoryContainer.addView(all);
        }));

        addSpace(body, 18);
        body.addView(sectionTitle("اختيارات المكتبة تك", "منتجات من المتجر مباشرة"));
        addSpace(body, 10);
        LinearLayout productsContainer = new LinearLayout(this);
        productsContainer.setOrientation(LinearLayout.VERTICAL);
        body.addView(productsContainer);
        addLoading(productsContainer, "جاري تحميل المنتجات...");
        loadProducts(0, "", products -> runOnUiThread(() -> {
            productsContainer.removeAllViews();
            if (products.isEmpty()) {
                addEmptyState(productsContainer, "مش قادرين نحمّل المنتجات دلوقتي",
                        "راجع اتصال المتجر بواجهة البيانات، أو افتح المتجر مؤقتًا.");
                return;
            }
            renderProductGrid(productsContainer, products);
        }));

        addSpace(body, 18);
        body.addView(createInfoCard("عروض المكتبة تك",
                "اكتشف العروض الحالية من متجر المكتبة تك.",
                "فتح صفحة العروض", v -> openUrl("https://elmaktabatech.com/product-category/")));
        addSpace(body, 12);
        TextView note = text("المنتجات والأسعار والصور بتتسحب من بيانات المتجر مباشرة.", 11, MUTED, false);
        note.setGravity(Gravity.CENTER);
        body.addView(note);
        addSpace(body, 24);
    }

    private void showCategories() {
        LinearLayout page = createPageColumn();
        addPageHeader(page, "الأقسام", "تصفح أقسام المكتبة تك");
        ScrollView scroll = wrapInScroll(page);
        showPage(scroll, "categories");
        LinearLayout content = (LinearLayout) scroll.getChildAt(0);
        addLoading(content, "جاري تحميل الأقسام...");
        loadCategories(categories -> runOnUiThread(() -> {
            content.removeAllViews();
            if (categories.isEmpty()) {
                addEmptyState(content, "الأقسام غير متاحة حاليًا",
                        "لم تصلنا بيانات الأقسام من المتجر. هنراجع اتصال Store API.");
                return;
            }
            for (StoreCategory category : categories) {
                LinearLayout card = horizontalCard();
                addCategoryImage(card, category);
                LinearLayout labels = new LinearLayout(this);
                labels.setOrientation(LinearLayout.VERTICAL);
                labels.addView(text(category.name, 15, INK, true));
                labels.addView(text(category.count + " منتج", 11, MUTED, false));
                card.addView(labels, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                ));
                TextView arrow = text("‹", 25, BRAND_GOLD, true);
                card.addView(arrow);
                card.setOnClickListener(v -> showProducts(category.id, category.name, ""));
                applyPressFeedback(card);
                animateEntrance(card, categories.indexOf(category));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(82)
                );
                params.bottomMargin = dp(9);
                content.addView(card, params);
            }
        }));
    }

    private void showProducts(int categoryId, String categoryName, String query) {
        selectedCategoryId = categoryId;
        selectedCategoryName = categoryName;
        LinearLayout page = createPageColumn();
        String title = !query.isEmpty() ? "نتائج البحث" : categoryName.isEmpty() ? "المنتجات" : categoryName;
        addPageHeader(page, title, query.isEmpty() ? "منتجات وأسعار من المتجر" : "نتائج البحث عن: " + query);
        ScrollView scroll = wrapInScroll(page);
        showPage(scroll, "products");
        LinearLayout content = (LinearLayout) scroll.getChildAt(0);
        addLoading(content, "جاري تحميل المنتجات...");
        loadProducts(categoryId, query, products -> runOnUiThread(() -> {
            content.removeAllViews();
            if (products.isEmpty()) {
                addEmptyState(content, "مفيش منتجات ظهرت في النتيجة",
                        "ممكن يكون القسم فاضي أو واجهة بيانات المتجر غير متاحة حاليًا.");
                return;
            }
            TextView resultCount = text(products.size() + " منتج", 11, MUTED, false);
            resultCount.setPadding(0, 0, 0, dp(10));
            content.addView(resultCount);
            renderProductGrid(content, products);
        }));
    }

    private boolean isTankT4(StoreProduct product) {
        return product != null && product.name != null
                && product.name.toLowerCase(Locale.ROOT).contains("kospet tank t4");
    }

    private void add3DViewer(LinearLayout content) {
        TextView heading = text("تجربة تدوير الساعة 360°", 17, INK, true);
        content.addView(heading);
        addSpace(content, 5);
        TextView subheading = text("اسحب الساعة بإصبعك وشوف جسمها من كل الاتجاهات", 11, MUTED, false);
        content.addView(subheading);
        addSpace(content, 10);

        String html = readAssetText("tank_t4_3d_viewer.html");
        if (TextUtils.isEmpty(html)) {
            addEmptyState(content, "عارض 3D غير متاح", "ملف تجربة الساعة لم يتم تحميله داخل التطبيق.");
            return;
        }

        WebView viewer = new WebView(this);
        viewer.setBackgroundColor(BG);
        viewer.setOverScrollMode(View.OVER_SCROLL_NEVER);
        viewer.setVerticalScrollBarEnabled(false);
        viewer.setHorizontalScrollBarEnabled(false);
        viewer.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        WebSettings settings = viewer.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportZoom(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }

        viewer.setWebChromeClient(new WebChromeClient());
        viewer.setWebViewClient(new WebViewClient());
        viewer.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
                viewer.onResume();
                viewer.evaluateJavascript("window.resumeTankViewer && window.resumeTankViewer()", null);
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                viewer.evaluateJavascript("window.pauseTankViewer && window.pauseTankViewer()", null);
                viewer.onPause();
            }
        });

        modelViewers.add(viewer);
        viewer.loadDataWithBaseURL(
                "https://elmaktabatech.com/app-3d/",
                html,
                "text/html",
                "UTF-8",
                null
        );

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(350)
        );
        content.addView(viewer, params);
        addSpace(content, 7);
        TextView footnote = text("مجسم 3D تجريبي مبني على أبعاد وتصميم الساعة. اسحب للتدوير واستخدم إصبعين للتقريب.", 10, MUTED, false);
        footnote.setGravity(Gravity.CENTER);
        content.addView(footnote);
    }

    private String readAssetText(String assetName) {
        try (InputStream input = getAssets().open(assetName);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return output.toString("UTF-8");
        } catch (Exception e) {
            android.util.Log.e("Elmaktaba3D", "Unable to read 3D viewer asset", e);
            return "";
        }
    }

    private void addProductGallery(LinearLayout content, StoreProduct product) {
        ArrayList<String> urls = new ArrayList<>(product.imageUrls);
        if (urls.isEmpty() && !TextUtils.isEmpty(product.imageUrl)) urls.add(product.imageUrl);

        FrameLayout gallery = new FrameLayout(this);
        gallery.setBackground(round(SURFACE, BORDER, 1, 20));
        gallery.setClipToOutline(true);
        ImageView mainImage = new ImageView(this);
        mainImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mainImage.setBackground(round(SURFACE_ALT, SURFACE_ALT, 0, 18));
        mainImage.setPadding(dp(12), dp(12), dp(12), dp(12));
        gallery.addView(mainImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300)
        ));

        TextView counter = text(urls.isEmpty() ? "لا توجد صورة" : "1 / " + urls.size(), 11, INK, true);
        counter.setGravity(Gravity.CENTER);
        counter.setPadding(dp(12), dp(6), dp(12), dp(6));
        counter.setBackground(round(SURFACE_ALT, BORDER, 1, 20));
        FrameLayout.LayoutParams counterParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
        );
        counterParams.bottomMargin = dp(10);
        gallery.addView(counter, counterParams);

        final int[] activeIndex = {0};
        ArrayList<ImageView> thumbnails = new ArrayList<>();
        Runnable updateGallery = () -> {
            if (urls.isEmpty()) return;
            String imageUrl = urls.get(activeIndex[0]);
            mainImage.animate().cancel();
            mainImage.animate().alpha(0.35f).setDuration(90L).withEndAction(() -> {
                loadImage(mainImage, imageUrl);
                mainImage.animate().alpha(1f).setDuration(180L).start();
            }).start();
            counter.setText((activeIndex[0] + 1) + " / " + urls.size());
            for (int i = 0; i < thumbnails.size(); i++) {
                boolean selected = i == activeIndex[0];
                thumbnails.get(i).setBackground(round(
                        selected ? PRIMARY_SOFT : SURFACE_ALT,
                        selected ? BRAND_GOLD : BORDER,
                        selected ? 2 : 1,
                        12
                ));
            }
        };

        if (!urls.isEmpty()) {
            loadImage(mainImage, urls.get(0));
            mainImage.setContentDescription("صور " + product.name + " — اسحب يمين أو شمال للتغيير");
            final float[] touchStartX = {0f};
            mainImage.setOnTouchListener((view, event) -> {
                if (urls.size() <= 1) return false;
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        touchStartX[0] = event.getX();
                        return true;
                    case MotionEvent.ACTION_UP:
                        float delta = touchStartX[0] - event.getX();
                        if (Math.abs(delta) > dp(44)) {
                            if (delta > 0 && activeIndex[0] < urls.size() - 1) {
                                activeIndex[0]++;
                            } else if (delta < 0 && activeIndex[0] > 0) {
                                activeIndex[0]--;
                            }
                            updateGallery.run();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            });
        }

        content.addView(gallery, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300)
        ));

        if (urls.size() > 1) {
            addSpace(content, 10);
            HorizontalScrollView stripScroll = new HorizontalScrollView(this);
            stripScroll.setHorizontalScrollBarEnabled(false);
            stripScroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            LinearLayout strip = new LinearLayout(this);
            strip.setOrientation(LinearLayout.HORIZONTAL);
            strip.setGravity(Gravity.CENTER_VERTICAL);
            for (int i = 0; i < urls.size(); i++) {
                final int index = i;
                ImageView thumb = new ImageView(this);
                thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
                thumb.setPadding(dp(4), dp(4), dp(4), dp(4));
                LinearLayout.LayoutParams thumbParams = new LinearLayout.LayoutParams(dp(68), dp(68));
                thumbParams.leftMargin = dp(7);
                thumb.setBackground(round(i == 0 ? PRIMARY_SOFT : SURFACE_ALT,
                        i == 0 ? BRAND_GOLD : BORDER, i == 0 ? 2 : 1, 12));
                strip.addView(thumb, thumbParams);
                loadImage(thumb, urls.get(i));
                thumb.setOnClickListener(v -> {
                    activeIndex[0] = index;
                    updateGallery.run();
                });
                applyPressFeedback(thumb);
                thumbnails.add(thumb);
            }
            stripScroll.addView(strip);
            content.addView(stripScroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(74)
            ));
            TextView hint = text("اسحب الصورة أو اختار زاوية من الصور بالأسفل", 10, MUTED, false);
            hint.setGravity(Gravity.CENTER);
            addSpace(content, 4);
            content.addView(hint);
        }
    }

    private void addProductMeta(LinearLayout content, StoreProduct product) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        boolean hasMeta = false;

        if (!TextUtils.isEmpty(product.averageRating)
                && !"0".equals(product.averageRating)
                && !"0.0".equals(product.averageRating)) {
            TextView rating = text("★ " + product.averageRating
                    + (product.reviewCount > 0 ? " (" + product.reviewCount + " تقييم)" : ""),
                    11, BRAND_GOLD, true);
            rating.setPadding(0, 0, dp(12), 0);
            row.addView(rating);
            hasMeta = true;
        }

        if (!TextUtils.isEmpty(product.sku)) {
            TextView sku = text("كود المنتج: " + product.sku, 10, MUTED, false);
            row.addView(sku);
            hasMeta = true;
        }

        if (hasMeta) {
            addSpace(content, 5);
            content.addView(row);
        }
    }

    private void showProduct(StoreProduct product) {
        selectedProduct = product;
        LinearLayout page = createPageColumn();
        addPageHeader(page, "تفاصيل المنتج", "تجربة تسوق داخل تطبيق المكتبة تك");
        ScrollView scroll = wrapInScroll(page);
        showPage(scroll, "detail");
        LinearLayout content = (LinearLayout) scroll.getChildAt(0);
        addLoading(content, "جاري تحميل تفاصيل المنتج...");
        loadProductDetails(product.id, detailed -> runOnUiThread(() -> {
            StoreProduct p = detailed == null ? product : detailed;
            selectedProduct = p;
            content.removeAllViews();
            if (isTankT4(p)) {
                add3DViewer(content);
                addSpace(content, 16);
                content.addView(sectionTitle("صور المنتج", "الصور الأصلية من المتجر"));
                addSpace(content, 8);
            }
            addProductGallery(content, p);
            addSpace(content, 18);

            content.addView(text(p.name, 22, INK, true));
            addProductMeta(content, p);
            addSpace(content, 10);

            TextView price = text(p.price, 25, BRAND_GOLD, true);
            content.addView(price);
            if (p.onSale && !TextUtils.isEmpty(p.regularPrice) && !p.regularPrice.equals(p.price)) {
                addSpace(content, 4);
                TextView old = text("السعر قبل الخصم: " + p.regularPrice, 12, MUTED, false);
                content.addView(old);
            }
            addSpace(content, 10);

            TextView stock = text(p.inStock ? "● متاح حاليًا" : "● غير متاح حاليًا", 12,
                    p.inStock ? Color.rgb(104, 201, 129) : Color.rgb(239, 111, 111), true);
            content.addView(stock);
            if (!TextUtils.isEmpty(p.lowStockRemaining)) {
                addSpace(content, 4);
                content.addView(text("المتبقي: " + p.lowStockRemaining, 11, MUTED, false));
            }
            addSpace(content, 18);

            content.addView(sectionTitle("وصف المنتج", "المعلومات الكاملة من المتجر"));
            addSpace(content, 8);
            String desc = !TextUtils.isEmpty(p.description) ? p.description : p.shortDescription;
            if (!TextUtils.isEmpty(desc)) {
                TextView description = text("", 14, INK, false);
                description.setText(Html.fromHtml(desc, Html.FROM_HTML_MODE_LEGACY));
                description.setLineSpacing(dp(5), 1.08f);
                description.setMaxLines(7);
                content.addView(description);
                TextView more = text("قراءة المزيد  ↓", 12, BRAND_GOLD, true);
                more.setPadding(0, dp(8), 0, dp(8));
                more.setOnClickListener(v -> {
                    boolean collapsed = description.getMaxLines() == 7;
                    description.setMaxLines(collapsed ? Integer.MAX_VALUE : 7);
                    more.setText(collapsed ? "عرض أقل  ↑" : "قراءة المزيد  ↓");
                });
                applyPressFeedback(more);
                content.addView(more);
            } else {
                content.addView(text("لا يوجد وصف إضافي لهذا المنتج.", 13, MUTED, false));
            }
            addSpace(content, 18);

            TextView favorite = actionText(isFavorite(p.id) ? "♥ إزالة من المفضلة" : "♡ أضف للمفضلة",
                    PRIMARY, SURFACE_ALT);
            favorite.setPadding(dp(12), dp(14), dp(12), dp(14));
            favorite.setOnClickListener(v -> {
                toggleFavorite(p);
                favorite.setText(isFavorite(p.id) ? "♥ إزالة من المفضلة" : "♡ أضف للمفضلة");
                favorite.animate().cancel();
                favorite.setScaleX(0.94f);
                favorite.setScaleY(0.94f);
                favorite.animate().scaleX(1.08f).scaleY(1.08f).setDuration(100L).withEndAction(() -> favorite.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()).start();
            });
            applyPressFeedback(favorite);
            content.addView(favorite);

            addSpace(content, 10);
            if (p.isPurchasable) {
                TextView buy = actionText(p.hasOptions ? "اختيار المقاس أو اللون وإكمال الشراء" : "إكمال الشراء",
                        BG, PRIMARY);
                buy.setPadding(dp(12), dp(15), dp(12), dp(15));
                buy.setOnClickListener(v -> openUrl(p.permalink));
                applyPressFeedback(buy);
                content.addView(buy);
            } else {
                TextView unavailable = text("المنتج غير قابل للشراء حاليًا", 13, MUTED, true);
                unavailable.setGravity(Gravity.CENTER);
                unavailable.setPadding(dp(12), dp(15), dp(12), dp(15));
                unavailable.setBackground(round(SURFACE_ALT, BORDER, 1, 12));
                content.addView(unavailable);
            }
            addSpace(content, 12);
            TextView checkoutNote = text("صفحة المنتج دي أصلية داخل التطبيق. إتمام الشراء لسه بيتم من نظام المتجر الحالي لحد ما نكمل ربط السلة والدفع بشكل آمن.", 11, MUTED, false);
            checkoutNote.setLineSpacing(dp(3), 1f);
            content.addView(checkoutNote);
            addSpace(content, 24);
        }));
    }

    private void showFavorites() {
        LinearLayout page = createPageColumn();
        addPageHeader(page, "المفضلة", "منتجاتك المحفوظة على الموبايل");
        ScrollView scroll = wrapInScroll(page);
        showPage(scroll, "favorites");
        LinearLayout content = (LinearLayout) scroll.getChildAt(0);
        JSONArray saved = readFavorites();
        if (saved.length() == 0) {
            addEmptyState(content, "لسه مفيش منتجات محفوظة",
                    "افتح أي منتج واضغط على زر أضف للمفضلة.");
            return;
        }
        List<StoreProduct> products = new ArrayList<>();
        for (int i = 0; i < saved.length(); i++) {
            JSONObject obj = saved.optJSONObject(i);
            if (obj != null) products.add(new StoreProduct(obj));
        }
        renderProductGrid(content, products);
    }

    private void showCart() {
        LinearLayout page = createPageColumn();
        addPageHeader(page, "سلة المشتريات", "إتمام الشراء في المكتبة تك");
        ScrollView scroll = wrapInScroll(page);
        showPage(scroll, "cart");
        LinearLayout content = (LinearLayout) scroll.getChildAt(0);
        addSpace(content, 18);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(22), dp(28), dp(22), dp(28));
        panel.setBackground(round(SURFACE, BORDER, 1, 18));
        TextView icon = text("🛒", 42, BRAND_GOLD, true);
        icon.setGravity(Gravity.CENTER);
        panel.addView(icon);
        addSpace(panel, 12);
        TextView title = text("السلة الموحدة قيد الربط", 18, INK, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        addSpace(panel, 8);
        TextView body = text("واجهة المنتجات والتفاصيل أصبحت داخل التطبيق. ربط السلة والدفع يحتاج الحفاظ على جلسة WooCommerce ورموز الحماية الخاصة بالعميل؛ لذلك لم نعمل سلة شكلية أو نعرض إجماليات غير مؤكدة.", 13, MUTED, false);
        body.setGravity(Gravity.CENTER);
        body.setLineSpacing(dp(4), 1f);
        panel.addView(body);
        addSpace(panel, 18);
        TextView open = actionText("فتح سلة الموقع الحالية", BG, PRIMARY);
        open.setPadding(dp(18), dp(14), dp(18), dp(14));
        open.setOnClickListener(v -> openUrl("https://elmaktabatech.com/cart/"));
        applyPressFeedback(open);
        panel.addView(open);
        content.addView(panel);
        addSpace(content, 18);
        content.addView(text("الخطوة التالية: اختبار Store API Cart Token وCheckout على حساب تجريبي قبل نقل الدفع للتطبيق.", 11, MUTED, false));
    }

    // ----------------------------- Home components -----------------------------

    private void addBrandHeader(LinearLayout parent) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.elmaktaba_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(logo, new LinearLayout.LayoutParams(dp(62), dp(62)));
        LinearLayout title = new LinearLayout(this);
        title.setOrientation(LinearLayout.VERTICAL);
        TextView brand = text("المكتبة تك", 22, INK, true);
        TextView sub = text("كل ما تحتاجه في عالم التكنولوجيا", 11, MUTED, false);
        title.addView(brand);
        title.addView(sub);
        title.setPadding(dp(10), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView beta = text("0.6 BETA", 10, BRAND_GOLD, true);
        beta.setPadding(dp(10), dp(6), dp(10), dp(6));
        beta.setBackground(round(PRIMARY_SOFT, BRAND_GOLD, 1, 20));
        header.addView(beta);
        parent.addView(header);
    }

    private void addSearch(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setTextSize(14);
        input.setHint("ابحث عن ساعة أو سماعة أو شاحن...");
        input.setPadding(dp(14), 0, dp(14), 0);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setBackground(round(SURFACE, BORDER, 1, 14));
        row.addView(input, new LinearLayout.LayoutParams(0, dp(50), 1f));
        TextView go = actionText("بحث", BG, PRIMARY);
        go.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams goParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(50)
        );
        goParams.rightMargin = dp(8);
        row.addView(go, goParams);
        Runnable search = () -> {
            String query = input.getText() == null ? "" : input.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "اكتب اسم المنتج الأول", Toast.LENGTH_SHORT).show();
            } else {
                showProducts(0, "", query);
            }
        };
        go.setOnClickListener(v -> search.run());
        applyPressFeedback(go);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                search.run();
                return true;
            }
            return false;
        });
        parent.addView(row);
    }

    private View createHero() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        hero.setElevation(dp(2));
        hero.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(48, 39, 13), Color.rgb(24, 23, 19), Color.rgb(16, 16, 16)}
        ));
        ((GradientDrawable) hero.getBackground()).setCornerRadius(dp(20));
        ((GradientDrawable) hero.getBackground()).setStroke(dp(1), Color.rgb(105, 82, 22));
        hero.addView(text("تجربة تسوق جديدة", 11, BRAND_GOLD, true));
        addSpace(hero, 9);
        TextView headline = text("التكنولوجيا اللي بتحبها\nأقرب ليك من أي وقت", 23, INK, true);
        headline.setLineSpacing(dp(3), 1f);
        hero.addView(headline);
        addSpace(hero, 8);
        hero.addView(text("اختار المنتج، شوف تفاصيله، واحفظ اللي يعجبك في تطبيق المكتبة تك.", 13, MUTED, false));
        addSpace(hero, 15);
        TextView shop = actionText("اكتشف المنتجات  ←", BG, PRIMARY);
        shop.setPadding(dp(15), dp(12), dp(15), dp(12));
        shop.setOnClickListener(v -> showCategories());
        applyPressFeedback(shop);
        hero.addView(shop, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return hero;
    }

    private View createCategoryCard(StoreCategory category) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(13), dp(13), dp(13));
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(round(SURFACE, BORDER, 1, 14));
        card.setElevation(dp(1));
        TextView icon = text("◈", 20, BRAND_GOLD, true);
        card.addView(icon);
        addSpace(card, 5);
        TextView name = text(category.name, 13, INK, true);
        name.setMaxLines(2);
        card.addView(name);
        addSpace(card, 3);
        card.addView(text(category.count + " منتج", 10, MUTED, false));
        card.setOnClickListener(v -> showProducts(category.id, category.name, ""));
        applyPressFeedback(card);
        return card;
    }

    // ----------------------------- Product UI -----------------------------

    private void renderProductGrid(LinearLayout parent, List<StoreProduct> products) {
        for (int i = 0; i < products.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            row.addView(createProductCard(products.get(i)), weighted(1));
            if (i + 1 < products.size()) {
                LinearLayout.LayoutParams second = weighted(1);
                second.rightMargin = dp(10);
                row.addView(createProductCard(products.get(i + 1)), second);
            } else {
                row.addView(new View(this), weighted(1));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.bottomMargin = dp(10);
            animateEntrance(row, i / 2);
            parent.addView(row, params);
        }
    }

    private View createProductCard(StoreProduct product) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(9), dp(9), dp(9), dp(10));
        card.setBackground(round(SURFACE, BORDER, 1, 14));
        card.setElevation(dp(2));
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setPadding(dp(5), dp(5), dp(5), dp(5));
        image.setBackground(round(SURFACE_ALT, SURFACE_ALT, 0, 10));
        card.addView(image, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(145)
        ));
        loadImage(image, product.imageUrl);

        addSpace(card, 8);
        TextView name = text(product.name, 12, INK, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(name);
        addSpace(card, 6);
        TextView price = text(product.price, 13, BRAND_GOLD, true);
        card.addView(price);
        addSpace(card, 7);
        TextView detail = actionText("التفاصيل  ←", BG, BRAND_GOLD);
        detail.setPadding(dp(8), dp(9), dp(8), dp(9));
        card.addView(detail);
        card.setOnClickListener(v -> showProduct(product));
        applyPressFeedback(card);
        return card;
    }

    private void addCategoryImage(LinearLayout card, StoreCategory category) {
        if (!TextUtils.isEmpty(category.imageUrl)) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackground(round(SURFACE_ALT, SURFACE_ALT, 0, 10));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(60), dp(60));
            p.rightMargin = dp(12);
            card.addView(image, p);
            loadImage(image, category.imageUrl);
        } else {
            TextView icon = text("◈", 24, BRAND_GOLD, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(round(SURFACE_ALT, SURFACE_ALT, 0, 10));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(60), dp(60));
            p.rightMargin = dp(12);
            card.addView(icon, p);
        }
    }

    // ----------------------------- API and persistence -----------------------------

    private interface CategoriesCallback { void done(List<StoreCategory> categories); }
    private interface ProductsCallback { void done(List<StoreProduct> products); }
    private interface ProductCallback { void done(StoreProduct product); }

    private void loadCategories(CategoriesCallback callback) {
        io.execute(() -> {
            List<StoreCategory> result = new ArrayList<>();
            try {
                JSONArray array = StoreApiClient.getCategories();
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.optJSONObject(i);
                    if (item != null) {
                        StoreCategory category = new StoreCategory(item);
                        if (category.id > 0 && category.count > 0) result.add(category);
                    }
                }
            } catch (Exception e) {
                android.util.Log.e("ElmaktabaAPI", "Categories request failed", e);
            }
            callback.done(result);
        });
    }

    private void loadProducts(int categoryId, String query, ProductsCallback callback) {
        io.execute(() -> {
            List<StoreProduct> result = new ArrayList<>();
            try {
                JSONArray array;
                if (!TextUtils.isEmpty(query)) {
                    array = StoreApiClient.searchProducts(query, 30);
                } else if (categoryId > 0) {
                    array = StoreApiClient.getProductsForCategory(categoryId, 30, 1);
                } else {
                    array = StoreApiClient.getProducts(12, 1);
                }
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.optJSONObject(i);
                    if (item != null) result.add(new StoreProduct(item));
                }
            } catch (Exception e) {
                android.util.Log.e("ElmaktabaAPI", "Products request failed", e);
            }
            callback.done(result);
        });
    }

    private void loadProductDetails(int id, ProductCallback callback) {
        io.execute(() -> {
            StoreProduct result = null;
            try {
                result = new StoreProduct(StoreApiClient.getProduct(id));
            } catch (Exception e) {
                android.util.Log.e("ElmaktabaAPI", "Product detail request failed", e);
            }
            callback.done(result);
        });
    }

    private JSONArray readFavorites() {
        String raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString(FAVORITES, "[]");
        try {
            return new JSONArray(raw);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private boolean isFavorite(int id) {
        JSONArray saved = readFavorites();
        for (int i = 0; i < saved.length(); i++) {
            JSONObject item = saved.optJSONObject(i);
            if (item != null && item.optInt("id", -1) == id) return true;
        }
        return false;
    }

    private void toggleFavorite(StoreProduct product) {
        JSONArray old = readFavorites();
        JSONArray next = new JSONArray();
        boolean existed = false;
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item == null) continue;
            if (item.optInt("id", -1) == product.id) existed = true;
            else next.put(item);
        }
        if (!existed) next.put(product.raw);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(FAVORITES, next.toString()).apply();
        Toast.makeText(this, existed ? "اتشال من المفضلة" : "اتضاف للمفضلة", Toast.LENGTH_SHORT).show();
    }

    private void loadImage(ImageView target, String imageUrl) {
        if (TextUtils.isEmpty(imageUrl)) {
            target.setImageDrawable(null);
            return;
        }
        target.setTag(imageUrl);
        Bitmap cached = imageCache.get(imageUrl);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        io.execute(() -> {
            HttpURLConnection connection = null;
            Bitmap bitmap = null;
            try {
                connection = (HttpURLConnection) new URL(imageUrl).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);
                bitmap = BitmapFactory.decodeStream(connection.getInputStream());
                if (bitmap != null) imageCache.put(imageUrl, bitmap);
            } catch (Exception e) {
                android.util.Log.w("ElmaktabaImage", "Image load failed: " + imageUrl);
            } finally {
                if (connection != null) connection.disconnect();
            }
            Bitmap result = bitmap;
            runOnUiThread(() -> {
                if (result != null && imageUrl.equals(target.getTag())) {
                    target.setImageBitmap(result);
                }
            });
        });
    }

    // ----------------------------- Shared layout -----------------------------

    private ScrollView createScrollPage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout body = createPageColumn();
        body.setPadding(dp(17), dp(18), dp(17), dp(24));
        scroll.addView(body);
        return scroll;
    }

    private LinearLayout createPageColumn() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(17), dp(12), dp(17), dp(24));
        page.setBackgroundColor(BG);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return page;
    }

    private ScrollView wrapInScroll(LinearLayout content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        content.setPadding(dp(17), dp(8), dp(17), dp(24));
        scroll.addView(content);
        return scroll;
    }

    private void addPageHeader(LinearLayout parent, String title, String subtitle) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹", 32, PRIMARY, true);
        back.setGravity(Gravity.CENTER);
        row.addView(back, new LinearLayout.LayoutParams(dp(40), dp(46)));
        back.setOnClickListener(v -> onBackPressed());
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(text(title, 20, INK, true));
        labels.addView(text(subtitle, 11, MUTED, false));
        row.addView(labels);
        parent.addView(row);
        addSpace(parent, 9);
        View divider = new View(this);
        divider.setBackgroundColor(BORDER);
        parent.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ));
    }

    private LinearLayout createBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(3), dp(5), dp(3), dp(5));
        nav.setBackgroundColor(Color.rgb(15, 15, 15));
        nav.setElevation(dp(12));
        addNavItem(nav, "home", "⌂", "الرئيسية", () -> showRootTab("home", this::showHome));
        addNavItem(nav, "categories", "▦", "الأقسام", () -> showRootTab("categories", this::showCategories));
        addNavItem(nav, "favorites", "♡", "المفضلة", () -> showRootTab("favorites", this::showFavorites));
        addNavItem(nav, "cart", "🛒", "السلة", () -> showRootTab("cart", this::showCart));
        return nav;
    }

    private void addNavItem(LinearLayout nav, String key, String icon, String title, Runnable action) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setTag(key);
        TextView iconView = text(icon, 20, MUTED, true);
        iconView.setGravity(Gravity.CENTER);
        TextView label = text(title, 10, MUTED, false);
        label.setGravity(Gravity.CENTER);
        item.addView(iconView);
        item.addView(label);
        item.setOnClickListener(v -> action.run());
        applyPressFeedback(item);
        nav.addView(item, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        return;
    }

    private void updateBottomNavigation() {
        if (bottomNav == null) return;
        for (int i = 0; i < bottomNav.getChildCount(); i++) {
            LinearLayout child = (LinearLayout) bottomNav.getChildAt(i);
            boolean active = currentScreen.equals(child.getTag())
                    || ((currentScreen.equals("products") || currentScreen.equals("detail"))
                    && currentRootTab.equals(child.getTag()));
            child.setBackground(round(active ? PRIMARY_SOFT : Color.TRANSPARENT,
                    active ? Color.rgb(105, 82, 22) : Color.TRANSPARENT, active ? 1 : 0, 12));
            if (active && !String.valueOf(child.getTag()).equals(lastActiveNavKey)) {
                child.animate().cancel();
                child.setScaleX(0.90f);
                child.setScaleY(0.90f);
                child.animate().scaleX(1f).scaleY(1f)
                        .setInterpolator(new OvershootInterpolator(1.25f))
                        .setDuration(260L).start();
                lastActiveNavKey = String.valueOf(child.getTag());
            }
            for (int j = 0; j < child.getChildCount(); j++) {
                ((TextView) child.getChildAt(j)).setTextColor(active ? BRAND_GOLD : MUTED);
            }
        }
    }

    private LinearLayout horizontalCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(round(SURFACE, BORDER, 1, 14));
        return card;
    }

    private View createInfoCard(String title, String description, String action, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(round(SURFACE, BORDER, 1, 14));
        card.addView(text(title, 15, INK, true));
        addSpace(card, 5);
        card.addView(text(description, 12, MUTED, false));
        addSpace(card, 9);
        TextView cta = text(action + "  ←", 12, BRAND_GOLD, true);
        card.addView(cta);
        card.setOnClickListener(click);
        applyPressFeedback(card);
        return card;
    }

    private View sectionTitle(String title, String subtitle) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.addView(text(title, 18, INK, true));
        addSpace(block, 3);
        block.addView(text(subtitle, 11, MUTED, false));
        return block;
    }

    private void addLoading(LinearLayout parent, String label) {
        LinearLayout loading = new LinearLayout(this);
        loading.setGravity(Gravity.CENTER);
        loading.setOrientation(LinearLayout.VERTICAL);
        ProgressBar bar = new ProgressBar(this);
        bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(PRIMARY));
        loading.addView(bar, new LinearLayout.LayoutParams(dp(34), dp(34)));
        addSpace(loading, 8);
        loading.addView(text(label, 12, MUTED, false));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(140)
        );
        parent.addView(loading, params);
    }

    private void addEmptyState(LinearLayout parent, String title, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(20), dp(28), dp(20), dp(28));
        card.setBackground(round(SURFACE, BORDER, 1, 16));
        TextView titleView = text(title, 16, INK, true);
        titleView.setGravity(Gravity.CENTER);
        card.addView(titleView);
        addSpace(card, 8);
        TextView bodyView = text(body, 12, MUTED, false);
        bodyView.setGravity(Gravity.CENTER);
        bodyView.setLineSpacing(dp(3), 1f);
        card.addView(bodyView);
        parent.addView(card);
    }

    private TextView actionText(String value, int color, int background) {
        TextView view = text(value, 13, color, true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(round(background, background, 0, 12));
        view.setPadding(dp(10), dp(2), dp(10), dp(2));
        applyPressFeedback(view);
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

    /**
     * Lightweight touch feedback shared by tappable surfaces.
     * Returning false keeps normal click and parent touch dispatch intact.
     */
    private void applyPressFeedback(View view) {
        view.setOnTouchListener((target, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                target.animate().cancel();
                target.animate()
                        .scaleX(0.975f)
                        .scaleY(0.975f)
                        .setInterpolator(new DecelerateInterpolator())
                        .setDuration(90L)
                        .start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                target.animate().cancel();
                target.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setInterpolator(new DecelerateInterpolator(1.4f))
                        .setDuration(170L)
                        .start();
            }
            return false;
        });
    }

    private GradientDrawable round(int color, int strokeColor, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke > 0) drawable.setStroke(dp(stroke), strokeColor);
        return drawable;
    }

    private LinearLayout.LayoutParams weighted(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    private void addSpace(LinearLayout parent, int height) {
        View spacer = new View(this);
        parent.addView(spacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(height)
        ));
    }

    private String stripHtml(String html) {
        if (TextUtils.isEmpty(html)) return "لا يوجد وصف إضافي متاح لهذا المنتج.";
        return Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        if (restorePreviousPage()) return;

        if (!"home".equals(currentScreen)) {
            showRootTab("home", this::showHome);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        pageHistory.clear();
        pageHistoryScreens.clear();
        imageCache.evictAll();
        for (WebView viewer : modelViewers) {
            try {
                viewer.stopLoading();
                viewer.loadUrl("about:blank");
                viewer.destroy();
            } catch (Exception ignored) {
                // Activity is being torn down; release any remaining WebView resources.
            }
        }
        modelViewers.clear();
        io.shutdownNow();
        super.onDestroy();
    }
}

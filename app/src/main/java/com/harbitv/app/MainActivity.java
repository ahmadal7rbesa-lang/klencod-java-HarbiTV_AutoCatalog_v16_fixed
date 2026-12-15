package com.harbitv.app;

import android.app.ActivityManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "harbi_tv_saved_v16";
    private static final String KEY_SAVED = "saved_ids";

    private TextView tvStatus, tvHeroTitle, tvHeroMeta, tvSec1, tvSec2;
    private Button btnRefresh, btnPhoneText, btnApply, btnShowAll, btnSave;
    private LinearLayout boxPhoneInput;
    private EditText etInput;
    private RecyclerView rvRow1, rvRow2;

    private MediaAdapter adapter1, adapter2;
    private final List<MediaItem> catalog = new ArrayList<>();
    private MediaItem current;
    private SharedPreferences prefs;

    private final ExecutorService netExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean showAllMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        tvStatus = findViewById(R.id.tvStatus);
        tvHeroTitle = findViewById(R.id.tvHeroTitle);
        tvHeroMeta = findViewById(R.id.tvHeroMeta);
        tvSec1 = findViewById(R.id.tvSec1);
        tvSec2 = findViewById(R.id.tvSec2);

        btnRefresh = findViewById(R.id.btnRefresh);
        btnPhoneText = findViewById(R.id.btnPhoneText);
        btnApply = findViewById(R.id.btnApply);
        btnShowAll = findViewById(R.id.btnShowAll);
        btnSave = findViewById(R.id.btnSave);

        boxPhoneInput = findViewById(R.id.boxPhoneInput);
        etInput = findViewById(R.id.etInput);

        rvRow1 = findViewById(R.id.rvRow1);
        rvRow2 = findViewById(R.id.rvRow2);

        setHorizontalMode();

        MediaAdapter.Listener selListener = this::setHero;
        adapter1 = new MediaAdapter(new ArrayList<>(), selListener);
        adapter2 = new MediaAdapter(new ArrayList<>(), selListener);

        rvRow1.setAdapter(adapter1);
        rvRow2.setAdapter(adapter2);

        catalog.clear();
        catalog.addAll(ReleaseFetcher.loadCachedOrSeed(this));
        renderHomeRows();

        bindNav();
        bindTopAndHero();
        updateStatusLine(ReleaseFetcher.getLastSyncLabel(this));
        handleIntent(getIntent());

        syncLatestReleases(true);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        netExecutor.shutdownNow();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_MODERATE) {
            boxPhoneInput.setVisibility(View.GONE);
        }
    }

    private void syncLatestReleases(boolean silent) {
        if (!silent) {
            Toast.makeText(this, "جاري جلب أحدث الأفلام والمسلسلات والأنمي...", Toast.LENGTH_SHORT).show();
        }
        netExecutor.execute(() -> {
            List<MediaItem> updated = ReleaseFetcher.fetchLatestAndCache(getApplicationContext());
            mainHandler.post(() -> {
                catalog.clear();
                catalog.addAll(updated);
                if (showAllMode) {
                    showAllNewestFirst();
                } else {
                    renderHomeRows();
                }
                updateStatusLine(ReleaseFetcher.getLastSyncLabel(MainActivity.this));
                if (!silent) {
                    Toast.makeText(MainActivity.this, "تم التحديث (" + catalog.size() + " عمل)", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void updateStatusLine(String syncText) {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        long mb = 0;
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            mb = mi.availMem / (1024L * 1024L);
        }
        tvStatus.setText(syncText + " • الذاكرة المتاحة: " + mb + " MB");
    }

    private void setHorizontalMode() {
        showAllMode = false;
        rvRow1.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvRow2.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        tvSec2.setVisibility(View.VISIBLE);
        rvRow2.setVisibility(View.VISIBLE);
    }

    private void showAllNewestFirst() {
        showAllMode = true;
        List<MediaItem> sortedAll = new ArrayList<>(catalog);
        ReleaseFetcher.sortNewestFirst(sortedAll);

        rvRow1.setLayoutManager(new GridLayoutManager(this, 3));
        tvSec1.setText("إظهار الكل (" + sortedAll.size() + ") • مرتب من الأحدث إلى الأقدم");
        tvSec2.setVisibility(View.GONE);
        rvRow2.setVisibility(View.GONE);

        adapter1.setData(sortedAll);
        if (!sortedAll.isEmpty()) {
            setHero(sortedAll.get(0));
        }
    }

    private void renderHomeRows() {
        setHorizontalMode();
        List<MediaItem> newest = new ArrayList<>(catalog);
        ReleaseFetcher.sortNewestFirst(newest);

        List<MediaItem> arSubOrDub = new ArrayList<>();
        for (MediaItem m : newest) {
            if (m.arabicMode.contains("مترجم") || m.arabicMode.contains("مدبلج")) {
                arSubOrDub.add(m);
            }
        }

        tvSec1.setText(getString(R.string.sec_latest));
        tvSec2.setText(getString(R.string.sec_ar));
        adapter1.setData(newest);
        adapter2.setData(arSubOrDub);

        if (!newest.isEmpty()) {
            setHero(newest.get(0));
        }
    }

    private void filterCategory(String cat, String title) {
        setHorizontalMode();
        List<MediaItem> list = new ArrayList<>();
        for (MediaItem m : catalog) {
            if (cat.equals(m.category)) {
                list.add(m);
            }
        }
        ReleaseFetcher.sortNewestFirst(list);
        tvSec1.setText(title + " (" + list.size() + ") • الأحدث أولاً");
        adapter1.setData(list);
        if (!list.isEmpty()) {
            setHero(list.get(0));
        }
    }

    private void bindNav() {
        findViewById(R.id.navSearch).setOnClickListener(v -> {
            boxPhoneInput.setVisibility(View.VISIBLE);
            etInput.requestFocus();
        });

        findViewById(R.id.navHome).setOnClickListener(v -> renderHomeRows());

        findViewById(R.id.navShowAll).setOnClickListener(v -> showAllNewestFirst());

        findViewById(R.id.navMovies).setOnClickListener(v ->
                filterCategory("فيلم", getString(R.string.nav_movies)));

        findViewById(R.id.navSeries).setOnClickListener(v ->
                filterCategory("مسلسل", getString(R.string.nav_series)));

        findViewById(R.id.navAnime).setOnClickListener(v ->
                filterCategory("أنمي", getString(R.string.nav_anime)));

        findViewById(R.id.navArOnly).setOnClickListener(v -> {
            setHorizontalMode();
            List<MediaItem> arList = new ArrayList<>();
            for (MediaItem m : catalog) {
                if (m.arabicMode.contains("عربي")) arList.add(m);
            }
            ReleaseFetcher.sortNewestFirst(arList);
            tvSec1.setText("مترجم أو مدبلج بالعربي (" + arList.size() + ")");
            adapter1.setData(arList);
        });

        findViewById(R.id.navLibrary).setOnClickListener(v -> {
            setHorizontalMode();
            Set<String> saved = getSavedIds();
            List<MediaItem> out = new ArrayList<>();
            for (MediaItem m : catalog) {
                if (saved.contains(m.id)) out.add(m);
            }
            ReleaseFetcher.sortNewestFirst(out);
            tvSec1.setText(getString(R.string.nav_library) + " (" + out.size() + ")");
            adapter1.setData(out);
        });
    }

    private void bindTopAndHero() {
        btnRefresh.setOnClickListener(v -> syncLatestReleases(false));

        btnShowAll.setOnClickListener(v -> showAllNewestFirst());

        btnPhoneText.setOnClickListener(v -> {
            boolean show = boxPhoneInput.getVisibility() != View.VISIBLE;
            boxPhoneInput.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) etInput.requestFocus();
        });

        btnApply.setOnClickListener(v -> {
            String q = etInput.getText() != null ? etInput.getText().toString().trim() : "";
            filterQuery(q);
        });

        etInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterQuery(s != null ? s.toString().trim() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSave.setOnClickListener(v -> {
            if (current == null) return;
            Set<String> set = new HashSet<>(getSavedIds());
            if (set.contains(current.id)) {
                set.remove(current.id);
                Toast.makeText(this, "تمت الإزالة من مكتبتي", Toast.LENGTH_SHORT).show();
            } else {
                set.add(current.id);
                Toast.makeText(this, "تم الحفظ في مكتبتي", Toast.LENGTH_SHORT).show();
            }
            prefs.edit().putStringSet(KEY_SAVED, set).apply();
            refreshSaveLabel();
        });
    }

    private void filterQuery(String q) {
        if (q.isEmpty()) {
            if (showAllMode) showAllNewestFirst();
            else renderHomeRows();
            return;
        }
        String low = q.toLowerCase();
        List<MediaItem> matches = new ArrayList<>();
        for (MediaItem m : catalog) {
            if (m.title.toLowerCase().contains(low)
                    || m.category.contains(q)
                    || m.arabicMode.contains(q)
                    || m.meta.toLowerCase().contains(low)) {
                matches.add(m);
            }
        }
        ReleaseFetcher.sortNewestFirst(matches);
        tvSec1.setText("نتائج البحث (" + matches.size() + ") • الأحدث أولاً");
        adapter1.setData(matches);
    }

    private void setHero(MediaItem item) {
        if (item == null) return;
        current = item;
        tvHeroTitle.setText(item.title);
        tvHeroMeta.setText(item.category + " • " + item.arabicMode + " • الإصدار: " + item.releaseDate + " • " + item.meta);
        adapter1.setSelectedId(item.id);
        adapter2.setSelectedId(item.id);
        refreshSaveLabel();
    }

    private void refreshSaveLabel() {
        if (current == null) return;
        boolean exists = getSavedIds().contains(current.id);
        btnSave.setText(exists ? getString(R.string.btn_saved) : getString(R.string.btn_save));
    }

    private Set<String> getSavedIds() {
        Set<String> s = prefs.getStringSet(KEY_SAVED, null);
        return s != null ? s : new HashSet<>();
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_SEND.equals(intent.getAction()) && "text/plain".equals(intent.getType())) {
            String txt = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (txt != null && !txt.trim().isEmpty()) {
                boxPhoneInput.setVisibility(View.VISIBLE);
                etInput.setText(txt.trim());
                filterQuery(txt.trim());
            }
        }
    }
}
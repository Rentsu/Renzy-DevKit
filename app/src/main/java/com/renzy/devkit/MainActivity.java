package com.renzy.devkit;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.nio.charset.CharacterCodingException;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Future;

/** Offline, programmatic Android UI with a reusable palette and tool hub. */
public final class MainActivity extends Activity {
    private static final int PICK_FILE = 310;
    private final ThreadPoolExecutor worker = newWorker();
    private final ThreadPoolExecutor regexWorker = newWorker();
    private final ThreadPoolExecutor hashWorker = newWorker();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private DevKitTheme theme;
    DevKitUi ui;
    private LinearLayout body;
    private ToolPage page;
    private Future<?> pending;
    private Runnable timeout;
    private long generation;
    private boolean destroyed;
    private boolean inSettings;
    private String search = "";

    private static ThreadPoolExecutor newWorker() {
        return new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<Runnable>(1));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("devkit", MODE_PRIVATE);
        theme = DevKitTheme.fromId(prefs.getString(DevKitTheme.KEY, "arcade"));
        showHome();
    }

    private void createScreen(String title, String subtitle, boolean home) {
        cancelWork();
        hideKeyboard();
        ui = new DevKitUi(this, theme);
        getWindow().setStatusBarColor(theme.bg);
        getWindow().setNavigationBarColor(theme.bg);
        getWindow().getDecorView().setSystemUiVisibility(theme.light
                ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                : 0);

        LinearLayout root = ui.column();
        root.setBackgroundColor(theme.bg);
        LinearLayout header = ui.row();
        header.setPadding(ui.dp(18), ui.dp(12), ui.dp(18), ui.dp(12));
        if (!home) {
            Button back = ui.button("‹", false);
            back.setContentDescription("Back to tools");
            back.setTextSize(24);
            back.setMinWidth(ui.dp(48));
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showHome();
                }
            });
            header.addView(back, new LinearLayout.LayoutParams(ui.dp(52), ui.dp(48)));
        } else {
            TextView mark = ui.text("</>", 19, theme.ink, true);
            mark.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            mark.setGravity(Gravity.CENTER);
            mark.setBackground(ui.shape(theme.fill, 0, 13));
            mark.setContentDescription("Renzy DevKit logo");
            header.addView(mark, new LinearLayout.LayoutParams(ui.dp(54), ui.dp(54)));
        }
        LinearLayout heading = ui.column();
        ui.add(heading, ui.text(title, 23, theme.text, true), 0);
        ui.add(heading, ui.text(subtitle, 12, theme.muted, false), 5);
        ui.weighted(header, heading, 12);
        if (home) {
            Button settings = ui.button("⚙", false);
            settings.setContentDescription("Appearance and settings");
            settings.setTextSize(24);
            settings.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showSettings();
                }
            });
            header.addView(settings, new LinearLayout.LayoutParams(ui.dp(52), ui.dp(48)));
        }
        ui.add(root, header, 0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        body = ui.column();
        body.setPadding(ui.dp(18), ui.dp(12), ui.dp(18), ui.dp(28));
        body.setFocusableInTouchMode(true);
        scroll.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));
        setContentView(root);
        body.requestFocus();
    }

    private void showHome() {
        page = null;
        inSettings = false;
        createScreen("Renzy DevKit", "Offline developer utilities", true);

        final EditText filter = ui.input("Search tools", 1, 80, false);
        filter.setText(search);
        ui.add(body, filter, 0);

        ui.add(body, ui.text("8 tools", 16, theme.muted, true), 16);
        final LinearLayout grid = ui.column();
        ui.add(body, grid, 2);
        populate(grid, search);
        filter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                search = s.toString();
                populate(grid, search);
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });

        String engine = NativeCore.available()
                ? "C++ native engine ready" : "C++ engine not loaded";
        ui.add(body, ui.text(engine + " · Build 001", 12, theme.muted, false), 20);
    }

    private void populate(LinearLayout grid, String input) {
        grid.removeAllViews();
        String query = input.trim().toLowerCase(Locale.ROOT);
        int width = getResources().getConfiguration().screenWidthDp;
        int columns = width >= 820 ? 3 : width >= 360 ? 2 : 1;
        LinearLayout row = null;
        int visible = 0;
        for (final ToolSpec tool : ToolSpec.values()) {
            String haystack = (tool.title + " " + tool.description + " " + tool.category)
                    .toLowerCase(Locale.ROOT);
            if (!haystack.contains(query)) continue;
            if (visible % columns == 0) {
                row = ui.row();
                row.setGravity(Gravity.TOP);
                ui.add(grid, row, 10);
            }
            LinearLayout card = ui.card();
            card.setBackground(ui.ripple(theme.panel, theme.border, 18));
            TextView symbol = ui.text(tool.symbol, 20, theme.accent, true);
            symbol.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            symbol.setGravity(Gravity.CENTER);
            symbol.setBackground(ui.shape(theme.selected, 0, 10));
            card.addView(symbol, new LinearLayout.LayoutParams(ui.dp(46), ui.dp(42)));
            ui.add(card, ui.text(tool.title, 17, theme.text, true), 12);
            ui.add(card, ui.text(tool.description, 13, theme.muted, false), 7);
            card.setMinimumHeight(ui.dp(156));
            card.setContentDescription(tool.title + ". " + tool.description);
            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showTool(tool);
                }
            });
            ui.weighted(row, card, visible % columns == 0 ? 0 : 10);
            visible++;
        }
        if (visible == 0) {
            ui.add(grid, ui.text("No tools match your search.", 14,
                    theme.muted, false), 16);
        } else if (visible % columns != 0) {
            while (visible % columns != 0) {
                View spacer = new View(this);
                ui.weighted(row, spacer, 10);
                visible++;
            }
        }
    }

    private void showTool(ToolSpec tool) {
        inSettings = false;
        createScreen(tool.title, tool.description, false);
        page = new ToolPage(this, body, tool);
        page.build();
    }

    private void showSettings() {
        page = null;
        inSettings = true;
        createScreen("Appearance", "Choose a color palette", false);
        for (final DevKitTheme option : DevKitTheme.values()) {
            LinearLayout card = ui.card();
            card.setBackground(ui.ripple(
                    option == theme ? theme.selected : theme.panel, theme.border, 16
            ));
            card.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout line = ui.row();
            View palette = new View(this);
            palette.setBackground(ui.shape(option.fill, option.border, 13));
            line.addView(palette, new LinearLayout.LayoutParams(ui.dp(50), ui.dp(50)));
            LinearLayout description = ui.column();
            ui.add(description, ui.text(option.label, 18, theme.text, true), 0);
            ui.add(description, ui.text(option.description, 13, theme.muted, false), 5);
            ui.weighted(line, description, 12);
            TextView choice = ui.text(option == theme ? "✓" : "›", 24, theme.accent, true);
            line.addView(choice);
            ui.add(card, line, 0);
            card.setContentDescription(option.label
                    + (option == theme ? ", selected" : ", select theme"));
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    theme = option;
                    prefs.edit().putString(DevKitTheme.KEY, option.id).apply();
                    showSettings();
                }
            });
            ui.add(body, card, 10);
        }
        ui.add(body, ui.text("Theme choice is saved locally.", 13,
                theme.muted, false), 16);
    }

    void execute(final ToolPage source, final ToolPage.Job job) {
        if (page != source || destroyed) return;
        cancelWork();
        final long token = ++generation;
        source.busy();
        ThreadPoolExecutor executor = source.spec == ToolSpec.REGEX
                ? regexWorker : source.spec == ToolSpec.HASH ? hashWorker : worker;
        try {
            pending = executor.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        final ToolPage.Result result = job.run();
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (isCurrent(source, token)) {
                                    clearTimeout();
                                    source.complete(result);
                                }
                            }
                        });
                    } catch (final Exception error) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (isCurrent(source, token)) {
                                    clearTimeout();
                                    source.fail(message(error));
                                }
                            }
                        });
                    }
                }
            });
        } catch (RejectedExecutionException error) {
            source.fail("Worker busy. Try again after the current operation.");
            return;
        }
        // Give small tools a bounded UI wait. A provider can block in read(),
        // so file checksums have a longer timeout and do not run on the UI thread.
        timeout = new Runnable() {
            @Override
            public void run() {
                if (isCurrent(source, token)) {
                    cancelWork();
                    source.fail("Operation timed out. Try with smaller input.");
                }
            }
        };
        mainHandler.postDelayed(timeout, source.spec == ToolSpec.HASH ? 120000 : 5000);
    }

    private boolean isCurrent(ToolPage source, long token) {
        return !destroyed && page == source && generation == token;
    }

    private static String message(Exception exception) {
        if (exception instanceof CharacterCodingException) {
            return "Decoded data is not valid UTF-8. Use Decode as hex.";
        }
        String message = exception.getMessage();
        return message == null || message.isEmpty()
                ? "The operation could not be completed." : message;
    }

    private void clearTimeout() {
        if (timeout != null) {
            mainHandler.removeCallbacks(timeout);
            timeout = null;
        }
    }

    private void cancelWork() {
        generation++;
        clearTimeout();
        if (pending != null) {
            pending.cancel(true);
            pending = null;
        }
        worker.purge();
        regexWorker.purge();
        hashWorker.purge();
    }

    void chooseFile() {
        Intent request = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        request.setType("*/*");
        request.addCategory(Intent.CATEGORY_OPENABLE);
        request.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(request, PICK_FILE);
        } catch (ActivityNotFoundException error) {
            if (page != null) page.fail("No document picker is available.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && resultCode == RESULT_OK
                && data != null && page != null && page.spec == ToolSpec.HASH) {
            page.fileChosen(data.getData());
        }
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus == null) return;
        InputMethodManager manager = (InputMethodManager) getSystemService(
                Context.INPUT_METHOD_SERVICE
        );
        if (manager != null) {
            manager.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        if (page == null && !inSettings) showHome();
    }

    @Override
    public void onBackPressed() {
        if (page != null || inSettings) showHome();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        cancelWork();
        worker.shutdownNow();
        regexWorker.shutdownNow();
        hashWorker.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

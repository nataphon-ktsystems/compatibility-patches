package cc.ktsystems.compatibility.azar;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Private runtime settings. No component registration, root shell, or overlay permission. */
public final class ClientFilterSettings {
    private static final String PREFS = "cc.ktsystems.compatibility.client_filter";
    private static final String KEY = "debug_feedback";
    private static final String ENTRY_TAG = "cc.ktsystems.compatibility.settings_entry";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static volatile Context context;
    private static volatile int mode;
    private static SharedPreferences preferences;
    private static long revision;
    private static WeakReference<RadioGroup> visibleChoices = new WeakReference<>(null);
    private static Toast lastToast;
    private static long lastToastAt;

    public static synchronized void initialize(Context owner) {
        if (context != null) return;
        context = owner.getApplicationContext();
        IO.execute(() -> {
            SharedPreferences loaded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            int saved = loaded.getInt(KEY, 0);
            synchronized (ClientFilterSettings.class) {
                preferences = loaded;
                if (revision == 0) mode = valid(saved);
            }
            MAIN.post(ClientFilterSettings::refreshChoices);
        });
    }

    public static int mode() { return mode; }
    private static int valid(int value) { return value >= 0 && value <= 2 ? value : 0; }

    private static void save(int value) {
        final int selected = valid(value);
        synchronized (ClientFilterSettings.class) {
            mode = selected;
            revision++;
        }
        IO.execute(() -> preferences.edit().putInt(KEY, selected).apply());
        if (selected == 0 && lastToast != null) lastToast.cancel();
    }

    private static void refreshChoices() {
        RadioGroup group = visibleChoices.get();
        if (group == null || !group.isAttachedToWindow()) return;
        group.check(group.getChildAt(mode).getId());
    }

    public static void install(Activity activity) {
        initialize(activity);
        activity.getWindow().getDecorView().post(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            FrameLayout content = activity.findViewById(android.R.id.content);
            if (content == null || content.findViewWithTag(ENTRY_TAG) != null) return;
            LinearLayout host = new LinearLayout(activity);
            host.setOrientation(LinearLayout.VERTICAL);
            host.setTag(ENTRY_TAG);
            FrameLayout original = new FrameLayout(activity);
            while (content.getChildCount() > 0) {
                View child = content.getChildAt(0);
                content.removeViewAt(0);
                original.addView(child);
            }
            host.addView(original, new LinearLayout.LayoutParams(-1, 0, 1));
            LinearLayout footer = new LinearLayout(activity);
            footer.setPadding(dp(activity, 16), dp(activity, 4), dp(activity, 16), dp(activity, 4));
            Button entry = new Button(activity);
            entry.setText("Client filter settings");
            entry.setAllCaps(false);
            entry.setMinHeight(dp(activity, 48));
            entry.setOnClickListener(view -> show(activity));
            footer.addView(entry, new LinearLayout.LayoutParams(-1, -2));
            footer.setOnApplyWindowInsetsListener((view, insets) -> {
                int bottom = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
                view.setPadding(dp(activity, 16), dp(activity, 4), dp(activity, 16), bottom + dp(activity, 4));
                return insets;
            });
            host.addView(footer, new LinearLayout.LayoutParams(-1, -2));
            content.addView(host, new FrameLayout.LayoutParams(-1, -1));
            footer.requestApplyInsets();
            if (activity.getIntent().getBooleanExtra("cc.ktsystems.compatibility.OPEN_SETTINGS", false)) {
                activity.getIntent().removeExtra("cc.ktsystems.compatibility.OPEN_SETTINGS");
                show(activity);
            }
        });
    }

    public static void show(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        initialize(activity);
        Dialog dialog = new Dialog(activity, android.R.style.Theme_DeviceDefault_DayNight);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Context themed = dialog.getContext();
        LinearLayout page = new LinearLayout(themed);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(activity, 20), 0, dp(activity, 20), 0);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            view.setPadding(bars.left + dp(activity, 20), bars.top,
                    bars.right + dp(activity, 20), bars.bottom + dp(activity, 16));
            return insets;
        });
        LinearLayout header = new LinearLayout(themed);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back = new ImageButton(themed);
        back.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
        back.setContentDescription("Close client filter settings");
        back.setBackgroundColor(Color.TRANSPARENT);
        back.setOnClickListener(view -> dialog.dismiss());
        header.addView(back, new LinearLayout.LayoutParams(dp(activity, 48), dp(activity, 56)));
        TextView title = text(themed, "Client filter settings", 22);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(header);
        ScrollView scroll = new ScrollView(themed);
        LinearLayout body = new LinearLayout(themed);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(text(themed, "Debug feedback", 20));
        body.addView(text(themed, "Choose what appears while matching. Changes apply immediately.", 16));
        RadioGroup choices = new RadioGroup(themed);
        String[] labels = {"Off", "Summary", "Every candidate"};
        for (String label : labels) {
            RadioButton radio = new RadioButton(themed);
            radio.setId(View.generateViewId());
            radio.setText(label);
            radio.setTextSize(18);
            radio.setMinHeight(dp(activity, 56));
            choices.addView(radio, new RadioGroup.LayoutParams(-1, -2));
        }
        choices.check(choices.getChildAt(mode).getId());
        choices.setOnCheckedChangeListener((group, id) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == id && mode != i) save(i);
            }
        });
        visibleChoices = new WeakReference<>(choices);
        body.addView(choices);
        body.addView(text(themed, "Summary shows progress every five skips, accepted matches, and stop reasons. Every candidate also shows each rejection and its timing.", 16));
        Button preview = new Button(themed);
        preview.setText("Test feedback");
        preview.setAllCaps(false);
        preview.setMinHeight(dp(activity, 48));
        preview.setOnClickListener(view -> feedback("Preview: searching · 5 skipped · 6.2 s", true));
        body.addView(preview);
        body.addView(text(themed, "Saved privately on this device. Feedback contains no names, profile IDs, or request details. This setting does not change matching or start a call.", 14));
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog.setContentView(page);
        dialog.setOnDismissListener(ignored -> {
            if (visibleChoices.get() == choices) visibleChoices.clear();
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) window.setLayout(-1, -1);
        page.requestApplyInsets();
    }

    public static void feedback(String message, boolean important) {
        if (context == null) return;
        MAIN.post(() -> {
            long now = android.os.SystemClock.elapsedRealtime();
            if (!important && now - lastToastAt < 1000) return;
            if (lastToast != null) lastToast.cancel();
            lastToast = Toast.makeText(context, message, Toast.LENGTH_SHORT);
            lastToast.show();
            lastToastAt = now;
        });
    }

    private static TextView text(Context context, String value, int size) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setPadding(0, dp(context, 12), 0, dp(context, 12));
        return view;
    }
    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}

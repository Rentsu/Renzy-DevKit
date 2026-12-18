package com.renzy.devkit;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

final class DevKitUi {
    final Context context;
    final DevKitTheme theme;

    DevKitUi(Context context, DevKitTheme theme) {
        this.context = context;
        this.theme = theme;
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    GradientDrawable shape(int fill, int border, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        if (border != 0) drawable.setStroke(dp(1), border);
        return drawable;
    }

    RippleDrawable ripple(int fill, int border, int radius) {
        return new RippleDrawable(
                ColorStateList.valueOf(theme.light ? 0x16000000 : 0x26ffffff),
                shape(fill, border, radius),
                null
        );
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout row() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    void add(LinearLayout parent, View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(top);
        parent.addView(view, params);
    }

    void weighted(LinearLayout parent, View view, int left) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        params.leftMargin = dp(left);
        parent.addView(view, params);
    }

    void weightedTile(LinearLayout parent, View view, int left) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f
        );
        params.leftMargin = dp(left);
        parent.addView(view, params);
    }

    ImageView icon(int resource, int tint) {
        ImageView image = new ImageView(context);
        image.setImageResource(resource);
        image.setImageTintList(ColorStateList.valueOf(tint));
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    ImageView toolIcon(ToolSpec tool) {
        final int resource;
        switch (tool) {
            case JSON: resource = R.drawable.ic_json; break;
            case BASE64: resource = R.drawable.ic_base64; break;
            case REGEX: resource = R.drawable.ic_regex; break;
            case NUMBER: resource = R.drawable.ic_number; break;
            case DIFF: resource = R.drawable.ic_diff; break;
            case HASH: resource = R.drawable.ic_hash; break;
            case UUID: resource = R.drawable.ic_uuid; break;
            case COLOR: resource = R.drawable.ic_color; break;
            case URL: resource = R.drawable.ic_url; break;
            case TIMESTAMP: resource = R.drawable.ic_timestamp; break;
            case JWT: resource = R.drawable.ic_jwt; break;
            case HTML: resource = R.drawable.ic_html; break;
            case INSPECT: resource = R.drawable.ic_inspect; break;
            case HEX: resource = R.drawable.ic_hex; break;
            default: throw new IllegalArgumentException("Unknown tool");
        }
        ImageView image = icon(resource, theme.accent);
        image.setBackground(shape(theme.selected, 0, 12));
        image.setPadding(dp(10), dp(10), dp(10), dp(10));
        return image;
    }

    ImageButton iconButton(int resource, String label) {
        ImageButton button = new ImageButton(context);
        button.setImageResource(resource);
        button.setImageTintList(ColorStateList.valueOf(theme.accent));
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setBackground(ripple(theme.panel, theme.border, 13));
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        button.setMinimumWidth(dp(48));
        button.setMinimumHeight(dp(48));
        button.setContentDescription(label);
        button.setTooltipText(label);
        button.setFocusable(true);
        button.setElevation(0);
        button.setStateListAnimator(null);
        return button;
    }

    Drawable tintedIcon(int resource, int color, int size) {
        Drawable drawable = context.getDrawable(resource).mutate();
        drawable.setTint(color);
        drawable.setBounds(0, 0, dp(size), dp(size));
        return drawable;
    }

    EditText searchInput(String hint) {
        EditText field = input(hint, 1, 80, false);
        field.setCompoundDrawablesRelative(
                tintedIcon(R.drawable.ic_search, theme.muted, 20),
                null, null, null
        );
        field.setCompoundDrawablePadding(dp(10));
        field.setMinimumHeight(dp(48));
        return field;
    }

    TextView text(String text, float size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        view.setLineSpacing(dp(3), 1f);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    TextView label(String text) {
        return text(text, 13, theme.muted, true);
    }

    LinearLayout card() {
        LinearLayout view = column();
        view.setPadding(dp(16), dp(16), dp(16), dp(16));
        view.setBackground(shape(theme.panel, theme.border, 18));
        return view;
    }

    Button button(String title, boolean primary) {
        Button button = new Button(context);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTextColor(primary ? theme.ink : theme.accent);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(48));
        button.setMinHeight(dp(48));
        button.setPadding(dp(15), dp(9), dp(15), dp(9));
        button.setBackground(ripple(primary ? theme.fill : theme.panel,
                primary ? 0 : theme.border, 13));
        button.setElevation(0);
        button.setStateListAnimator(null);
        return button;
    }

    EditText input(String hint, int lines, int maxChars, boolean mono) {
        EditText view = new EditText(context);
        view.setHint(hint);
        view.setHintTextColor(theme.muted);
        view.setTextColor(theme.text);
        view.setTextSize(15);
        view.setBackground(shape(theme.panel, theme.border, 13));
        view.setPadding(dp(14), dp(12), dp(14), dp(12));
        view.setGravity((lines == 1 ? Gravity.CENTER_VERTICAL : Gravity.TOP)
                | Gravity.START);
        view.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | (lines > 1 ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        view.setSingleLine(lines == 1);
        if (lines == 1) view.setMinimumHeight(dp(48));
        view.setMinLines(lines);
        view.setMaxLines(lines == 1 ? 1 : Math.max(lines, 8));
        view.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxChars)});
        if (mono) view.setTypeface(Typeface.MONOSPACE);
        return view;
    }

    CheckBox check(String title) {
        CheckBox check = new CheckBox(context);
        check.setText(title);
        check.setTextColor(theme.text);
        check.setTextSize(14);
        check.setButtonTintList(ColorStateList.valueOf(theme.accent));
        check.setMinHeight(dp(48));
        return check;
    }

    Spinner choice(String[] options, int selection) {
        Spinner spinner = new Spinner(context, Spinner.MODE_DROPDOWN);
        spinner.setBackground(shape(theme.panel, theme.border, 12));
        spinner.setPadding(dp(12), 0, dp(12), 0);
        spinner.setMinimumHeight(dp(48));
        spinner.setPopupBackgroundDrawable(shape(theme.panel, theme.border, 10));
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                context, android.R.layout.simple_spinner_item, options
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView label = text(getItem(position), 14, theme.text, true);
                label.setMinHeight(dp(48));
                label.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                label.setCompoundDrawablesRelative(null, null,
                        tintedIcon(R.drawable.ic_chevron_down, theme.muted, 20),
                        null);
                label.setCompoundDrawablePadding(dp(10));
                return label;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView label = text(getItem(position), 15, theme.text, false);
                label.setBackgroundColor(theme.panel);
                label.setPadding(dp(14), dp(13), dp(14), dp(13));
                label.setMinHeight(dp(48));
                return label;
            }
        };
        spinner.setAdapter(adapter);
        spinner.setSelection(selection);
        return spinner;
    }
}

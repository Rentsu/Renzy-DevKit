package com.renzy.devkit;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.SeekBar;
import android.content.res.ColorStateList;
import java.util.Locale;
import android.widget.TextView;
import android.graphics.Typeface;

import java.io.InputStream;

/** Owns one tool's inputs and captures their values before background work. */
final class ToolPage {
    interface Job {
        Result run() throws Exception;
    }

    static final class Result {
        final String text;
        final Integer color;

        Result(String text) {
            this(text, null);
        }

        Result(String text, Integer color) {
            this.text = text;
            this.color = color;
        }
    }

    final MainActivity activity;
    final DevKitUi ui;
    final ToolSpec spec;
    final LinearLayout body;
    private TextView status;
    private TextView output;
    private View swatch;
    private ImageButton copy;
    private Button hashFile;
    private Uri selectedFile;
    private String resultText = "";

    ToolPage(MainActivity activity, LinearLayout body, ToolSpec spec) {
        this.activity = activity;
        this.ui = activity.ui;
        this.body = body;
        this.spec = spec;
    }

    void build() {
        LinearLayout panel = ui.card();
        ui.add(body, panel, 0);
        if (spec.nativeTool && !NativeCore.available()) {
            ui.add(panel, ui.text("Native engine unavailable in this build.",
                    14, ui.theme.error, true), 0);
        }
        switch (spec) {
            case JSON: createJson(panel); break;
            case BASE64: createBase64(panel); break;
            case REGEX: createRegex(panel); break;
            case NUMBER: createNumber(panel); break;
            case DIFF: createDiff(panel); break;
            case HASH: createHash(panel); break;
            case UUID: createUuid(panel); break;
            case COLOR: createColor(panel); break;
            case URL: createExtra(panel); break;
            case TIMESTAMP: createExtra(panel); break;
            case JWT: createExtra(panel); break;
            case HTML: createExtra(panel); break;
            case INSPECT: createExtra(panel); break;
            case HEX: createExtra(panel); break;
            default: throw new IllegalArgumentException("Unknown tool");
        }
        buildOutput();
    }

    private EditText field(LinearLayout panel, String label, String hint,
                           int lines, int limit, boolean mono) {
        ui.add(panel, ui.label(label), 12);
        EditText edit = ui.input(hint, lines, limit, mono);
        ui.add(panel, edit, 7);
        return edit;
    }

    private Spinner selector(LinearLayout panel, String label, String[] options,
                             int selected) {
        ui.add(panel, ui.label(label), 12);
        Spinner spinner = ui.choice(options, selected);
        ui.add(panel, spinner, 7);
        return spinner;
    }

    private Button action(LinearLayout panel, String title, boolean primary,
                          View.OnClickListener listener) {
        Button button = ui.button(title, primary);
        button.setOnClickListener(listener);
        ui.add(panel, button, 14);
        return button;
    }

    private void perform(Job job) {
        activity.execute(this, job);
    }

    private void createJson(LinearLayout panel) {
        final EditText input = field(panel, "JSON", "{\"name\":\"Renzy\"}", 5, 65536, true);
        final Spinner mode = selector(panel, "Action",
                new String[]{"Pretty print", "Minify", "Validate"}, 0);
        action(panel, "Process JSON", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String text = input.getText().toString();
                final int choice = mode.getSelectedItemPosition();
                perform(new Job() {
                    @Override
                    public Result run() {
                        String formatted = JsonFormatter.format(text, choice == 0);
                        return new Result(choice == 2 ? "Valid JSON" : formatted);
                    }
                });
            }
        });
    }

    private void createBase64(LinearLayout panel) {
        final EditText input = field(panel, "Input", "Text or Base64", 5, 262144, true);
        final Spinner mode = selector(panel, "Action",
                new String[]{"Encode text", "Decode as UTF-8", "Decode as hex"}, 0);
        final Spinner alphabet = selector(panel, "Alphabet",
                new String[]{"Standard (padded)", "URL-safe (unpadded)"}, 0);
        action(panel, "Convert Base64", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String text = input.getText().toString();
                final boolean url = alphabet.getSelectedItemPosition() == 1;
                final int choice = mode.getSelectedItemPosition();
                perform(new Job() {
                    @Override
                    public Result run() throws Exception {
                        if (choice == 2) {
                            return new Result(NativeCore.decodeBase64Hex(text, url));
                        }
                        return new Result(NativeCore.base64(text, choice == 1, url));
                    }
                });
            }
        });
    }

    private void createRegex(LinearLayout panel) {
        final EditText pattern = field(panel, "Regular expression", "\\b[a-z]+\\b",
                1, 256, true);
        final EditText input = field(panel, "Test text", "Enter text to search",
                5, 16384, true);
        final CheckBox ignore = ui.check("Ignore case");
        final CheckBox lines = ui.check("Multiline anchors");
        ui.add(panel, ignore, 8);
        ui.add(panel, lines, 0);
        action(panel, "Find matches", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String expression = pattern.getText().toString();
                final String text = input.getText().toString();
                final boolean caseFlag = ignore.isChecked();
                final boolean lineFlag = lines.isChecked();
                perform(new Job() {
                    @Override
                    public Result run() {
                        return new Result(JavaTools.regex(expression, text, caseFlag, lineFlag));
                    }
                });
            }
        });
    }

    private void createNumber(LinearLayout panel) {
        final EditText input = field(panel, "Integer", "2048", 2, 272, true);
        final String[] names = new String[35];
        for (int base = 2; base <= 36; base++) {
            String name = "Base " + base;
            if (base == 2) name = "Binary (2)";
            else if (base == 8) name = "Octal (8)";
            else if (base == 10) name = "Decimal (10)";
            else if (base == 16) name = "Hexadecimal (16)";
            names[base - 2] = name;
        }
        final Spinner from = selector(panel, "Input base", names, 8);
        final Spinner to = selector(panel, "Output base", names, 14);
        action(panel, "Convert number", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String value = input.getText().toString();
                final int first = from.getSelectedItemPosition() + 2;
                final int last = to.getSelectedItemPosition() + 2;
                perform(new Job() {
                    @Override
                    public Result run() throws Exception {
                        return new Result(NativeCore.convertNumber(value, first, last));
                    }
                });
            }
        });
    }

    private void createDiff(LinearLayout panel) {
        final EditText before = field(panel, "Original text", "Before",
                4, 131072, true);
        final EditText after = field(panel, "Updated text", "After",
                4, 131072, true);
        ui.add(panel, ui.text("Limit: 400 lines per text.", 12,
                ui.theme.muted, false), 8);
        action(panel, "Compare text", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String first = before.getText().toString();
                final String second = after.getText().toString();
                perform(new Job() {
                    @Override
                    public Result run() throws Exception {
                        return new Result(NativeCore.compare(first, second));
                    }
                });
            }
        });
    }

    private void createHash(LinearLayout panel) {
        final String[] algorithms = {"SHA-256", "SHA-512", "SHA-1"};
        final Spinner selected = selector(panel, "Algorithm", algorithms, 0);
        final EditText input = field(panel, "Text", "Enter text to hash",
                4, 131072, true);
        action(panel, "Hash text", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String text = input.getText().toString();
                final String algorithm = algorithms[selected.getSelectedItemPosition()];
                perform(new Job() {
                    @Override
                    public Result run() throws Exception {
                        return new Result(JavaTools.digestText(text, algorithm));
                    }
                });
            }
        });
        action(panel, "Choose local file", false, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activity.chooseFile();
            }
        });
        hashFile = action(panel, "Hash selected file", false, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final Uri uri = selectedFile;
                final String algorithm = algorithms[selected.getSelectedItemPosition()];
                if (uri == null) return;
                perform(new Job() {
                    @Override
                    public Result run() throws Exception {
                        try (InputStream stream = activity.getContentResolver()
                                .openInputStream(uri)) {
                            if (stream == null) {
                                throw new IllegalArgumentException("Cannot read selected file.");
                            }
                            return new Result(JavaTools.digestStream(stream, algorithm));
                        }
                    }
                });
            }
        });
        hashFile.setEnabled(false);
        hashFile.setAlpha(0.5f);
    }

    private void createUuid(LinearLayout panel) {
        final EditText count = field(panel, "Count (1–100)", "1", 1, 3, false);
        count.setInputType(InputType.TYPE_CLASS_NUMBER);
        count.setText("1");
        action(panel, "Generate UUIDs", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String value = count.getText().toString();
                perform(new Job() {
                    @Override
                    public Result run() {
                        return new Result(JavaTools.uuids(Integer.parseInt(value)));
                    }
                });
            }
        });
    }

    private void createColor(LinearLayout panel) {
        final EditText input = field(panel, "Color value", "#B8FF5C or 184,255,92",
                1, 32, true);
        input.setText("#B8FF5C");
        final SeekBar[] channels = new SeekBar[3];
        final String[] names = {"Red", "Green", "Blue"};
        final int[] initial = {184, 255, 92};
        final int[] tints = {0xffe65b65, 0xff62b970, 0xff5296e8};
        final TextView[] labels = new TextView[3];
        for (int index = 0; index < channels.length; index++) {
            final int channel = index;
            labels[index] = ui.label(names[index] + " · " + initial[index]);
            ui.add(panel, labels[index], 10);
            SeekBar slider = new SeekBar(activity);
            slider.setMax(255);
            slider.setProgress(initial[index]);
            slider.setProgressTintList(ColorStateList.valueOf(tints[index]));
            slider.setThumbTintList(ColorStateList.valueOf(tints[index]));
            channels[index] = slider;
            ui.add(panel, slider, 2);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    labels[channel].setText(names[channel] + " · " + value);
                    if (fromUser) {
                        String hex = String.format(Locale.US, "#%02X%02X%02X",
                                channels[0].getProgress(), channels[1].getProgress(),
                                channels[2].getProgress());
                        input.setText(hex);
                        JavaTools.ColorValue color = JavaTools.color(hex);
                        complete(new Result(color.description, color.argb));
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar bar) {
                    // No action necessary.
                }

                @Override
                public void onStopTrackingTouch(SeekBar bar) {
                    // Result is already updated.
                }
            });
        }
        action(panel, "Convert color", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                try {
                    JavaTools.ColorValue value = JavaTools.color(input.getText().toString());
                    channels[0].setProgress((value.argb >>> 16) & 255);
                    channels[1].setProgress((value.argb >>> 8) & 255);
                    channels[2].setProgress(value.argb & 255);
                    complete(new Result(value.description, value.argb));
                } catch (IllegalArgumentException error) {
                    fail(error.getMessage());
                }
            }
        });
    }

    private void createExtra(LinearLayout panel) {
        final String[] modes;
        switch (spec) {
            case URL:
                modes = new String[]{"Encode component", "Decode component"};
                break;
            case TIMESTAMP:
                modes = new String[]{"Seconds to UTC", "Milliseconds to UTC",
                        "UTC to seconds", "UTC to milliseconds"};
                break;
            case HTML:
                modes = new String[]{"Escape", "Unescape"};
                break;
            case HEX:
                modes = new String[]{"Text to hex", "Hex to UTF-8"};
                break;
            default:
                modes = new String[]{"Inspect"};
        }
        final EditText input = field(panel, "Input",
                spec == ToolSpec.TIMESTAMP ? "0 or ISO-8601 UTC date" : "Enter input",
                5, spec == ToolSpec.HEX ? 393216 : 131072, true);
        final Spinner mode = selector(panel, "Action", modes, 0);
        if (spec == ToolSpec.JWT) {
            ui.add(panel, ui.text("Inspection only. Signatures are not verified.",
                    12, ui.theme.muted, false), 8);
        }
        action(panel, "Process input", true, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String text = input.getText().toString();
                final int choice = mode.getSelectedItemPosition();
                perform(new Job() {
                    @Override
                    public Result run() throws Exception {
                        switch (spec) {
                            case URL: return new Result(ExtraTools.url(text, choice == 1));
                            case TIMESTAMP: return new Result(ExtraTools.timestamp(text, choice));
                            case JWT: return new Result(ExtraTools.jwt(text));
                            case HTML: return new Result(ExtraTools.html(text, choice == 0));
                            case INSPECT: return new Result(NativeCore.inspect(text));
                            case HEX: return new Result(NativeCore.hex(text, choice == 1));
                            default: throw new IllegalArgumentException("Unknown tool");
                        }
                    }
                });
            }
        });
    }

    private void buildOutput() {
        LinearLayout panel = ui.card();
        ui.add(body, panel, 16);
        LinearLayout heading = ui.row();
        TextView title = ui.text("Result", 19, ui.theme.text, true);
        ui.weighted(heading, title, 0);
        copy = ui.iconButton(R.drawable.ic_copy, "Copy result");
        copy.setEnabled(false);
        copy.setAlpha(0.5f);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ClipboardManager manager = (ClipboardManager) activity.getSystemService(
                        Context.CLIPBOARD_SERVICE
                );
                if (manager != null) {
                    try {
                        manager.setPrimaryClip(
                                ClipData.newPlainText("DevKit result", resultText)
                        );
                        status.setText("Copied");
                    } catch (RuntimeException error) {
                        status.setText("Could not copy. Select text to copy a smaller portion.");
                    }
                }
            }
        });
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(
                ui.dp(48), ui.dp(48)
        );
        copyParams.leftMargin = ui.dp(8);
        heading.addView(copy, copyParams);
        ui.add(panel, heading, 0);
        status = ui.text("Ready", 13, ui.theme.muted, false);
        ui.add(panel, status, 10);
        swatch = new View(activity);
        swatch.setVisibility(View.GONE);
        panel.addView(swatch, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(84)
        ));
        output = ui.text("Your result will appear here.", 14, ui.theme.muted, false);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextIsSelectable(true);
        output.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        output.setBackground(ui.shape(ui.theme.raised, 0, 10));
        ui.add(panel, output, 10);
    }

    void busy() {
        status.setText("Processing…");
        status.setTextColor(ui.theme.muted);
        copy.setEnabled(false);
        copy.setAlpha(0.5f);
        swatch.setVisibility(View.GONE);
        resultText = "";
        output.setText("");
    }

    void complete(Result result) {
        status.setText("Done");
        status.setTextColor(ui.theme.success);
        output.setTextColor(ui.theme.text);
        resultText = result.text;
        output.setText(result.text.isEmpty() ? "(empty result)" : result.text);
        copy.setEnabled(true);
        copy.setAlpha(1f);
        if (result.color != null) {
            swatch.setBackground(ui.shape(result.color, ui.theme.border, 12));
            swatch.setVisibility(View.VISIBLE);
        }
    }

    void fail(String message) {
        swatch.setVisibility(View.GONE);
        status.setText("Could not complete");
        status.setTextColor(ui.theme.error);
        output.setTextColor(ui.theme.text);
        output.setText(message);
        resultText = "";
        copy.setEnabled(false);
        copy.setAlpha(0.5f);
    }

    void fileChosen(Uri uri) {
        selectedFile = uri;
        if (hashFile != null) {
            hashFile.setEnabled(uri != null);
            hashFile.setAlpha(uri == null ? 0.5f : 1f);
        }
        status.setText(uri == null ? "No file selected" : "File ready to hash");
    }
}

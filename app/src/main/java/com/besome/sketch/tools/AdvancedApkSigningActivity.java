package com.besome.sketch.tools;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import com.android.apksig.ApkVerifier;

import mod.alucard.tn.apksigner.ApkSigningEngine;

public class AdvancedApkSigningActivity extends BaseAppCompatActivity {

    private static final int PICK_APK = 101;
    private static final int PICK_KEYSTORE = 102;

    private File selectedApk;
    private File selectedKeystore;
    private File lastOutputApk;

    private TextView apkPathText;
    private TextView keystorePathText;
    private TextView logText;

    private EditText aliasInput;
    private EditText storePasswordInput;
    private EditText keyPasswordInput;

    private CheckBox v1Check;
    private CheckBox v2Check;
    private CheckBox v3Check;
    private CheckBox v4Check;

    private Button signButton;
    private Button verifyButton;

    private int backgroundColor = Color.rgb(15, 17, 32);
    private int cardColor = Color.rgb(29, 32, 53);
    private int accentColor = Color.rgb(145, 75, 255);
    private int primaryText = Color.WHITE;
    private int secondaryText = Color.rgb(174, 180, 205);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buildScreen();
        appendLog("Advanced APK Signing ready.");
        appendLog("Select an APK and a compatible keystore to begin.");
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(backgroundColor);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(28));

        scroll.addView(root);
        setContentView(scroll);

        TextView back = text("‹  Back", 16, accentColor, false);
        back.setPadding(0, dp(4), 0, dp(14));
        back.setOnClickListener(v -> finish());
        root.addView(back);

        TextView heading = text("Advanced APK Signing", 25, primaryText, true);
        root.addView(heading);

        TextView subtitle = text(
                "Sign and verify APK files using Android APK Signature Schemes.",
                13, secondaryText, false
        );
        subtitle.setPadding(0, dp(7), 0, dp(18));
        root.addView(subtitle);

        LinearLayout apkCard = card(root, "1. Select APK");

        apkPathText = text("No APK selected", 12, secondaryText, false);
        apkPathText.setPadding(0, dp(8), 0, dp(10));
        apkCard.addView(apkPathText);

        Button apkButton = button("Choose APK");
        apkButton.setOnClickListener(v -> pickFile(PICK_APK));
        apkCard.addView(apkButton);

        LinearLayout keyCard = card(root, "2. Keystore");

        keystorePathText = text("No keystore selected", 12, secondaryText, false);
        keystorePathText.setPadding(0, dp(8), 0, dp(10));
        keyCard.addView(keystorePathText);

        Button keyButton = button("Choose JKS / BKS Keystore");
        keyButton.setOnClickListener(v -> pickFile(PICK_KEYSTORE));
        keyCard.addView(keyButton);

        aliasInput = editText("Key alias");
        keyCard.addView(aliasInput);

        storePasswordInput = editText("Keystore password");
        storePasswordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        keyCard.addView(storePasswordInput);

        keyPasswordInput = editText("Private key password");
        keyPasswordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        keyCard.addView(keyPasswordInput);

        LinearLayout schemeCard = card(root, "3. Signature schemes");

        v1Check = checkBox("V1 — JAR signature", true);
        v2Check = checkBox("V2 — APK Signature Scheme v2", true);
        v3Check = checkBox("V3 — APK Signature Scheme v3", true);
        v4Check = checkBox("V4 — Incremental installation (.idsig)", false);

        schemeCard.addView(v1Check);
        schemeCard.addView(v2Check);
        schemeCard.addView(v3Check);
        schemeCard.addView(v4Check);

        TextView warning = text(
                "V4 creates an additional .idsig file. V4 requires a compatible APK signature configuration.",
                12, secondaryText, false
        );
        warning.setPadding(0, dp(10), 0, 0);
        schemeCard.addView(warning);

        LinearLayout actionCard = card(root, "4. Actions");

        signButton = button("SIGN APK");
        signButton.setOnClickListener(v -> startSigning());
        actionCard.addView(signButton);

        verifyButton = button("VERIFY APK");
        verifyButton.setOnClickListener(v -> startVerification());
        LinearLayout.LayoutParams verifyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        );
        verifyParams.topMargin = dp(10);
        actionCard.addView(verifyButton, verifyParams);

        LinearLayout logCard = card(root, "Operation log");

        logText = text("", 12, secondaryText, false);
        logText.setTextIsSelectable(true);
        logText.setPadding(dp(10), dp(10), dp(10), dp(10));
        logText.setBackground(roundRect(Color.rgb(10, 12, 23), 10));
        logCard.addView(logText);

        TextView outputInfo = text(
                "Output location: Android/data/<app>/files/Download",
                11, secondaryText, false
        );
        outputInfo.setPadding(0, dp(12), 0, 0);
        root.addView(outputInfo);
    }

    private LinearLayout card(LinearLayout parent, String title) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(14), dp(14), dp(14), dp(14));
        container.setBackground(roundRect(cardColor, 16));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(14);
        parent.addView(container, params);

        TextView heading = text(title, 16, primaryText, true);
        container.addView(heading);

        return container;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private EditText editText(String hint) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setHint(hint);
        input.setHintTextColor(secondaryText);
        input.setTextColor(primaryText);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        input.setBackground(roundRect(Color.rgb(12, 15, 29), 10));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        );
        params.topMargin = dp(9);
        input.setLayoutParams(params);
        return input;
    }

    private CheckBox checkBox(String label, boolean checked) {
        CheckBox box = new CheckBox(this);
        box.setText(label);
        box.setTextSize(13);
        box.setTextColor(primaryText);
        box.setButtonTintList(
                android.content.res.ColorStateList.valueOf(accentColor)
        );
        box.setChecked(checked);
        return box;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(13);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(roundRect(accentColor, 12));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        );
        button.setLayoutParams(params);
        return button;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void pickFile(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        try {
            startActivityForResult(intent, requestCode);
        } catch (Exception e) {
            appendLog("Unable to open file picker: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != Activity.RESULT_OK || data == null ||
                data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        try {
            if (requestCode == PICK_APK) {
                selectedApk = copyToCache(uri, "selected-input.apk");
                apkPathText.setText(selectedApk.getAbsolutePath());
                appendLog("APK selected: " + selectedApk.getName());

            } else if (requestCode == PICK_KEYSTORE) {
                selectedKeystore = copyToCache(uri, "selected-keystore");
                keystorePathText.setText(selectedKeystore.getAbsolutePath());
                appendLog("Keystore selected.");
            }

        } catch (Exception e) {
            appendLog("File import failed: " + e.getMessage());
        }
    }

    private File copyToCache(Uri uri, String filename) throws Exception {
        File directory = new File(getCacheDir(), "apk_signing");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("Cannot create cache directory.");
        }

        File destination = new File(directory, filename);

        try (InputStream input = getContentResolver().openInputStream(uri);
             FileOutputStream output = new FileOutputStream(destination)) {

            if (input == null) {
                throw new IllegalStateException("Cannot read selected file.");
            }

            byte[] buffer = new byte[8192];
            int count;

            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            output.flush();
        }

        if (!destination.isFile() || destination.length() == 0) {
            throw new IllegalStateException("Selected file is empty.");
        }

        return destination;
    }

    private void startSigning() {
        if (selectedApk == null || !selectedApk.isFile()) {
            appendLog("ERROR: Select an APK first.");
            return;
        }

        if (selectedKeystore == null || !selectedKeystore.isFile()) {
            appendLog("ERROR: Select a keystore first.");
            return;
        }

        final File inputApk = selectedApk;
        final File inputKeystore = selectedKeystore;

        final String alias = aliasInput.getText().toString().trim();
        final String storePassword = storePasswordInput.getText().toString();
        final String keyPassword = keyPasswordInput.getText().toString();

        if (alias.isEmpty() || storePassword.isEmpty() || keyPassword.isEmpty()) {
            appendLog("ERROR: Enter alias and both passwords.");
            return;
        }

        final ApkSigningEngine.Options options = new ApkSigningEngine.Options();
        options.v1 = v1Check.isChecked();
        options.v2 = v2Check.isChecked();
        options.v3 = v3Check.isChecked();
        options.v4 = v4Check.isChecked();

        if (!options.v1 && !options.v2 && !options.v3) {
            appendLog("ERROR: Enable at least one of V1, V2 or V3.");
            return;
        }

        File outputDirectory = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (outputDirectory == null) {
            appendLog("ERROR: Download output directory unavailable.");
            return;
        }

        if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
            appendLog("ERROR: Cannot create output directory.");
            return;
        }

        String originalName = inputApk.getName();
        String baseName = originalName.toLowerCase(Locale.ROOT).endsWith(".apk")
                ? originalName.substring(0, originalName.length() - 4)
                : originalName;

        String timestamp = new SimpleDateFormat(
                "yyyyMMdd_HHmmss", Locale.US
        ).format(new Date());

        final File outputApk = new File(
                outputDirectory, baseName + "-signed-" + timestamp + ".apk"
        );

        final File idsigFile = new File(
                outputDirectory, baseName + "-signed-" + timestamp + ".idsig"
        );

        final String idsigPath = options.v4 ? idsigFile.getAbsolutePath() : null;

        setBusy(true);
        appendLog("Preparing signing operation...");

        new Thread(() -> {
            try {
                ApkSigningEngine.sign(
                        inputApk.getAbsolutePath(),
                        outputApk.getAbsolutePath(),
                        idsigPath,
                        inputKeystore.getAbsolutePath(),
                        storePassword,
                        alias,
                        keyPassword,
                        options,
                        message -> runOnUiThread(() -> appendLog(message))
                );

                runOnUiThread(() -> {
                    lastOutputApk = outputApk;
                    appendLog("SUCCESS: Signed APK created.");
                    appendLog(outputApk.getAbsolutePath());
                    if (options.v4) {
                        appendLog("IDSIG: " + idsigFile.getAbsolutePath());
                    }
                    setBusy(false);
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    appendLog("SIGNING FAILED: " + e.getMessage());
                    setBusy(false);
                });
            }
        }, "AdvancedApkSigning").start();
    }

    private void startVerification() {
        final File target = lastOutputApk != null && lastOutputApk.isFile()
                ? lastOutputApk : selectedApk;

        if (target == null || !target.isFile()) {
            appendLog("ERROR: Select an APK to verify.");
            return;
        }

        File possibleIdsig = new File(
                target.getAbsolutePath().replaceFirst("(?i)\\.apk$", ".idsig")
        );

        final String idsigPath = possibleIdsig.isFile()
                ? possibleIdsig.getAbsolutePath() : null;

        setBusy(true);
        appendLog("Starting verification: " + target.getName());

        new Thread(() -> {
            try {
                ApkVerifier.Result result = ApkSigningEngine.verify(
                        target.getAbsolutePath(),
                        idsigPath,
                        message -> runOnUiThread(() -> appendLog(message))
                );

                runOnUiThread(() -> {
                    appendLog(result.isVerified()
                            ? "SUCCESS: APK verification PASSED."
                            : "WARNING: APK verification FAILED.");
                    setBusy(false);
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    appendLog("VERIFICATION FAILED: " + e.getMessage());
                    setBusy(false);
                });
            }
        }, "AdvancedApkVerification").start();
    }

    private void setBusy(boolean busy) {
        signButton.setEnabled(!busy);
        verifyButton.setEnabled(!busy);
        signButton.setAlpha(busy ? 0.55f : 1f);
        verifyButton.setAlpha(busy ? 0.55f : 1f);
        signButton.setText(busy ? "PLEASE WAIT..." : "SIGN APK");
    }

    private void appendLog(String message) {
        if (logText == null) {
            return;
        }

        logText.append(message + "\n");

        if (logText.getParent() instanceof View) {
            ((View) logText.getParent()).post(() -> {
                if (logText.getLayout() != null) {
                    int scrollAmount = logText.getLayout().getLineTop(
                            logText.getLineCount()
                    ) - logText.getHeight();

                    if (scrollAmount > 0) {
                        logText.scrollTo(0, scrollAmount);
                    }
                }
            });
        }
    }
}

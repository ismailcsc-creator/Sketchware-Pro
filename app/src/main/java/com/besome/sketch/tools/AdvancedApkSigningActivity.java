package com.besome.sketch.tools;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.android.apksig.ApkVerifier;

import mod.alucard.tn.apksigner.ApkSigningEngine;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.interfaces.RSAKey;
import java.security.interfaces.ECKey;
import java.security.interfaces.DSAKey;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdvancedApkSigningActivity extends BaseAppCompatActivity {

    private static final int PICK_APK = 101;
    private static final int PICK_KEYSTORE = 102;
    private static final int SAVE_SIGNED_APK = 103;
    private static final int SHARE_SIGNED_APK = 104;

    private static final String HISTORY_PREFS = "apk_signing_history";
    private static final String HISTORY_KEY = "history";

    private File selectedApk;
    private File selectedKeystore;
    private File lastOutputApk;
    private File pendingExportFile;

    private Uri selectedApkUri;
    private Uri selectedKeystoreUri;

    private boolean busy = false;

    private TextView apkPathText;
    private TextView keystorePathText;
    private TextView logText;
    private TextView historyText;

    private EditText aliasInput;
    private EditText storePasswordInput;
    private EditText keyPasswordInput;

    private CheckBox v1Check;
    private CheckBox v2Check;
    private CheckBox v3Check;
    private CheckBox v4Check;

    private Button signButton;
    private Button verifyButton;

    private final int backgroundColor = Color.rgb(15, 17, 32);
    private final int cardColor = Color.rgb(29, 32, 53);
    private final int accentColor = Color.rgb(145, 75, 255);
    private final int primaryText = Color.WHITE;
    private final int secondaryText = Color.rgb(174, 180, 205);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buildScreen();
        loadHistory();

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

        TextView heading = text(
                "Advanced APK Signing",
                25,
                primaryText,
                true
        );
        root.addView(heading);

        TextView subtitle = text(
                "Sign, verify and inspect Android APK files.",
                13,
                secondaryText,
                false
        );
        subtitle.setPadding(0, dp(7), 0, dp(18));
        root.addView(subtitle);

        LinearLayout apkCard = card(root, "1. Select APK");

        apkPathText = text(
                "No APK selected",
                12,
                secondaryText,
                false
        );
        apkPathText.setPadding(0, dp(8), 0, dp(10));
        apkCard.addView(apkPathText);

        Button apkButton = button("Choose APK");
        apkButton.setOnClickListener(v -> pickFile(PICK_APK));
        apkCard.addView(apkButton);

        Button infoButton = button("INSPECT APK INFORMATION");
        addButton(apkCard, infoButton);
        infoButton.setOnClickListener(v -> inspectApk());

        LinearLayout keyCard = card(root, "2. Keystore");

        keystorePathText = text(
                "No keystore selected",
                12,
                secondaryText,
                false
        );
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
                "V4 creates an additional .idsig file. At least one of V1, V2 or V3 must be enabled.",
                12,
                secondaryText,
                false
        );
        warning.setPadding(0, dp(10), 0, 0);
        schemeCard.addView(warning);

        LinearLayout actionCard = card(root, "4. Actions");

        signButton = button("SIGN APK");
        signButton.setOnClickListener(v -> startSigning());
        actionCard.addView(signButton);

        verifyButton = button("VERIFY APK");
        verifyButton.setOnClickListener(v -> startVerification());
        addButton(actionCard, verifyButton);

        Button saveButton = button("SAVE SIGNED APK");
        saveButton.setOnClickListener(v -> exportSignedApk(false));
        addButton(actionCard, saveButton);

        Button shareButton = button("SHARE SIGNED APK");
        shareButton.setOnClickListener(v -> exportSignedApk(true));
        addButton(actionCard, shareButton);

        LinearLayout historyCard = card(root, "5. Signing history");

        historyText = text(
                "No signing history yet.",
                12,
                secondaryText,
                false
        );
        historyText.setTextIsSelectable(true);
        historyCard.addView(historyText);

        Button clearHistoryButton = button("CLEAR HISTORY");
        clearHistoryButton.setOnClickListener(v -> clearHistory());
        addButton(historyCard, clearHistoryButton);

        LinearLayout logCard = card(root, "Operation log");

        logText = text("", 12, secondaryText, false);
        logText.setTextIsSelectable(true);
        logText.setPadding(dp(10), dp(10), dp(10), dp(10));
        logText.setBackground(roundRect(Color.rgb(10, 12, 23), 10));
        logCard.addView(logText);

        TextView outputInfo = text(
                "Temporary signed APK files are stored in the app-specific Downloads directory. Use SAVE SIGNED APK to export them.",
                11,
                secondaryText,
                false
        );
        outputInfo.setPadding(0, dp(12), 0, 0);
        root.addView(outputInfo);
    }

    private void addButton(LinearLayout parent, Button button) {
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        params.topMargin = dp(10);
        parent.addView(button, params);
    }

    private LinearLayout card(LinearLayout parent, String title) {

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(14), dp(14), dp(14), dp(14));
        container.setBackground(roundRect(cardColor, 16));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(14);
        parent.addView(container, params);

        TextView heading = text(title, 16, primaryText, true);
        container.addView(heading);

        return container;
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {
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

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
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

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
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
        return (int) (
                value * getResources().getDisplayMetrics().density + 0.5f
        );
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
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == SAVE_SIGNED_APK ||
                requestCode == SHARE_SIGNED_APK) {

            if (resultCode != Activity.RESULT_OK ||
                    data == null ||
                    data.getData() == null) {

                appendLog("APK export cancelled.");
                pendingExportFile = null;
                return;
            }

            Uri destination = data.getData();

            try {
                exportFile(destination);

                if (requestCode == SAVE_SIGNED_APK) {
                    appendLog("SUCCESS: APK saved.");
                    appendLog("Destination: " + destination);
                    addHistory("APK exported: " + pendingExportFile.getName());

                } else {
                    appendLog("APK exported. Opening share menu...");

                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType(
                            "application/vnd.android.package-archive"
                    );

                    shareIntent.putExtra(
                            Intent.EXTRA_STREAM,
                            destination
                    );

                    shareIntent.setClipData(
                            android.content.ClipData.newUri(
                                    getContentResolver(),
                                    "Signed APK",
                                    destination
                            )
                    );

                    shareIntent.addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );

                    startActivity(Intent.createChooser(
                            shareIntent,
                            "Share signed APK"
                    ));

                    addHistory("APK shared: " + pendingExportFile.getName());
                }

            } catch (Exception e) {
                appendLog("APK export failed: " + e.getMessage());

            } finally {
                pendingExportFile = null;
            }

            return;
        }

        if (resultCode != Activity.RESULT_OK ||
                data == null ||
                data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        try {
            if (requestCode == PICK_APK) {

                selectedApk = copyToCache(
                        uri,
                        "selected-input.apk"
                );

                selectedApkUri = uri;
                lastOutputApk = null;

                apkPathText.setText(selectedApkUri.toString());

                appendLog("APK selected: " + selectedApk.getName());
                appendLog("Original APK URI: " + selectedApkUri);

            } else if (requestCode == PICK_KEYSTORE) {

                selectedKeystore = copyToCache(
                        uri,
                        "selected-keystore"
                );

                selectedKeystoreUri = uri;

                keystorePathText.setText(
                        selectedKeystoreUri.toString()
                );

                appendLog("Keystore selected.");
                appendLog("Original keystore URI: " + selectedKeystoreUri);
            }

        } catch (Exception e) {
            appendLog("File import failed: " + e.getMessage());
        }
    }

    private File copyToCache(Uri uri, String filename) throws Exception {

        File directory = new File(getCacheDir(), "apk_signing");

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException(
                    "Cannot create cache directory."
            );
        }

        File destination = new File(directory, filename);

        try (
                InputStream input =
                        getContentResolver().openInputStream(uri);

                FileOutputStream output =
                        new FileOutputStream(destination)
        ) {

            if (input == null) {
                throw new IllegalStateException(
                        "Cannot read selected file."
                );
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

        if (busy) return;

        if (selectedApk == null || !selectedApk.isFile()) {
            appendLog("ERROR: Select an APK first.");
            return;
        }

        if (selectedKeystore == null ||
                !selectedKeystore.isFile()) {
            appendLog("ERROR: Select a keystore first.");
            return;
        }

        final File inputApk = selectedApk;
        final File inputKeystore = selectedKeystore;

        final String alias = aliasInput.getText().toString().trim();
        final String storePassword =
                storePasswordInput.getText().toString();
        final String keyPassword =
                keyPasswordInput.getText().toString();

        if (alias.isEmpty() ||
                storePassword.isEmpty() ||
                keyPassword.isEmpty()) {

            appendLog("ERROR: Enter alias and both passwords.");
            return;
        }

        final ApkSigningEngine.Options options =
                new ApkSigningEngine.Options();

        options.v1 = v1Check.isChecked();
        options.v2 = v2Check.isChecked();
        options.v3 = v3Check.isChecked();
        options.v4 = v4Check.isChecked();

        if (!options.v1 && !options.v2 && !options.v3) {
            appendLog("ERROR: Enable at least one of V1, V2 or V3.");
            return;
        }

        File outputDirectory =
                getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);

        if (outputDirectory == null) {
            appendLog("ERROR: Download output directory unavailable.");
            return;
        }

        if (!outputDirectory.exists() &&
                !outputDirectory.mkdirs()) {

            appendLog("ERROR: Cannot create output directory.");
            return;
        }

        String originalName = inputApk.getName();

        String baseName =
                originalName.toLowerCase(Locale.ROOT).endsWith(".apk")
                ? originalName.substring(0, originalName.length() - 4)
                : originalName;

        String timestamp = new SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.US
        ).format(new Date());

        final File outputApk = new File(
                outputDirectory,
                baseName + "-signed-" + timestamp + ".apk"
        );

        final File idsigFile = new File(
                outputDirectory,
                baseName + "-signed-" + timestamp + ".idsig"
        );

        final String idsigPath = options.v4
                ? idsigFile.getAbsolutePath()
                : null;

        setBusy(true);
        appendLog("Preparing signing operation...");
        appendLog("Loading keystore...");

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
                        message -> runOnUiThread(
                                () -> appendLog(message)
                        )
                );

                if (!outputApk.isFile() ||
                        outputApk.length() == 0) {
                    throw new IllegalStateException(
                            "Signing finished but output APK is missing."
                    );
                }

                runOnUiThread(() -> {

                    lastOutputApk = outputApk;

                    appendLog("SUCCESS: Signed APK created.");
                    appendLog(outputApk.getAbsolutePath());

                    if (options.v4) {
                        appendLog("IDSIG: " + idsigFile.getAbsolutePath());
                    }

                    addHistory("Signed: " + outputApk.getName());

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
        if (busy) return;

        final File target =
                lastOutputApk != null && lastOutputApk.isFile()
                        ? lastOutputApk
                        : selectedApk;

        if (target == null || !target.isFile()) {
            appendLog("ERROR: Select an APK to verify.");
            return;
        }

        File possibleIdsig = new File(
                target.getAbsolutePath().replaceFirst(
                        "(?i)\\.apk$",
                        ".idsig"
                )
        );

        final String idsigPath = possibleIdsig.isFile()
                ? possibleIdsig.getAbsolutePath()
                : null;

        setBusy(true);
        appendLog("Starting verification: " + target.getName());

        new Thread(() -> {
            try {
                ApkVerifier.Result result = ApkSigningEngine.verify(
                        target.getAbsolutePath(),
                        idsigPath,
                        message -> runOnUiThread(
                                () -> appendLog(message)
                        )
                );

                final boolean verified = result.isVerified();
                String certificateReport = null;
                String certificateError = null;

                if (verified) {
                    try {
                        certificateReport =
                                buildCertificateReport(result, target);
                    } catch (Exception e) {
                        certificateError = e.getMessage();
                    }
                }

                final String finalReport = certificateReport;
                final String finalCertificateError = certificateError;

                runOnUiThread(() -> {
                    if (verified) {
                        appendLog("SUCCESS: APK verification PASSED.");
                        addHistory("Verified: " + target.getName());
                    } else {
                        appendLog("WARNING: APK verification FAILED.");
                        addHistory("Verification failed: " + target.getName());
                    }

                    setBusy(false);

                    if (verified) {
                        if (finalReport != null) {
                            appendLog("Certificate information extracted.");
                            showCertificateDialog(finalReport);
                        } else if (finalCertificateError != null) {
                            appendLog(
                                    "Certificate report error: "
                                            + finalCertificateError
                            );
                        } else {
                            appendLog("No signer certificate available.");
                        }
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    appendLog("VERIFICATION FAILED: " + e.getMessage());
                    setBusy(false);
                });
            }
        }, "AdvancedApkVerification").start();
    }

    private String buildCertificateReport(
            ApkVerifier.Result result,
            File target
    ) throws Exception {
        List<X509Certificate> certificates =
                result.getSignerCertificates();

        if (certificates == null || certificates.isEmpty()) {
            return null;
        }

        StringBuilder report = new StringBuilder();

        report.append("CERTIFICATE INFORMATION\n");
        report.append("==============================\n");
        report.append("APK: ")
                .append(target.getName())
                .append("\n");
        report.append("Verification: PASSED\n\n");

        SimpleDateFormat dateFormat =
                new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss z",
                        Locale.getDefault()
                );

        Date now = new Date();

        for (int i = 0; i < certificates.size(); i++) {
            X509Certificate cert = certificates.get(i);

            report.append("SIGNER ")
                    .append(i + 1)
                    .append("\n");
            report.append("------------------------------\n");

            report.append("Subject: ")
                    .append(cert.getSubjectX500Principal().getName())
                    .append("\n");

            report.append("Issuer: ")
                    .append(cert.getIssuerX500Principal().getName())
                    .append("\n");

            report.append("Serial number: ")
                    .append(cert.getSerialNumber().toString(16).toUpperCase(Locale.US))
                    .append("\n");

            report.append("Signature algorithm: ")
                    .append(cert.getSigAlgName())
                    .append("\n");

            report.append("Public key algorithm: ")
                    .append(cert.getPublicKey().getAlgorithm())
                    .append("\n");

            report.append("Public key size: ")
                    .append(getCertificateKeySize(cert))
                    .append(" bits\n");

            report.append("Valid from: ")
                    .append(dateFormat.format(cert.getNotBefore()))
                    .append("\n");

            report.append("Valid until: ")
                    .append(dateFormat.format(cert.getNotAfter()))
                    .append("\n");

            String validity;

            if (now.before(cert.getNotBefore())) {
                validity = "NOT YET VALID";
            } else if (now.after(cert.getNotAfter())) {
                validity = "EXPIRED";
            } else {
                validity = "CURRENTLY VALID";
            }

            report.append("Validity status: ")
                    .append(validity)
                    .append("\n");

            report.append("MD5: ")
                    .append(fingerprint(cert, "MD5"))
                    .append("\n");

            report.append("SHA-1: ")
                    .append(fingerprint(cert, "SHA-1"))
                    .append("\n");

            report.append("SHA-256: ")
                    .append(fingerprint(cert, "SHA-256"))
                    .append("\n\n");
        }

        report.append("==============================\n");
        report.append("MD5 and SHA-1 are legacy fingerprints.\n");
        report.append("Use SHA-256 for modern certificate identification.\n");

        return report.toString();
    }

    private int getCertificateKeySize(X509Certificate cert) {
        try {
            java.security.PublicKey key = cert.getPublicKey();

            if (key instanceof RSAKey) {
                return ((RSAKey) key).getModulus().bitLength();
            }

            if (key instanceof ECKey) {
                return ((ECKey) key).getParams()
                        .getCurve().getField().getFieldSize();
            }

            if (key instanceof DSAKey) {
                return ((DSAKey) key).getParams().getP().bitLength();
            }

            // Unknown key types: do not report encoded length
            // as the cryptographic key size.
            return 0;

        } catch (Exception e) {
            return 0;
        }
    }

    private String fingerprint(
            X509Certificate certificate,
            String algorithm
    ) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algorithm);
        byte[] bytes = digest.digest(certificate.getEncoded());

        StringBuilder result = new StringBuilder();

        for (byte value : bytes) {
            if (result.length() > 0) {
                result.append(":");
            }

            result.append(
                    String.format(
                            Locale.US,
                            "%02X",
                            value & 0xff
                    )
            );
        }

        return result.toString();
    }

    private void showCertificateDialog(String report) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(backgroundColor);

        TextView content = text(
                report,
                12,
                primaryText,
                false
        );

        content.setTextIsSelectable(true);
        content.setPadding(
                dp(14), dp(14), dp(14), dp(14)
        );

        scroll.addView(content);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Certificate Details")
                .setView(scroll)
                .setPositiveButton("COPY REPORT", (d, which) -> {
                    ClipboardManager clipboard =
                            (ClipboardManager) getSystemService(
                                    CLIPBOARD_SERVICE
                            );

                    if (clipboard != null) {
                        clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                        "APK Certificate Report",
                                        report
                                )
                        );

                        appendLog("Certificate report copied.");
                    }
                })
                .setNegativeButton("CLOSE", null)
                .create();

        dialog.show();
    }

    private void inspectApk() {

        if (selectedApk == null || !selectedApk.isFile()) {
            appendLog("ERROR: Select an APK first.");
            return;
        }

        try {

            PackageManager pm = getPackageManager();

            PackageInfo info = pm.getPackageArchiveInfo(
                    selectedApk.getAbsolutePath(),
                    PackageManager.GET_META_DATA
            );

            if (info == null) {
                appendLog("ERROR: Cannot read APK package information.");
                return;
            }

            appendLog("========== APK INFORMATION ==========");
            appendLog("File: " + selectedApk.getName());
            appendLog("Size: " + formatSize(selectedApk.length()));
            appendLog("Package: " + info.packageName);
            appendLog("Version name: " + info.versionName);
            appendLog("Version code: " + info.versionCode);

            if (android.os.Build.VERSION.SDK_INT >= 28) {
                appendLog(
                        "Long version code: " + info.getLongVersionCode()
                );
            }

            if (info.applicationInfo != null) {
                appendLog(
                        "Target SDK: " +
                        info.applicationInfo.targetSdkVersion
                );

                if (android.os.Build.VERSION.SDK_INT >= 24) {
                    appendLog(
                            "Minimum SDK: " +
                            info.applicationInfo.minSdkVersion
                    );
                }
            }

            appendLog("====================================");

        } catch (Exception e) {
            appendLog("APK inspection failed: " + e.getMessage());
        }
    }

    private String formatSize(long bytes) {

        if (bytes < 1024) {
            return bytes + " B";
        }

        if (bytes < 1024 * 1024) {
            return String.format(
                    Locale.US,
                    "%.2f KB",
                    bytes / 1024.0
            );
        }

        return String.format(
                Locale.US,
                "%.2f MB",
                bytes / (1024.0 * 1024.0)
        );
    }

    private void exportSignedApk(boolean share) {

        if (busy) return;

        if (lastOutputApk == null ||
                !lastOutputApk.isFile()) {

            appendLog("ERROR: Sign an APK first.");
            return;
        }

        pendingExportFile = lastOutputApk;

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");

        intent.putExtra(
                Intent.EXTRA_TITLE,
                pendingExportFile.getName()
        );

        try {

            startActivityForResult(
                    intent,
                    share ? SHARE_SIGNED_APK : SAVE_SIGNED_APK
            );

        } catch (Exception e) {

            pendingExportFile = null;
            appendLog("Unable to open export picker: " + e.getMessage());
        }
    }

    private void exportFile(Uri destination) throws Exception {

        if (pendingExportFile == null ||
                !pendingExportFile.isFile()) {

            throw new IllegalStateException(
                    "Signed APK is unavailable."
            );
        }

        try (
                InputStream input =
                        new FileInputStream(pendingExportFile);

                OutputStream output =
                        getContentResolver().openOutputStream(
                                destination,
                                "wt"
                        )
        ) {

            if (output == null) {
                throw new IllegalStateException(
                        "Cannot open destination."
                );
            }

            byte[] buffer = new byte[8192];
            int count;

            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }

            output.flush();
        }
    }

    private void addHistory(String entry) {

        SharedPreferences preferences =
                getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);

        String oldHistory = preferences.getString(
                HISTORY_KEY,
                ""
        );

        String timestamp = new SimpleDateFormat(
                "dd-MM-yyyy HH:mm:ss",
                Locale.getDefault()
        ).format(new Date());

        String newHistory =
                timestamp + " | " + entry + "\n" + oldHistory;

        String[] lines = newHistory.split("\n");

        StringBuilder limited = new StringBuilder();

        for (int i = 0; i < lines.length && i < 30; i++) {
            if (!lines[i].trim().isEmpty()) {
                limited.append(lines[i]).append("\n");
            }
        }

        preferences.edit()
                .putString(HISTORY_KEY, limited.toString())
                .apply();

        loadHistory();
    }

    private void loadHistory() {

        if (historyText == null) return;

        SharedPreferences preferences =
                getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE);

        String history = preferences.getString(
                HISTORY_KEY,
                ""
        );

        historyText.setText(
                history.isEmpty()
                ? "No signing history yet."
                : history
        );
    }

    private void clearHistory() {

        getSharedPreferences(HISTORY_PREFS, MODE_PRIVATE)
                .edit()
                .remove(HISTORY_KEY)
                .apply();

        loadHistory();
        appendLog("Signing history cleared.");
    }

    private void setBusy(boolean value) {

        busy = value;

        if (signButton == null || verifyButton == null) {
            return;
        }

        signButton.setEnabled(!value);
        verifyButton.setEnabled(!value);

        signButton.setAlpha(value ? 0.55f : 1f);
        verifyButton.setAlpha(value ? 0.55f : 1f);

        signButton.setText(
                value ? "PLEASE WAIT..." : "SIGN APK"
        );
    }

    private void appendLog(String message) {

        if (logText == null) {
            return;
        }

        logText.append(message + "\n");

        if (logText.getParent() instanceof View) {

            ((View) logText.getParent()).post(() -> {

                if (logText.getLayout() != null) {

                    int scrollAmount =
                            logText.getLayout().getLineTop(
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

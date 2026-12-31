package com.besome.sketch.tools;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Locale;

import pro.sketchware.R;

public class ApkAnalyzerActivity extends BaseAppCompatActivity {

    private static final int REQUEST_APK = 4101;
    private static final int REQUEST_REPORT = 4102;

    private LinearLayout reportContainer;
    private MaterialButton exportButton;

    private String report = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(resolveThemeColor(
                com.google.android.material.R.attr.colorSurface, 0xFF101014));

        Toolbar toolbar = (Toolbar) getLayoutInflater()
                .inflate(R.layout.toolbar, root, false);
        root.addView(toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("APK Analyzer");
            getSupportActionBar().setSubtitle("Inspect APK information");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        toolbar.findViewById(R.id.layout_main_logo).setVisibility(View.GONE);
        toolbar.setNavigationOnClickListener(v -> finish());

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setPadding(dp(16), dp(12), dp(16), dp(8));

        MaterialButton selectButton = createActionButton("Select APK", true);
        actions.addView(selectButton, new LinearLayout.LayoutParams(
                -1, dp(50)));

        exportButton = createActionButton("Export TXT Report", false);
        exportButton.setEnabled(false);
        LinearLayout.LayoutParams exportParams =
                new LinearLayout.LayoutParams(-1, dp(50));
        exportParams.topMargin = dp(10);
        actions.addView(exportButton, exportParams);
        root.addView(actions);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        reportContainer = new LinearLayout(this);
        reportContainer.setOrientation(LinearLayout.VERTICAL);
        reportContainer.setPadding(dp(16), dp(8), dp(16), dp(24));
        scrollView.addView(reportContainer);

        root.addView(scrollView, new LinearLayout.LayoutParams(
                -1, 0, 1));

        setContentView(root);
        showMessage("Select an APK file to inspect its information.");

        selectButton.setOnClickListener(v -> selectApk());
        exportButton.setOnClickListener(v -> exportReport());
    }

    private int resolveThemeColor(int attribute, int fallback) {
        TypedValue value = new TypedValue();
        if (getTheme().resolveAttribute(attribute, value, true)) {
            if (value.resourceId != 0) {
                try {
                    return androidx.core.content.ContextCompat.getColor(
                            this, value.resourceId);
                } catch (Exception ignored) {
                }
            }
            return value.data;
        }
        return fallback;
    }

    private MaterialButton createActionButton(String label, boolean primary) {
        MaterialButton button = new MaterialButton(this);
        button.setText(label);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setCornerRadius(dp(16));
        button.setInsetTop(0);
        button.setInsetBottom(0);

        int primaryColor = resolveThemeColor(
                com.google.android.material.R.attr.colorPrimary, 0xFF6750A4);
        int onPrimary = resolveThemeColor(
                com.google.android.material.R.attr.colorOnPrimary, 0xFFFFFFFF);
        int surface = resolveThemeColor(
                com.google.android.material.R.attr.colorSurface, 0xFF202027);
        int outline = resolveThemeColor(
                com.google.android.material.R.attr.colorOutline, 0xFF777777);
        int onSurface = resolveThemeColor(
                com.google.android.material.R.attr.colorOnSurface, 0xFFFFFFFF);

        if (primary) {
            button.setBackgroundTintList(ColorStateList.valueOf(primaryColor));
            button.setTextColor(onPrimary);
        } else {
            button.setBackgroundTintList(ColorStateList.valueOf(surface));
            button.setTextColor(onSurface);
            button.setStrokeWidth(dp(1));
            button.setStrokeColor(ColorStateList.valueOf(outline));
        }
        return button;
    }

    private void showMessage(String message) {
        reportContainer.removeAllViews();
        addReportCard("APK Analyzer", message);
    }

    private void renderReport(String value) {
        reportContainer.removeAllViews();
        String[] lines = value.split("\\n", -1);
        String heading = "APK Analysis";
        StringBuilder body = new StringBuilder();

        for (String line : lines) {
            if (line.startsWith("========== ")
                    && line.endsWith(" ==========")) {
                if (body.length() > 0) {
                    addReportCard(heading, body.toString().trim());
                    body.setLength(0);
                }
                heading = line.substring(11, line.length() - 11).trim();
            } else {
                body.append(line).append('\n');
            }
        }

        if (body.length() > 0) {
            addReportCard(heading, body.toString().trim());
        }
    }

    private void addReportCard(String heading, String body) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(18));
        card.setCardElevation(dp(1));
        card.setUseCompatPadding(false);
        card.setCardBackgroundColor(resolveThemeColor(
                com.google.android.material.R.attr.colorSurface, 0xFF202027));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ColorStateList.valueOf(resolveThemeColor(
                com.google.android.material.R.attr.colorOutline, 0xFF777777)));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(15), dp(16), dp(16));

        TextView title = new TextView(this);
        title.setText(heading);
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(resolveThemeColor(
                com.google.android.material.R.attr.colorPrimary, 0xFFBBA0FF));
        content.addView(title);

        TextView details = new TextView(this);
        details.setText(body);
        details.setTextSize(13);
        details.setTextColor(resolveThemeColor(
                com.google.android.material.R.attr.colorOnSurface, 0xFFFFFFFF));
        details.setTextIsSelectable(true);
        details.setLineSpacing(dp(3), 1.0f);

        LinearLayout.LayoutParams detailParams =
                new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(10);
        content.addView(details, detailParams);
        card.addView(content);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(12);
        reportContainer.addView(card, cardParams);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void selectApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivityForResult(intent, REQUEST_APK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }

        if (requestCode == REQUEST_APK) {
            Uri uri = data.getData();

            showMessage("Reading APK file...");
            exportButton.setEnabled(false);

            new Thread(() -> {
                try {
                    File apk = copyUriToCache(uri);

                    String result = inspectApk(apk);

                    runOnUiThread(() -> {
                        report = result;
                        renderReport(result);
                        exportButton.setEnabled(true);
                    });

                } catch (Exception e) {
                    runOnUiThread(() -> {
                        showMessage(
                                "APK inspection failed:\n" + errorMessage(e)
                        );
                        exportButton.setEnabled(false);
                    });
                }
            }).start();

        } else if (requestCode == REQUEST_REPORT) {
            Uri uri = data.getData();

            new Thread(() -> {
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) {
                        throw new Exception("Cannot open report destination.");
                    }

                    output.write(report.getBytes("UTF-8"));
                    output.flush();

                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Report exported successfully.",
                                    Toast.LENGTH_LONG
                            ).show()
                    );

                } catch (Exception e) {
                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Export failed: " + errorMessage(e),
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                }
            }).start();
        }
    }

    private File copyUriToCache(Uri uri) throws Exception {
        File directory = new File(getCacheDir(), "apk_analyzer");

        if (!directory.exists() && !directory.mkdirs()) {
            throw new Exception("Cannot create temporary directory.");
        }

        File destination = new File(directory, "selected.apk");

        try (
                InputStream input = getContentResolver().openInputStream(uri);
                OutputStream output = new FileOutputStream(destination)
        ) {
            if (input == null) {
                throw new Exception("Cannot read selected APK.");
            }

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            output.flush();
        }

        if (!destination.isFile() || destination.length() == 0) {
            throw new Exception("Selected file is empty or invalid.");
        }

        return destination;
    }

    private String inspectApk(File apk) throws Exception {
        PackageManager pm = getPackageManager();

        int flags =
                PackageManager.GET_META_DATA
                        | PackageManager.GET_PERMISSIONS
                        | PackageManager.GET_ACTIVITIES
                        | PackageManager.GET_SERVICES
                        | PackageManager.GET_RECEIVERS
                        | PackageManager.GET_PROVIDERS;

        if (android.os.Build.VERSION.SDK_INT >= 28) {
            flags |= PackageManager.GET_SIGNING_CERTIFICATES;
        } else {
            flags |= PackageManager.GET_SIGNATURES;
        }

        PackageInfo info = pm.getPackageArchiveInfo(
                apk.getAbsolutePath(),
                flags
        );

        if (info == null || info.applicationInfo == null) {
            throw new Exception("The selected file is not a readable APK.");
        }

        info.applicationInfo.sourceDir = apk.getAbsolutePath();
        info.applicationInfo.publicSourceDir = apk.getAbsolutePath();

        StringBuilder out = new StringBuilder();

        out.append("========== APK INFORMATION ==========\n\n");

        out.append("File: ").append(apk.getName()).append('\n');
        out.append("Size: ").append(formatSize(apk.length())).append('\n');
        out.append("Package: ").append(info.packageName).append('\n');

        CharSequence appLabel = info.applicationInfo.loadLabel(pm);

        out.append("App name: ")
                .append(appLabel == null ? "Unknown" : appLabel)
                .append('\n');

        out.append("Version name: ")
                .append(info.versionName == null ? "Unknown" : info.versionName)
                .append('\n');

        if (android.os.Build.VERSION.SDK_INT >= 28) {
            out.append("Version code: ")
                    .append(info.getLongVersionCode())
                    .append('\n');
        } else {
            out.append("Version code: ")
                    .append(info.versionCode)
                    .append('\n');
        }

        out.append("Minimum SDK: ")
                .append(info.applicationInfo.minSdkVersion)
                .append('\n');

        out.append("Target SDK: ")
                .append(info.applicationInfo.targetSdkVersion)
                .append('\n');

        out.append("\n========== REQUESTED PERMISSIONS ==========\n");

        if (info.requestedPermissions != null
                && info.requestedPermissions.length > 0) {

            for (String permission : info.requestedPermissions) {
                out.append("- ").append(permission).append('\n');
            }

        } else {
            out.append("No requested permissions found.\n");
        }

        out.append("\n========== ACTIVITIES ==========\n");
        appendActivities(out, info);

        out.append("\n========== SERVICES ==========\n");
        appendServices(out, info);

        out.append("\n========== RECEIVERS ==========\n");
        appendReceivers(out, info);

        out.append("\n========== PROVIDERS ==========\n");
        appendProviders(out, info);

        out.append("\n========== SIGNING CERTIFICATES ==========\n");
        appendCertificateInfo(out, info);

        out.append("\n========== APK FILE HASH ==========\n");
        out.append("SHA-256: ")
                .append(digestFile(apk, "SHA-256"))
                .append('\n');

        out.append("\n========== END OF REPORT ==========\n");

        return out.toString();
    }

    private void appendActivities(StringBuilder out, PackageInfo info) {
        if (info.activities == null || info.activities.length == 0) {
            out.append("No activities found.\n");
            return;
        }

        for (ActivityInfo item : info.activities) {
            out.append("- ").append(item.name)
                    .append(" | enabled=").append(item.enabled)
                    .append(" | exported=").append(item.exported)
                    .append('\n');
        }
    }

    private void appendServices(StringBuilder out, PackageInfo info) {
        if (info.services == null || info.services.length == 0) {
            out.append("No services found.\n");
            return;
        }

        for (ServiceInfo item : info.services) {
            out.append("- ").append(item.name)
                    .append(" | enabled=").append(item.enabled)
                    .append(" | exported=").append(item.exported)
                    .append('\n');
        }
    }

    private void appendReceivers(StringBuilder out, PackageInfo info) {
        if (info.receivers == null || info.receivers.length == 0) {
            out.append("No receivers found.\n");
            return;
        }

        for (ActivityInfo item : info.receivers) {
            out.append("- ").append(item.name)
                    .append(" | enabled=").append(item.enabled)
                    .append(" | exported=").append(item.exported)
                    .append('\n');
        }
    }

    private void appendProviders(StringBuilder out, PackageInfo info) {
        if (info.providers == null || info.providers.length == 0) {
            out.append("No providers found.\n");
            return;
        }

        for (ProviderInfo item : info.providers) {
            out.append("- ").append(item.name)
                    .append(" | enabled=").append(item.enabled)
                    .append(" | exported=").append(item.exported)
                    .append('\n');
        }
    }

    private void appendCertificateInfo(StringBuilder out, PackageInfo info) {
        try {
            android.content.pm.Signature[] signatures;

            if (android.os.Build.VERSION.SDK_INT >= 28) {
                if (info.signingInfo == null) {
                    out.append("Signing information unavailable.\n");
                    return;
                }

                signatures = info.signingInfo.hasMultipleSigners()
                        ? info.signingInfo.getApkContentsSigners()
                        : info.signingInfo.getSigningCertificateHistory();

            } else {
                signatures = info.signatures;
            }

            if (signatures == null || signatures.length == 0) {
                out.append("No signing certificates found.\n");
                return;
            }

            CertificateFactory factory =
                    CertificateFactory.getInstance("X.509");

            for (int i = 0; i < signatures.length; i++) {
                Certificate certificate = factory.generateCertificate(
                        new java.io.ByteArrayInputStream(
                                signatures[i].toByteArray()
                        )
                );

                out.append("Certificate ").append(i + 1).append('\n');

                out.append("SHA-1: ")
                        .append(digestBytes(certificate.getEncoded(), "SHA-1"))
                        .append('\n');

                out.append("SHA-256: ")
                        .append(digestBytes(certificate.getEncoded(), "SHA-256"))
                        .append("\n\n");
            }

        } catch (Exception e) {
            out.append("Certificate inspection failed: ")
                    .append(errorMessage(e))
                    .append('\n');
        }
    }

    private String digestFile(File file, String algorithm) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algorithm);

        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                digest.update(buffer, 0, length);
            }
        }

        return toHex(digest.digest());
    }

    private String digestBytes(byte[] bytes, String algorithm) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algorithm);
        return toHex(digest.digest(bytes));
    }

    private String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();

        for (byte value : bytes) {
            if (result.length() > 0) {
                result.append(':');
            }

            result.append(
                    String.format(Locale.US, "%02X", value & 0xff)
            );
        }

        return result.toString();
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }

        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.2f KB", bytes / 1024.0);
        }

        return String.format(
                Locale.US,
                "%.2f MB",
                bytes / (1024.0 * 1024.0)
        );
    }

    private String errorMessage(Exception e) {
        return e.getMessage() == null
                ? e.getClass().getSimpleName()
                : e.getMessage();
    }

    private void exportReport() {
        if (report.isEmpty()) {
            Toast.makeText(this, "Inspect an APK first.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(
                Intent.EXTRA_TITLE,
                "APK_Analysis_Report.txt"
        );

        startActivityForResult(intent, REQUEST_REPORT);
    }
}

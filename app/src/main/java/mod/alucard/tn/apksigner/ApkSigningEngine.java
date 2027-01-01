package mod.alucard.tn.apksigner;

import kellinwood.security.zipsigner.optional.KeyStoreFileManager;

import com.android.apksig.ApkVerifier;
import com.android.apksig.ApkSigner.SignerConfig;
import com.android.apksig.KeyConfig;
import com.android.apksig.SigningCertificateLineage;

import java.io.File;
import java.security.Key;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standalone APK signing and verification engine.
 *
 * Existing ApkSigner.java is intentionally preserved for backward compatibility.
 */
public final class ApkSigningEngine {

    private ApkSigningEngine() {
    }

    public interface LogCallback {
        void onLog(String message);
    }

    public static final class Options {
        public boolean v1 = true;
        public boolean v2 = true;
        public boolean v3 = true;
        public boolean v4 = false;

        /**
         * Optional minimum Android SDK version.
         * Zero lets apksig determine the appropriate value.
         */
        public int minSdkVersion = 0;

        /**
         * Optional proof-of-rotation lineage file.
         */
        public String lineagePath = null;

        /**
         * Android SDK version at which the rotated certificate becomes active.
         * Only meaningful when a valid lineage is supplied.
         */
        public int rotationMinSdkVersion = 0;
    }

    /**
     * Signs an APK using a JKS or another KeyStore type supported
     * by the current Android runtime.
     *
     * For V4 signing, the .idsig output is written beside the APK
     * using the supplied idsigPath.
     */
    public static void sign(
            String inputApkPath,
            String outputApkPath,
            String idsigPath,
            String keystorePath,
            String keystorePassword,
            String alias,
            String keyPassword,
            Options options,
            LogCallback callback
    ) throws Exception {

        if (options == null) {
            options = new Options();
        }

        File inputApk = new File(inputApkPath);
        File outputApk = new File(outputApkPath);

        if (!inputApk.isFile()) {
            throw new IllegalArgumentException("Input APK does not exist.");
        }

        if (inputApk.getAbsolutePath().equals(outputApk.getAbsolutePath())) {
            throw new IllegalArgumentException(
                    "Input and output APK must be different files."
            );
        }

        if (!options.v1 && !options.v2 && !options.v3) {
            throw new IllegalArgumentException(
                    "Enable at least one of V1, V2 or V3 signing."
            );
        }

        if (options.v4 && (idsigPath == null || idsigPath.trim().isEmpty())) {
            throw new IllegalArgumentException(
                    "An IDSIG output path is required for V4 signing."
            );
        }

        log(callback, "Loading keystore...");

        KeyStore keyStore = KeyStoreFileManager.loadKeyStore(
                keystorePath,
                keystorePassword.toCharArray()
        );

        Key key = keyStore.getKey(alias, keyPassword.toCharArray());

        if (!(key instanceof PrivateKey)) {
            throw new IllegalArgumentException(
                    "The selected alias does not contain a private key."
            );
        }

        Certificate[] chain = keyStore.getCertificateChain(alias);

        if (chain == null || chain.length == 0) {
            Certificate certificate = keyStore.getCertificate(alias);

            if (certificate == null) {
                throw new IllegalArgumentException(
                        "No certificate found for the selected alias."
                );
            }

            chain = new Certificate[]{certificate};
        }

        List<X509Certificate> certificates = new ArrayList<>();

        for (Certificate certificate : chain) {
            if (!(certificate instanceof X509Certificate)) {
                throw new IllegalArgumentException(
                        "Unsupported certificate type in keystore."
                );
            }

            certificates.add((X509Certificate) certificate);
        }

        KeyConfig keyConfig = new KeyConfig.Jca((PrivateKey) key);

        SignerConfig signerConfig = new SignerConfig.Builder(
                alias,
                keyConfig,
                certificates
        ).build();

        com.android.apksig.ApkSigner.Builder builder =
                new com.android.apksig.ApkSigner.Builder(
                        Collections.singletonList(signerConfig)
                )
                        .setInputApk(inputApk)
                        .setOutputApk(outputApk)
                        .setV1SigningEnabled(options.v1)
                        .setV2SigningEnabled(options.v2)
                        .setV3SigningEnabled(options.v3)
                        .setV4SigningEnabled(options.v4);

        if (options.minSdkVersion > 0) {
            builder.setMinSdkVersion(options.minSdkVersion);
        }

        if (options.v4) {
            builder.setV4SignatureOutputFile(new File(idsigPath));
        }

        if (options.lineagePath != null
                && !options.lineagePath.trim().isEmpty()) {

            File lineageFile = new File(options.lineagePath);

            if (!lineageFile.isFile()) {
                throw new IllegalArgumentException(
                        "Signing lineage file does not exist."
                );
            }

            SigningCertificateLineage lineage =
                    SigningCertificateLineage.readFromFile(lineageFile);

            builder.setSigningCertificateLineage(lineage);

            if (options.rotationMinSdkVersion > 0) {
                builder.setMinSdkVersionForRotation(
                        options.rotationMinSdkVersion
                );
            }

            log(callback, "Signing certificate lineage loaded.");
        }

        log(callback, "Starting APK signing...");
        log(callback, "V1: " + options.v1);
        log(callback, "V2: " + options.v2);
        log(callback, "V3: " + options.v3);
        log(callback, "V4: " + options.v4);

        builder.build().sign();

        log(callback, "APK signing completed.");
        log(callback, "Output: " + outputApk.getAbsolutePath());

        if (options.v4) {
            log(callback, "IDSIG: " + idsigPath);
        }
    }

    /**
     * Verifies APK signatures.
     *
     * Pass an IDSIG file to verify V4 as well.
     * Pass null when no IDSIG file is available.
     */
    public static ApkVerifier.Result verify(
            String apkPath,
            String idsigPath,
            LogCallback callback
    ) throws Exception {

        File apkFile = new File(apkPath);

        if (!apkFile.isFile()) {
            throw new IllegalArgumentException("APK file does not exist.");
        }

        ApkVerifier.Builder builder = new ApkVerifier.Builder(apkFile);

        boolean v4SignatureAvailable = false;

        if (idsigPath != null && !idsigPath.trim().isEmpty()) {
            File idsigFile = new File(idsigPath);

            if (idsigFile.isFile()) {
                builder.setV4SignatureFile(idsigFile);
                v4SignatureAvailable = true;
                log(callback, "V4 IDSIG file supplied.");
            } else {
                log(callback, "IDSIG file not found; checking APK schemes only.");
            }
        } else {
            log(callback, "No IDSIG supplied; V4 verification will be skipped.");
        }

        log(callback, "Verifying APK...");

        ApkVerifier.Result result = builder.build().verify();

        log(callback, "Overall verification: "
                + (result.isVerified() ? "PASSED" : "FAILED"));

        log(callback, "V1 verified: "
                + result.isVerifiedUsingV1Scheme());

        log(callback, "V2 verified: "
                + result.isVerifiedUsingV2Scheme());

        log(callback, "V3 verified: "
                + result.isVerifiedUsingV3Scheme());

        log(callback, "V3.1 verified: "
                + result.isVerifiedUsingV31Scheme());

        log(callback, "V4 verification: "
                + (v4SignatureAvailable
                ? String.valueOf(result.isVerifiedUsingV4Scheme())
                : "NOT CHECKED (IDSIG unavailable)"));

        if (!result.getErrors().isEmpty()) {
            log(callback, "Verification errors:");

            for (ApkVerifier.IssueWithParams issue : result.getErrors()) {
                log(callback, issue.toString());
            }
        }

        if (!result.getWarnings().isEmpty()) {
            log(callback, "Verification warnings:");

            for (ApkVerifier.IssueWithParams issue : result.getWarnings()) {
                log(callback, issue.toString());
            }
        }

        List<X509Certificate> certificates =
                result.getSignerCertificates();

        for (int i = 0; i < certificates.size(); i++) {
            X509Certificate certificate = certificates.get(i);

            log(callback, "Signer " + (i + 1));
            log(callback, "Subject: "
                    + certificate.getSubjectX500Principal().getName());
            log(callback, "Issuer: "
                    + certificate.getIssuerX500Principal().getName());
            log(callback, "Valid until: "
                    + certificate.getNotAfter().toString());
        }

        return result;
    }

    private static void log(LogCallback callback, String message) {
        if (callback != null) {
            callback.onLog(message);
        }
    }
}

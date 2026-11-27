package com.verops.jxs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import com.verops.jxs.data.AccountStorage;
import com.verops.jxs.data.KeystoreCryptoManager;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.DeploymentEvent;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.ui.activity.OnboardingActivity;
import com.verops.jxs.utility.BuildErrorAnalyzer;
import com.verops.jxs.utility.LogRedactor;
import com.verops.jxs.utility.Sha1Utils;
import com.verops.jxs.utility.ZipProjectExtractor;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class VeropsCoreAndUiRobolectricTest {

    @Test
    public void appIdentityAndBrandingMatchSpec() {
        Context ctx = ApplicationProvider.getApplicationContext();
        assertEquals("com.verops.jxs", BuildConfig.APPLICATION_ID);
        assertEquals("VEROPS", ctx.getString(R.string.app_name));
        assertEquals("TENIx", ctx.getString(R.string.brand_company));
    }

    @Test
    public void keystoreEncryptionAndMultiAccountSwitchingWork() {
        Context ctx = ApplicationProvider.getApplicationContext();
        KeystoreCryptoManager crypto = new KeystoreCryptoManager();
        AccountStorage storage = new AccountStorage(ctx, crypto);

        String cipher = crypto.encrypt("vcp_super_secret_token_123456");
        assertNotEquals("vcp_super_secret_token_123456", cipher);
        assertEquals("vcp_super_secret_token_123456", crypto.decrypt(cipher));

        VercelAccount a1 = new VercelAccount("acc_1", "Personal", "usr_1", "alice", "a@tenix.dev", "Alice");
        VercelAccount a2 = new VercelAccount("acc_2", "Work", "usr_2", "bob", "b@tenix.dev", "Bob");
        storage.saveAccount(a1, "vcp_token_one_1234567890");
        storage.saveAccount(a2, "vcp_token_two_0987654321");

        storage.setActiveAccountId("acc_1");
        assertEquals("vcp_token_one_1234567890", storage.getActiveToken());
        storage.setActiveAccountId("acc_2");
        assertEquals("vcp_token_two_0987654321", storage.getActiveToken());

        storage.removeAccount("acc_2");
        assertEquals(1, storage.getAccounts().size());
        assertEquals("acc_1", storage.getActiveAccountId());
    }

    @Test
    public void logRedactorMasksSecretsAndTokens() {
        String raw = "Authorization: Bearer vcp_abc1234567890xyz token=mysecret123 https://api.telegram.org/bot1234567:AAHSecretKey/getMe";
        String redacted = LogRedactor.redact(raw);
        assertFalse(redacted.contains("vcp_abc1234567890xyz"));
        assertFalse(redacted.contains("mysecret123"));
        assertFalse(redacted.contains("AAHSecretKey"));
        assertTrue(redacted.contains("[REDACTED]"));
    }

    @Test
    public void zipExtractorExtractsStripsRootAndBlocksZipSlip() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("my-project/package.json"));
            zos.write("{\"name\":\"demo\"}".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("my-project/src/index.js"));
            zos.write("console.log('ok');".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("my-project/node_modules/pkg/index.js"));
            zos.write("ignored".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        List<AppModels.LocalProjectFile> files = ZipProjectExtractor.extractFromStream(new ByteArrayInputStream(baos.toByteArray()));
        assertEquals(2, files.size());
        assertEquals("package.json", files.get(0).getRelativePath());
        assertEquals(Sha1Utils.sha1Hex("{\"name\":\"demo\"}".getBytes(StandardCharsets.UTF_8)), files.get(0).getSha1());

        ByteArrayOutputStream unsafeBaos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(unsafeBaos)) {
            zos.putNextEntry(new ZipEntry("../../etc/passwd"));
            zos.write("bad".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        try {
            ZipProjectExtractor.extractFromStream(new ByteArrayInputStream(unsafeBaos.toByteArray()));
            fail("Expected Zip Slip IOException");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("Blocked unsafe path traversal"));
        }
    }

    @Test
    public void buildErrorAnalyzerIdentifiesCommonFailures() {
        DeploymentEvent ev = new DeploymentEvent();
        ev.setType("stderr");
        ev.setText("Error: Cannot find module '@tenix/core'");
        AppModels.BuildErrorDiagnosis diag = BuildErrorAnalyzer.analyze(Arrays.asList(ev), "Command failed");
        assertTrue(diag.getTitle().contains("Missing Dependency"));
        assertEquals(1, diag.getMatchedLines().size());
    }

    @Test
    public void onboardingActivityLaunchesWithoutCrash() {
        OnboardingActivity activity = Robolectric.buildActivity(OnboardingActivity.class)
                .create().start().resume().get();
        assertNotNull(activity.findViewById(R.id.btn_validate_connect));
        assertNotNull(activity.findViewById(R.id.btn_open_tokens_portal));
        assertNotNull(activity.findViewById(R.id.btn_demo_mode));
    }
}

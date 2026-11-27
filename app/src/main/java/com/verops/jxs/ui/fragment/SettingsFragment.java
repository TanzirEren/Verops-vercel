package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import com.verops.jxs.R;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.FragmentSettingsBinding;
import com.verops.jxs.model.VercelUser;

public class SettingsFragment extends BaseVeropsFragment {
    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, containerView, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int mode = container.settingsStorage.getThemeMode();
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) binding.rbThemeLight.setChecked(true);
        else if (mode == AppCompatDelegate.MODE_NIGHT_YES) binding.rbThemeDark.setChecked(true);
        else binding.rbThemeSystem.setChecked(true);

        binding.rgThemeMode.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_theme_light) container.settingsStorage.setThemeMode(AppCompatDelegate.MODE_NIGHT_NO);
            else if (checkedId == R.id.rb_theme_dark) container.settingsStorage.setThemeMode(AppCompatDelegate.MODE_NIGHT_YES);
            else container.settingsStorage.setThemeMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        });

        binding.swLowOverhead.setChecked(container.settingsStorage.isLowOverheadMode());
        binding.swLowOverhead.setOnCheckedChangeListener((btn, checked) -> {
            container.settingsStorage.setLowOverheadMode(checked);
            showToast(checked ? "Lightweight translucent mode enabled." : "Glass blur effects enabled.");
        });

        binding.swDemoMode.setChecked(container.settingsStorage.isDemoMode());
        binding.swDemoMode.setOnCheckedChangeListener((btn, checked) -> {
            if (!checked && container.accountStorage.getAccounts().isEmpty()) {
                btn.setChecked(true);
                showToast("Add a real Vercel account in Account Manager before disabling Demo Mode.");
                return;
            }
            container.settingsStorage.setDemoMode(checked);
            sessionVm.refreshSession();
            showToast(checked ? "Demo Mode enabled." : "Switched to live Vercel API mode.");
        });

        binding.btnSettingsAccounts.setOnClickListener(v -> navigateTo(R.id.nav_accounts));
        binding.btnSettingsDiagnostics.setOnClickListener(v -> runDiagnostics());
    }

    private void runDiagnostics() {
        binding.tvSettingsDiagOutput.setVisibility(View.VISIBLE);
        binding.tvSettingsDiagOutput.setText("Running Keystore & Vercel API diagnostics...");
        container.ioExecutor.execute(() -> {
            boolean ks = container.cryptoManager.isHardwareKeystoreAvailable();
            ApiResult<VercelUser> userRes = container.accountRepository.verifyActiveConnection();
            StringBuilder sb = new StringBuilder();
            sb.append("Keystore Provider: ").append(ks ? "Hardware/AndroidKeyStore OK" : "Test Fallback").append("\n");
            sb.append("Demo Mode: ").append(container.settingsStorage.isDemoMode()).append("\n");
            sb.append("Rate Limit: ").append(container.inspectorBuffer.getRateLimitSummary()).append("\n");
            if (userRes.isSuccess() && userRes.getData() != null) {
                sb.append("Vercel API Auth: VERIFIED (@").append(userRes.getData().getUsername()).append(")");
            } else {
                sb.append("Vercel API Auth: ").append(userRes.getErrorMessage());
            }
            container.mainHandler.post(() -> {
                if (isAdded() && binding != null) {
                    binding.tvSettingsDiagOutput.setText(sb.toString());
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

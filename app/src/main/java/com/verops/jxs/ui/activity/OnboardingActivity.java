package com.verops.jxs.ui.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.tabs.TabLayoutMediator;
import com.verops.jxs.AppContainer;
import com.verops.jxs.R;
import com.verops.jxs.VeropsApplication;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.ActivityOnboardingBinding;
import com.verops.jxs.databinding.ItemOnboardingPageBinding;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.utility.ExternalLinkHelper;
import com.verops.jxs.utility.InputValidator;
import java.util.Arrays;
import java.util.List;

public class OnboardingActivity extends AppCompatActivity {
    private ActivityOnboardingBinding binding;
    private AppContainer container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        container = VeropsApplication.from(this);

        ViewCompat.setOnApplyWindowInsetsListener(binding.onboardingScroll, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return insets;
        });

        setupGuidePager();

        binding.btnOpenTokensPortal.setOnClickListener(v ->
                ExternalLinkHelper.openUrl(this, "https://vercel.com/account/tokens"));

        binding.btnValidateConnect.setOnClickListener(v -> attemptConnect());

        binding.btnDemoMode.setOnClickListener(v -> {
            container.settingsStorage.setDemoMode(true);
            container.settingsStorage.setOnboardingDone(true);
            container.notificationStorage.add("Demo Mode Enabled",
                    "Exploring VEROPS with sample infrastructure data.", "INFO");
            launchMain();
        });
    }

    private void setupGuidePager() {
        List<GuidePage> pages = Arrays.asList(
                new GuidePage("STEP 1 · CONTROL CENTER",
                        getString(R.string.onboarding_step1_title),
                        getString(R.string.onboarding_step1_desc)),
                new GuidePage("STEP 2 · PAT GUIDE",
                        getString(R.string.onboarding_step2_title),
                        getString(R.string.onboarding_step2_desc)),
                new GuidePage("STEP 3 · KEYSTORE SECURITY",
                        getString(R.string.onboarding_step3_title),
                        getString(R.string.onboarding_step3_desc))
        );
        binding.vpOnboarding.setAdapter(new GuidePagerAdapter(pages));
        new TabLayoutMediator(binding.tabOnboardingDots, binding.vpOnboarding, (tab, pos) ->
                tab.setText("Step " + (pos + 1))).attach();
    }

    private void attemptConnect() {
        String label = binding.etAccountLabel.getText() != null
                ? binding.etAccountLabel.getText().toString().trim() : "";
        String token = binding.etPatToken.getText() != null
                ? binding.etPatToken.getText().toString().trim() : "";

        if (!InputValidator.isLikelyVercelToken(token)) {
            binding.tvOnboardingError.setVisibility(View.VISIBLE);
            binding.tvOnboardingError.setText("Enter a valid Vercel Personal Access Token (minimum 16 characters, no spaces).");
            return;
        }

        binding.tvOnboardingError.setVisibility(View.GONE);
        binding.pbOnboarding.setVisibility(View.VISIBLE);
        binding.btnValidateConnect.setEnabled(false);

        container.ioExecutor.execute(() -> {
            ApiResult<VercelAccount> res = container.accountRepository.validateAndSaveAccount(label, token);
            container.mainHandler.post(() -> {
                binding.pbOnboarding.setVisibility(View.GONE);
                binding.btnValidateConnect.setEnabled(true);
                if (res.isSuccess()) {
                    launchMain();
                } else {
                    binding.tvOnboardingError.setVisibility(View.VISIBLE);
                    binding.tvOnboardingError.setText(res.getErrorMessage());
                }
            });
        });
    }

    private void launchMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    static class GuidePage {
        final String badge;
        final String title;
        final String desc;
        GuidePage(String badge, String title, String desc) {
            this.badge = badge;
            this.title = title;
            this.desc = desc;
        }
    }

    static class GuidePagerAdapter extends RecyclerView.Adapter<GuidePagerAdapter.Holder> {
        private final List<GuidePage> pages;
        GuidePagerAdapter(List<GuidePage> pages) { this.pages = pages; }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemOnboardingPageBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            GuidePage p = pages.get(position);
            h.b.tvPageBadge.setText(p.badge);
            h.b.tvPageTitle.setText(p.title);
            h.b.tvPageDesc.setText(p.desc);
        }

        @Override
        public int getItemCount() { return pages.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final ItemOnboardingPageBinding b;
            Holder(ItemOnboardingPageBinding b) { super(b.getRoot()); this.b = b; }
        }
    }
}

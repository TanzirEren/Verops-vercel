package com.verops.jxs.ui.fragment;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.verops.jxs.AppContainer;
import com.verops.jxs.R;
import com.verops.jxs.VeropsApplication;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.databinding.IncludeStatePanelBinding;
import com.verops.jxs.ui.viewmodel.SharedSessionViewModel;
import com.verops.jxs.utility.ExternalLinkHelper;

public abstract class BaseVeropsFragment extends Fragment {
    protected AppContainer container;
    protected SharedSessionViewModel sessionVm;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        container = VeropsApplication.from(requireContext());
        sessionVm = new ViewModelProvider(requireActivity()).get(SharedSessionViewModel.class);
    }

    protected NavController nav() {
        return NavHostFragment.findNavController(this);
    }

    protected void navigateTo(int destId) {
        navigateTo(destId, null);
    }

    protected void navigateTo(int destId, @Nullable Bundle args) {
        try {
            nav().navigate(destId, args);
        } catch (Exception ignored) {}
    }

    protected void showToast(String message) {
        if (isAdded() && message != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    protected void confirmDestructive(String title, String message, String positiveLabel, Runnable onConfirm) {
        if (!isAdded()) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(positiveLabel, (d, w) -> onConfirm.run())
                .show();
    }

    protected void showEmptyState(IncludeStatePanelBinding panel, String title, String message, Runnable onRetry) {
        if (panel == null) return;
        panel.statePanelRoot.setVisibility(View.VISIBLE);
        panel.ivStateIcon.setImageResource(R.drawable.ic_projects);
        panel.tvStateTitle.setText(title);
        panel.tvStateMessage.setText(message);
        panel.btnStateRetry.setVisibility(onRetry != null ? View.VISIBLE : View.GONE);
        panel.btnStateRetry.setOnClickListener(v -> {
            if (onRetry != null) onRetry.run();
        });
        panel.btnStateExternal.setVisibility(View.GONE);
    }

    protected void showErrorState(IncludeStatePanelBinding panel, ApiResult<?> err, Runnable onRetry) {
        if (panel == null) return;
        panel.statePanelRoot.setVisibility(View.VISIBLE);
        panel.ivStateIcon.setImageResource(R.drawable.ic_warning);
        panel.tvStateTitle.setText("OFFLINE".equals(err.getErrorCode()) ? "Offline" : "Request Issue (" + err.getErrorCode() + ")");
        panel.tvStateMessage.setText(err.getErrorMessage());
        panel.btnStateRetry.setVisibility(View.VISIBLE);
        panel.btnStateRetry.setOnClickListener(v -> {
            if (onRetry != null) onRetry.run();
        });
        if (err.getDashboardFallbackUrl() != null && !err.getDashboardFallbackUrl().isEmpty()) {
            panel.btnStateExternal.setVisibility(View.VISIBLE);
            panel.btnStateExternal.setOnClickListener(v -> ExternalLinkHelper.openUrl(requireContext(), err.getDashboardFallbackUrl()));
        } else {
            panel.btnStateExternal.setVisibility(View.GONE);
        }
    }

    protected void hideStatePanel(IncludeStatePanelBinding panel) {
        if (panel != null) {
            panel.statePanelRoot.setVisibility(View.GONE);
        }
    }
}

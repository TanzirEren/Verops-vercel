package com.verops.jxs.ui.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import com.verops.jxs.AppContainer;
import com.verops.jxs.R;
import com.verops.jxs.VeropsApplication;
import com.verops.jxs.databinding.ActivityMainBinding;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.ui.viewmodel.SharedSessionViewModel;
import com.verops.jxs.utility.GlassStyleHelper;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private AppContainer container;
    private NavController navController;
    private SharedSessionViewModel sessionVm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        container = VeropsApplication.from(this);
        if (!container.accountRepository.hasAnyConnectedAccount()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        sessionVm = new ViewModelProvider(this).get(SharedSessionViewModel.class);

        setSupportActionBar(binding.toolbar);
        setupWindowInsets();
        setupNavigation();
        observeSession();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                } else if (!navController.popBackStack()) {
                    finish();
                }
            }
        });
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(0, sys.top, 0, 0);
            return insets;
        });
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNav, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(0, 0, 0, sys.bottom);
            return insets;
        });
        GlassStyleHelper.applyOptionalBackdropBlur(null, container.settingsStorage.isLowOverheadMode());
    }

    private void setupNavigation() {
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (host == null) return;
        navController = host.getNavController();

        Set<Integer> topDestinations = new HashSet<>(Arrays.asList(
                R.id.nav_dashboard, R.id.nav_projects, R.id.nav_deployments, R.id.nav_tools, R.id.nav_settings));
        AppBarConfiguration appBarConfig = new AppBarConfiguration.Builder(topDestinations)
                .setOpenableLayout(binding.drawerLayout)
                .build();

        NavigationUI.setupWithNavController(binding.toolbar, navController, appBarConfig);
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
        NavigationUI.setupWithNavController(binding.navigationView, navController);

        navController.addOnDestinationChangedListener((controller, dest, args) -> {
            boolean showBottom = topDestinations.contains(dest.getId());
            binding.bottomNav.setVisibility(showBottom ? View.VISIBLE : View.GONE);
        });
    }

    private void observeSession() {
        sessionVm.getDemoMode().observe(this, isDemo ->
                binding.tvDemoBanner.setVisibility(Boolean.TRUE.equals(isDemo) ? View.VISIBLE : View.GONE));

        sessionVm.getActiveAccount().observe(this, acc -> updateHeaderScope(acc));
    }

    private void updateHeaderScope(VercelAccount acc) {
        View header = binding.navigationView.getHeaderView(0);
        if (header == null) return;
        TextView tvAccount = header.findViewById(R.id.tv_drawer_account);
        TextView tvScope = header.findViewById(R.id.tv_drawer_scope);
        if (acc == null) {
            tvAccount.setText("Not Connected");
            tvScope.setText("Open Onboarding");
            binding.toolbar.setSubtitle(null);
        } else {
            tvAccount.setText(acc.getLabel() + " (@" + acc.getUsername() + ")");
            tvScope.setText(acc.getDisplayScope());
            binding.toolbar.setSubtitle(acc.getDisplayScope());
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) {
            navController.navigate(R.id.nav_search);
            return true;
        } else if (id == R.id.action_notifications) {
            navController.navigate(R.id.nav_notifications);
            return true;
        } else if (id == R.id.action_switch_team) {
            navController.navigate(R.id.nav_teams);
            return true;
        }
        return NavigationUI.onNavDestinationSelected(item, navController) || super.onOptionsItemSelected(item);
    }
}

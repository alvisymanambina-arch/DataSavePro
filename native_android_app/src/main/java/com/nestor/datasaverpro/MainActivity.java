package com.nestor.datasaverpro;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.databinding.ActivityMainBinding;
import com.nestor.datasaverpro.presentation.common.ProminentDisclosureDialog;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavigation, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), systemBars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(binding.bottomNavigation);

        setupNavigation();
        checkProminentDisclosure();
    }

    private void setupNavigation() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNavigation, navController);
        }
    }

    private void checkProminentDisclosure() {
        PreferenceManager prefs = new PreferenceManager(this);
        if (!prefs.isDisclosureAccepted()) {
            ProminentDisclosureDialog dialog = new ProminentDisclosureDialog(this, new ProminentDisclosureDialog.OnDisclosureResponseListener() {
                @Override
                public void onAccepted() {
                    // VPN consent is requested only when the user enables the firewall.
                }

                @Override
                public void onDeclined() {
                    // Disclosure declined
                }
            });
            dialog.show();
        }
    }
}

package com.wallet.wandroid.ui.main;

import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityMainBinding;
import com.wallet.wandroid.ui.cards.CardsFragment;
import com.wallet.wandroid.ui.explorer.ExplorerFragment;
import com.wallet.wandroid.ui.home.HomeFragment;
import com.wallet.wandroid.ui.settings.SettingsFragment;
import dagger.hilt.android.AndroidEntryPoint;

/**
 * Main container Activity with a Bottom Navigation Bar.
 * Hosts: Home (balances), Cards, Explorer, and Settings.
 */
@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Load default fragment
        loadFragment(new HomeFragment());

        binding.bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                fragment = new HomeFragment();
            } else if (id == R.id.nav_cards) {
                fragment = new CardsFragment();
            } else if (id == R.id.nav_explorer) {
                fragment = new ExplorerFragment();
            } else if (id == R.id.nav_settings) {
                fragment = new SettingsFragment();
            }

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }
            return false;
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}

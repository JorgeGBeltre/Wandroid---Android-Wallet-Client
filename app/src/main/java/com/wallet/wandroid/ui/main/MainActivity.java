package com.wallet.wandroid.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityMainBinding;
import com.wallet.wandroid.ui.cards.CardsFragment;
import com.wallet.wandroid.ui.home.HomeFragment;
import com.wallet.wandroid.ui.send.SendActivity;
import com.wallet.wandroid.ui.settings.SettingsFragment;
import com.wallet.wandroid.ui.transactions.TransactionsActivity;
import dagger.hilt.android.AndroidEntryPoint;

/**
 * Main container Activity with the reference bottom navigation:
 * Inicio · Tarjetas · [+] · Historial · Perfil.
 * Inicio/Tarjetas/Perfil swap fragments in place; the centre "+" opens Send;
 * Historial opens the transaction-history screen.
 */
@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        loadFragment(new HomeFragment());
        binding.bottomNav.navHome.post(() -> setActiveTab(binding.bottomNav.navHome));

        binding.bottomNav.navHome.setOnClickListener(v -> {
            loadFragment(new HomeFragment());
            setActiveTab(binding.bottomNav.navHome);
        });
        binding.bottomNav.navCards.setOnClickListener(v -> {
            loadFragment(new CardsFragment());
            setActiveTab(binding.bottomNav.navCards);
        });
        binding.bottomNav.navProfile.setOnClickListener(v -> {
            loadFragment(new SettingsFragment());
            setActiveTab(binding.bottomNav.navProfile);
        });
        // Historial opens its own screen; the current tab stays highlighted on return.
        binding.bottomNav.navHistory.setOnClickListener(v ->
                startActivity(new Intent(this, TransactionsActivity.class)));
        // Centre "+" quick action: send funds.
        binding.bottomNav.navFab.setOnClickListener(v ->
                startActivity(new Intent(this, SendActivity.class)));
    }

    /** Highlights the selected tab in the accent colour, animates fluid liquid socket, and dims the rest. */
    private void setActiveTab(ImageView active) {
        int accent = ContextCompat.getColor(this, R.color.nav_accent);
        int inactive = ContextCompat.getColor(this, R.color.nav_icon_inactive);
        ImageView[] tabs = {
                binding.bottomNav.navHome,
                binding.bottomNav.navCards,
                binding.bottomNav.navHistory,
                binding.bottomNav.navProfile
        };
        for (ImageView tab : tabs) {
            tab.setColorFilter(tab == active ? accent : inactive);
        }

        // Animate fluid liquid socket on the bottom bar to the center of the active tab
        if (active != null) {
            float tabCenterX = active.getX() + active.getWidth() / 2f;
            binding.bottomNav.navBar.animateToPosition(tabCenterX);
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}

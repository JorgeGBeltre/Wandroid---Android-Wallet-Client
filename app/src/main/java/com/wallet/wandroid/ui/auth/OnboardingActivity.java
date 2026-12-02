package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityOnboardingBinding;
import com.wallet.wandroid.databinding.FragmentOnboardingSlideBinding;

public class OnboardingActivity extends AppCompatActivity {
    private ActivityOnboardingBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        OnboardingAdapter adapter = new OnboardingAdapter(this);
        binding.viewPager.setAdapter(adapter);

        setupIndicators(adapter.getItemCount());
        setCurrentIndicator(0);

        binding.viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                setCurrentIndicator(position);
                if (position == adapter.getItemCount() - 1) {
                    binding.btnNext.setText("Comenzar");
                } else {
                    binding.btnNext.setText(R.string.onboarding_next);
                }
            }
        });

        binding.btnNext.setOnClickListener(v -> {
            int current = binding.viewPager.getCurrentItem();
            if (current < adapter.getItemCount() - 1) {
                binding.viewPager.setCurrentItem(current + 1);
            } else {
                finishOnboarding();
            }
        });

        binding.tvSkip.setOnClickListener(v -> finishOnboarding());
    }

    private void setupIndicators(int count) {
        ImageView[] indicators = new ImageView[count];
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        layoutParams.setMargins(8, 0, 8, 0);
        for (int i = 0; i < count; i++) {
            indicators[i] = new ImageView(getApplicationContext());
            indicators[i].setImageDrawable(androidx.core.content.ContextCompat.getDrawable(
                    getApplicationContext(), R.drawable.ic_onboarding_inactive_indicator
            ));
            binding.indicatorContainer.addView(indicators[i], layoutParams);
        }
    }

    private void setCurrentIndicator(int index) {
        int childCount = binding.indicatorContainer.getChildCount();
        for (int i = 0; i < childCount; i++) {
            ImageView imageView = (ImageView) binding.indicatorContainer.getChildAt(i);
            if (i == index) {
                imageView.setImageDrawable(androidx.core.content.ContextCompat.getDrawable(
                        getApplicationContext(), R.drawable.ic_onboarding_active_indicator
                ));
            } else {
                imageView.setImageDrawable(androidx.core.content.ContextCompat.getDrawable(
                        getApplicationContext(), R.drawable.ic_onboarding_inactive_indicator
                ));
            }
        }
    }

    private void finishOnboarding() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_completed", true).apply();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private static class OnboardingAdapter extends FragmentStateAdapter {
        public OnboardingAdapter(@NonNull AppCompatActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return OnboardingSlideFragment.newInstance(position);
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }

    public static class OnboardingSlideFragment extends Fragment {
        private FragmentOnboardingSlideBinding binding;

        public static OnboardingSlideFragment newInstance(int position) {
            OnboardingSlideFragment fragment = new OnboardingSlideFragment();
            Bundle args = new Bundle();
            args.putInt("position", position);
            fragment.setArguments(args);
            return fragment;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            binding = FragmentOnboardingSlideBinding.inflate(inflater, container, false);
            return binding.getRoot();
        }

        @Override
        public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
            super.onViewCreated(view, savedInstanceState);
            int position = getArguments() != null ? getArguments().getInt("position") : 0;
            switch (position) {
                case 0:
                    binding.tvTitle.setText("Seguridad de grado bancario");
                    binding.tvSubtitle.setText("Tus billeteras están protegidas con cifrado envolvente AES-256-GCM y puedes exportar tu frase de recuperación con verificación 2FA.");
                    binding.ivGraphic.setImageResource(R.drawable.ic_onboarding_safe);
                    break;
                case 1:
                    binding.tvTitle.setText("Envía y recibe en segundos");
                    binding.tvSubtitle.setText("Transfiere SOL, ETH, BTC y USDC al instante mediante códigos rotativos Safetix o direcciones en cadena.");
                    binding.ivGraphic.setImageResource(R.drawable.ic_onboarding_transfer);
                    break;
                case 2:
                    binding.tvTitle.setText("Todo tu portafolio en un lugar");
                    binding.tvSubtitle.setText("Consulta cotizaciones en tiempo real, métricas de rendimiento DeFi y administra tus tarjetas y recargas de forma segura.");
                    binding.ivGraphic.setImageResource(R.drawable.ic_onboarding_grow);
                    break;
            }
        }

        @Override
        public void onDestroyView() {
            super.onDestroyView();
            binding = null;
        }
    }
}

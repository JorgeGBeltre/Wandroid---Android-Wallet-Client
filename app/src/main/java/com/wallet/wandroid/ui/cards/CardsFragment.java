package com.wallet.wandroid.ui.cards;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.wallet.wandroid.databinding.FragmentCardsBinding;
import com.wallet.wandroid.domain.model.Card;
import com.wallet.wandroid.R;
import com.wallet.wandroid.presentation.viewmodel.CardsViewModel;
import com.wallet.wandroid.ui.common.StateView;
import com.wallet.wandroid.ui.paypal.PayPalActivity;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.List;

@AndroidEntryPoint
public class CardsFragment extends Fragment {
    private FragmentCardsBinding binding;
    private CardsViewModel viewModel;
    private CardsAdapter adapter;
    private StateView stateView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCardsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(CardsViewModel.class);

        adapter = new CardsAdapter(card -> {
            showCardOptions(card);
        });
        binding.rvCards.setAdapter(adapter);

        binding.fabAddCard.setOnClickListener(v -> showAddCardDialog());

        binding.btnTopUpPaypal.setOnClickListener(v -> {
            startActivity(new android.content.Intent(requireContext(), PayPalActivity.class));
        });

        stateView = new StateView(view.findViewById(R.id.stateContainer));

        getChildFragmentManager().setFragmentResultListener(
                AddCardDialogFragment.REQUEST_KEY_ADD_CARD,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> viewModel.addCard(
                        bundle.getString(AddCardDialogFragment.EXTRA_CARDHOLDER, ""),
                        bundle.getString(AddCardDialogFragment.EXTRA_TOKEN, ""),
                        bundle.getString(AddCardDialogFragment.EXTRA_LAST4, ""),
                        bundle.getString(AddCardDialogFragment.EXTRA_EXP_MONTH, ""),
                        bundle.getString(AddCardDialogFragment.EXTRA_EXP_YEAR, ""),
                        bundle.getString(AddCardDialogFragment.EXTRA_CARD_TYPE, "CARD"),
                        bundle.getString(AddCardDialogFragment.EXTRA_CARD_CATEGORY, "DEBIT"),
                        bundle.getString(AddCardDialogFragment.EXTRA_CARD_SKIN, "purple")
                ));

        setupObservers();
        viewModel.loadCards(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupObservers() {
        viewModel.getCardsState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case LOADING:
                    binding.progressBar.setVisibility(View.VISIBLE);
                    break;
                case SUCCESS:
                    binding.progressBar.setVisibility(View.GONE);
                    if (resource.data == null || resource.data.isEmpty()) {
                        binding.rvCards.setVisibility(View.GONE);
                        stateView.showEmpty(R.string.cards_empty_title, R.string.cards_empty_message);
                    } else {
                        binding.rvCards.setVisibility(View.VISIBLE);
                        stateView.hide();
                        adapter.setCards(resource.data);
                    }
                    break;
                case ERROR:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.rvCards.setVisibility(View.GONE);
                    stateView.showError(R.string.cards_error_title, R.string.state_error_message,
                            R.string.action_retry, v -> viewModel.loadCards(true));
                    break;
                case EMPTY:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.rvCards.setVisibility(View.GONE);
                    stateView.showEmpty(R.string.cards_empty_title, R.string.cards_empty_message);
                    break;
                default:
                    break;
            }
        });

        viewModel.getAddCardState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        binding.progressBar.setVisibility(View.VISIBLE);
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Card added successfully!", Toast.LENGTH_SHORT).show();
                        viewModel.loadCards(true);
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show();
                        break;
                }
            }
        });

        viewModel.getDeleteCardState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        binding.progressBar.setVisibility(View.VISIBLE);
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Card removed", Toast.LENGTH_SHORT).show();
                        viewModel.loadCards(true);
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show();
                        break;
                }
            }
        });

        viewModel.getSetDefaultCardState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        binding.progressBar.setVisibility(View.VISIBLE);
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Default card updated", Toast.LENGTH_SHORT).show();
                        viewModel.loadCards(true);
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show();
                        break;
                }
            }
        });
    }

    private void showAddCardDialog() {
        AddCardDialogFragment dialog = new AddCardDialogFragment(request -> {
            viewModel.addCard(
                    request.cardholderName,
                    request.cardToken,
                    request.last4Digits,
                    request.expirationMonth,
                    request.expirationYear,
                    request.cardType,
                    request.cardCategory,
                    request.cardSkin
            );
        });
        dialog.show(getChildFragmentManager(), "AddCard");
    }

    private void showCardOptions(Card card) {
        String[] options = {"Establecer como predeterminada", "Eliminar tarjeta"};
        new AlertDialog.Builder(requireContext())
                .setTitle("**** **** **** " + card.getLast4Digits())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) viewModel.setDefaultCard(card.getId());
                    else viewModel.deleteCard(card.getId());
                }).show();
    }
}

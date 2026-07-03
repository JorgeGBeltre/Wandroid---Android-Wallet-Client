package com.wallet.wandroid.ui.transactions;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.wallet.wandroid.R;
import com.wallet.wandroid.presentation.viewmodel.TransactionsViewModel;
import com.wallet.wandroid.ui.common.StateView;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class TransactionsActivity extends AppCompatActivity {
    private TransactionsViewModel viewModel;
    private TransactionsAdapter adapter;
    private RecyclerView rvTransactions;
    private StateView stateView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        rvTransactions = findViewById(R.id.rvTransactions);
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));

        adapter = new TransactionsAdapter();
        rvTransactions.setAdapter(adapter);

        stateView = new StateView(findViewById(R.id.stateContainer));

        viewModel = new ViewModelProvider(this).get(TransactionsViewModel.class);

        viewModel.getTransactionsState().observe(this, resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case SUCCESS:
                    if (resource.data == null || resource.data.isEmpty()) {
                        showEmptyState();
                    } else {
                        rvTransactions.setVisibility(View.VISIBLE);
                        stateView.hide();
                        adapter.setItems(resource.data);
                    }
                    break;
                case ERROR:
                    showErrorState();
                    break;
                case EMPTY:
                    showEmptyState();
                    break;
                default:
                    break;
            }
        });

        viewModel.loadTransactions(false);
    }

    private void showEmptyState() {
        rvTransactions.setVisibility(View.GONE);
        stateView.showEmpty(R.string.transactions_empty_title, R.string.transactions_empty_message);
    }

    private void showErrorState() {
        rvTransactions.setVisibility(View.GONE);
        stateView.showError(R.string.transactions_error_title, R.string.transactions_error_offline_message,
                R.string.action_retry, v -> viewModel.loadTransactions(true));
    }
}

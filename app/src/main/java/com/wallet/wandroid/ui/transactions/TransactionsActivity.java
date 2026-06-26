package com.wallet.wandroid.ui.transactions;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.wallet.wandroid.R;
import com.wallet.wandroid.presentation.viewmodel.TransactionsViewModel;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class TransactionsActivity extends AppCompatActivity {
    private TransactionsViewModel viewModel;
    private TransactionsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        RecyclerView rvTransactions = findViewById(R.id.rvTransactions);
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));

        adapter = new TransactionsAdapter();
        rvTransactions.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(TransactionsViewModel.class);

        viewModel.getTransactionsState().observe(this, resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case SUCCESS:
                        adapter.setItems(resource.data);
                        break;
                    case ERROR:
                        Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show();
                        break;
                }
            }
        });

        viewModel.loadTransactions(false);
    }
}

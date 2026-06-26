package com.wallet.wandroid.ui.transactions;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.wallet.wandroid.R;
import com.wallet.wandroid.domain.model.Transaction;
import java.util.ArrayList;
import java.util.List;

public class TransactionsAdapter extends RecyclerView.Adapter<TransactionsAdapter.TxViewHolder> {

    private List<Transaction> items = new ArrayList<>();

    public void setItems(List<Transaction> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TxViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TxViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TxViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TxViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle;
        private final TextView tvSubtitle;
        private final TextView tvAmount;

        TxViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }

        void bind(Transaction tx) {
            tvTitle.setText(tx.getTitle());
            tvSubtitle.setText(tx.getSubtitle());
            tvAmount.setText(tx.getAmount());
            int colorRes = tx.isIncoming() ? R.color.success : R.color.error;
            tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), colorRes));
        }
    }
}

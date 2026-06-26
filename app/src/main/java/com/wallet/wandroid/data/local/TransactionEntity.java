package com.wallet.wandroid.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions")
public class TransactionEntity {
    @PrimaryKey
    @NonNull
    public String id;
    public String title;
    public String subtitle;
    public String amount;
    public boolean incoming;
    public long timestamp;

    public TransactionEntity() {
        this.id = "";
    }

    @Ignore
    public TransactionEntity(@NonNull String id, String title, String subtitle, String amount, boolean incoming, long timestamp) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.amount = amount;
        this.incoming = incoming;
        this.timestamp = timestamp;
    }
}

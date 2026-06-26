package com.wallet.wandroid.domain.model;

public class Transaction {
    private final String id;
    private final String title;
    private final String subtitle;
    private final String amount;
    private final boolean incoming;

    public Transaction(String id, String title, String subtitle, String amount, boolean incoming) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.amount = amount;
        this.incoming = incoming;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public String getAmount() { return amount; }
    public boolean isIncoming() { return incoming; }
}

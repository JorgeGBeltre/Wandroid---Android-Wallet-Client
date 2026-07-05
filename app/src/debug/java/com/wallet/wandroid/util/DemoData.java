package com.wallet.wandroid.util;

import com.wallet.wandroid.network.AddCardRequest;
import com.wallet.wandroid.network.CardResponse;
import com.wallet.wandroid.network.WalletDto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * In-memory fake data for DEMO MODE (offline, no backend).
 *
 * <p>Activated when the saved session token equals {@link #DEMO_TOKEN}
 * (see {@link TokenManager#isDemoMode()}). Lets every screen render realistic
 * content while the backend isn't available. Cards are mutable so add / delete /
 * set-default behave during the session; data resets when the process restarts.
 */
public final class DemoData {

    /** Token written by the demo login shortcut in LoginActivity. */
    public static final String DEMO_TOKEN = "demo-token";

    private DemoData() { }

    // ===== Wallets =====
    public static List<WalletDto> wallets() {
        List<WalletDto> list = new ArrayList<>();

        WalletDto eth = new WalletDto();
        eth.id = "demo-wallet-eth";
        eth.walletName = "Main Wallet";
        eth.publicAddress = "0xDemoAddress1234567890ABCDEF";
        eth.blockchainNetwork = "ETH";
        eth.balance = 2.4815;
        list.add(eth);

        WalletDto usdt = new WalletDto();
        usdt.id = "demo-wallet-usdt";
        usdt.walletName = "Savings";
        usdt.publicAddress = "0xDemoSavings0987654321FEDCBA";
        usdt.blockchainNetwork = "USDT";
        usdt.balance = 1250.00;
        list.add(usdt);

        return list;
    }

    // ===== Prices (fallback for demo mode — no live price oracle) =====
    public static Map<String, Double> prices() {
        Map<String, Double> prices = new HashMap<>();
        prices.put("ETH", 3120.50);
        prices.put("BTC", 92450.0);
        prices.put("SOL", 145.50);
        prices.put("USDC", 1.00);
        prices.put("USDT", 1.00);
        return prices;
    }

    // ===== DeFi yields (demo mode has no live feed — show the honest empty state, never a fabricated APY) =====
    public static List<com.wallet.wandroid.domain.model.Yield> yields() {
        return new ArrayList<>();
    }

    // ===== Cards (mutable for the session) =====
    private static List<CardResponse> cards;

    public static List<CardResponse> cards() {
        if (cards == null) {
            cards = seedCards();
        }
        return cards;
    }

    private static List<CardResponse> seedCards() {
        List<CardResponse> list = new ArrayList<>();
        list.add(card("demo-card-1", "Demo User", "4242", "VISA", "Crédito", 12, 2028, true, "purple"));
        list.add(card("demo-card-2", "Demo User", "5454", "Mastercard", "Débito", 6, 2027, false, "dark"));
        return list;
    }

    private static CardResponse card(String id, String holder, String last4, String type,
                                     String category, int month, int year, boolean isDefault, String skin) {
        CardResponse c = new CardResponse();
        c.id = id;
        c.cardholderName = holder;
        c.last4Digits = last4;
        c.maskedNumber = "**** **** **** " + last4;
        c.expirationMonth = String.format("%02d", month);
        c.expirationYear = String.valueOf(year);
        c.cardType = type;
        c.cardCategory = category;
        c.isDefault = isDefault;
        c.cardSkin = skin != null ? skin : "purple";
        return c;
    }

    /** Adds a card built from the add-card form. Returns the created card. */
    public static CardResponse addCard(AddCardRequest req) {
        String last4 = req.cardNumber != null && req.cardNumber.length() >= 4
                ? req.cardNumber.substring(req.cardNumber.length() - 4)
                : "0000";
        CardResponse c = card(
                "demo-card-" + (cards().size() + 1),
                req.cardholderName,
                last4,
                req.cardType,
                req.cardCategory,
                parseOr(req.expirationMonth, 1),
                parseOr(req.expirationYear, 2030),
                cards().isEmpty(),
                req.cardSkin);
        cards().add(c);
        return c;
    }

    public static void deleteCard(String cardId) {
        Iterator<CardResponse> it = cards().iterator();
        while (it.hasNext()) {
            if (it.next().id.equals(cardId)) {
                it.remove();
                return;
            }
        }
    }

    public static void setDefaultCard(String cardId) {
        for (CardResponse c : cards()) {
            c.isDefault = c.id.equals(cardId);
        }
    }

    private static int parseOr(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    // ===== Transactions =====
    public static List<Transaction> transactions() {
        List<Transaction> list = new ArrayList<>();
        list.add(new Transaction("Recibido de Ana", "Hoy · 14:32", "+0.5000 ETH", true));
        list.add(new Transaction("Recarga PayPal", "Hoy · 09:10", "+150.00 USD", true));
        list.add(new Transaction("Enviado a Carlos", "Ayer · 19:45", "-0.2500 ETH", false));
        list.add(new Transaction("Pago tarjeta VISA", "23 Jun · 11:02", "-49.99 USD", false));
        list.add(new Transaction("Recibido de Marta", "21 Jun · 16:20", "+1000.00 USDT", true));
        return list;
    }

    public static class Transaction {
        public final String title;
        public final String subtitle;
        public final String amount;
        public final boolean incoming;

        public Transaction(String title, String subtitle, String amount, boolean incoming) {
            this.title = title;
            this.subtitle = subtitle;
            this.amount = amount;
            this.incoming = incoming;
        }
    }
}

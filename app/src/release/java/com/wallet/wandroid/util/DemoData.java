package com.wallet.wandroid.util;

import com.wallet.wandroid.network.AddCardRequest;
import com.wallet.wandroid.network.CardResponse;
import com.wallet.wandroid.network.WalletDto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RELEASE STUB — no demo payload ever ships.
 *
 * <p>The real, offline demo dataset lives in the <b>debug</b> source set
 * ({@code app/src/debug/java/com/wallet/wandroid/util/DemoData.java}). This
 * release-variant copy mirrors that class's public surface (same package, class
 * name, method signatures and the {@link #DEMO_TOKEN} constant with the same
 * value) so main-source code compiles unchanged, but every provider returns an
 * empty result. In a release build the demo login is additionally blocked by the
 * {@code BuildConfig.DEBUG} gate in {@code AuthRepositoryImpl}, so this class is
 * never reached at runtime — it exists purely to satisfy compilation.
 */
public final class DemoData {

    /** Kept identical to the debug value so {@code TokenManager.isDemoMode()} compiles and behaves consistently. */
    public static final String DEMO_TOKEN = "demo-token";

    private DemoData() { }

    // ===== Wallets =====
    public static List<WalletDto> wallets() {
        return new ArrayList<>();
    }

    // ===== Prices =====
    public static Map<String, Double> prices() {
        return new HashMap<>();
    }

    // ===== DeFi yields =====
    public static List<com.wallet.wandroid.domain.model.Yield> yields() {
        return new ArrayList<>();
    }

    // ===== Cards =====
    public static List<CardResponse> cards() {
        return new ArrayList<>();
    }

    public static CardResponse addCard(AddCardRequest req) {
        return null;
    }

    public static void deleteCard(String cardId) {
        // no-op: release ships no demo cards
    }

    public static void setDefaultCard(String cardId) {
        // no-op: release ships no demo cards
    }

    // ===== Transactions =====
    public static List<Transaction> transactions() {
        return new ArrayList<>();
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

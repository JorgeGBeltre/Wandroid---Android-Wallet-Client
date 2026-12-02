package com.wallet.wandroid.domain.model;

/** A single real DeFi yield opportunity (project, symbol, APY, chain) from the backend's feed. */
public class Yield {
    private final String project;
    private final String symbol;
    private final double apy;
    private final String chain;

    public Yield(String project, String symbol, double apy, String chain) {
        this.project = project;
        this.symbol = symbol;
        this.apy = apy;
        this.chain = chain;
    }

    public String getProject() { return project; }
    public String getSymbol() { return symbol; }
    public double getApy() { return apy; }
    public String getChain() { return chain; }
}

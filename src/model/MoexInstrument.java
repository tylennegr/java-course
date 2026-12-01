package model;

import java.util.Objects;

public final class MoexInstrument {
    private final String ticker;
    private final String name;
    private final String shortName;
    private final String isin;
    private final String type;

    public MoexInstrument(String ticker, String name, String shortName, String isin, String type) {
        this.ticker = ticker;
        this.name = name;
        this.shortName = shortName;
        this.isin = isin;
        this.type = type;
    }

    public String getTicker() {
        return ticker;
    }

    public String getName() {
        return name;
    }

    public String getShortName() {
        return shortName;
    }

    public String getIsin() {
        return isin;
    }

    public String getType() {
        return type;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MoexInstrument that)) return false;
        return Objects.equals(ticker, that.ticker)
                && Objects.equals(name, that.name)
                && Objects.equals(shortName, that.shortName)
                && Objects.equals(isin, that.isin)
                && Objects.equals(type, that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticker, name, shortName, isin, type);
    }

    @Override
    public String toString() {
        return "MoexInstrument[" + "ticker=" + ticker + ", " + "name=" + name + ", " + "shortName=" + shortName + ", " + "isin=" + isin + ", " + "type=" + type + "]";
    }
}

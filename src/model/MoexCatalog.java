package model;

import java.util.List;
import java.time.Instant;
import java.util.Objects;

public final class MoexCatalog {
    private final List<MoexInstrument> instruments;
    private final Instant expires;

    public MoexCatalog(List<MoexInstrument> instruments, Instant expires) {
        this.instruments = instruments;
        this.expires = expires;
    }

    public List<MoexInstrument> getInstruments() {
        return instruments;
    }

    public Instant getExpires() {
        return expires;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MoexCatalog that)) return false;
        return Objects.equals(instruments, that.instruments)
                && Objects.equals(expires, that.expires);
    }

    @Override
    public int hashCode() {
        return Objects.hash(instruments, expires);
    }

    @Override
    public String toString() {
        return "MoexCatalog[" + "instruments=" + instruments + ", " + "expires=" + expires + "]";
    }
}

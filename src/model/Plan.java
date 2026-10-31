package model;

import java.math.BigDecimal;

public class Plan {
    private BigDecimal nominal;
    private BigDecimal real;

    public Plan() {
    }

    public Plan(BigDecimal nominal, BigDecimal real) {
        this.nominal = nominal;
        this.real = real;
    }

    public BigDecimal getNominal() {
        return nominal;
    }

    public void setNominal(BigDecimal nominal) {
        this.nominal = nominal;
    }

    public BigDecimal getReal() {
        return real;
    }

    public void setReal(BigDecimal real) {
        this.real = real;
    }

    @Override
    public String toString() {
        return "Plan[nominal=" + nominal + ", real=" + real + "]";
    }
}

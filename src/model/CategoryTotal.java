package model;

import java.math.BigDecimal;

public class CategoryTotal {
    private String category;
    private String kind;
    private BigDecimal amount;

    public CategoryTotal() {
    }

    public CategoryTotal(String category, String kind, BigDecimal amount) {
        this.category = category;
        this.kind = kind;
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    @Override
    public String toString() {
        return "CategoryTotal[category=" + category + ", kind=" + kind + ", amount=" + amount + "]";
    }
}

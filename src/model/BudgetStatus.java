package model;

import java.math.BigDecimal;

public class BudgetStatus {
    private long categoryId;
    private String category;
    private BigDecimal limit;
    private BigDecimal spent;

    public BudgetStatus() {
    }

    public BudgetStatus(long categoryId, String category, BigDecimal limit, BigDecimal spent) {
        this.categoryId = categoryId;
        this.category = category;
        this.limit = limit;
        this.spent = spent;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public void setLimit(BigDecimal limit) {
        this.limit = limit;
    }

    public BigDecimal getSpent() {
        return spent;
    }

    public void setSpent(BigDecimal spent) {
        this.spent = spent;
    }

    public BigDecimal remaining() {
        return limit.subtract(spent);
    }

    @Override
    public String toString() {
        return "BudgetStatus[categoryId=" + categoryId + ", category=" + category + ", limit=" + limit + ", spent=" + spent + "]";
    }
}

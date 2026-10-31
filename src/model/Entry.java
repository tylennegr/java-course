package model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Entry {
    private long id;
    private long accountId;
    private long categoryId;
    private String kind;
    private BigDecimal amount;
    private LocalDate date;
    private String note;

    public Entry() {
    }

    public Entry(long id, long accountId, long categoryId, String kind, BigDecimal amount, LocalDate date, String note) {
        this.id = id;
        this.accountId = accountId;
        this.categoryId = categoryId;
        this.kind = kind;
        this.amount = amount;
        this.date = date;
        this.note = note;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getAccountId() {
        return accountId;
    }

    public void setAccountId(long accountId) {
        this.accountId = accountId;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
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

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    @Override
    public String toString() {
        return "Entry[id=" + id + ", accountId=" + accountId + ", categoryId=" + categoryId + ", kind=" + kind + ", amount=" + amount + ", date=" + date + ", note=" + note + "]";
    }
}

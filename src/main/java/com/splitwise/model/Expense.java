package com.splitwise.model;

import java.util.List;

public class Expense {
    private final String id;
    private String description;
    private double amount;
    private User paidBy;
    private SplitType splitType;
    private List<Split> splits;
    private final String groupId;
    private boolean deleted;

    public Expense(String id, String description, double amount, User paidBy,
                   SplitType splitType, List<Split> splits, String groupId) {
        this.id = id;
        this.description = description;
        this.amount = amount;
        this.paidBy = paidBy;
        this.splitType = splitType;
        this.splits = splits;
        this.groupId = groupId;
        this.deleted = false;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public User getPaidBy() {
        return paidBy;
    }

    public void setPaidBy(User paidBy) {
        this.paidBy = paidBy;
    }

    public SplitType getSplitType() {
        return splitType;
    }

    public void setSplitType(SplitType splitType) {
        this.splitType = splitType;
    }

    public List<Split> getSplits() {
        return splits;
    }

    public void setSplits(List<Split> splits) {
        this.splits = splits;
    }

    public String getGroupId() {
        return groupId;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    @Override
    public String toString() {
        return "Expense{id='" + id + "', description='" + description +
                "', amount=" + amount + ", paidBy=" + paidBy.getName() +
                ", splitType=" + splitType + ", groupId='" + groupId +
                "', deleted=" + deleted + "}";
    }
}

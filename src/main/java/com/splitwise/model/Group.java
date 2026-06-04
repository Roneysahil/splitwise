package com.splitwise.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Group {
    private final String id;
    private final String name;
    private final List<User> members;
    private final List<Expense> expenses;
    // balances within this group: userId -> (otherUserId -> amount)
    // positive means otherUser owes this user
    private final Map<String, Map<String, Double>> balances;

    public Group(String id, String name) {
        this.id = id;
        this.name = name;
        this.members = new ArrayList<>();
        this.expenses = new ArrayList<>();
        this.balances = new HashMap<>();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<User> getMembers() {
        return members;
    }

    public List<Expense> getExpenses() {
        return expenses;
    }

    public Map<String, Map<String, Double>> getBalances() {
        return balances;
    }

    public void addMember(User user) {
        if (members.stream().noneMatch(m -> m.getId().equals(user.getId()))) {
            members.add(user);
            balances.put(user.getId(), new HashMap<>());
        }
    }

    public boolean isMember(User user) {
        return members.stream().anyMatch(m -> m.getId().equals(user.getId()));
    }

    public void addExpense(Expense expense) {
        expenses.add(expense);
    }

    public void updateBalance(String userId, String otherUserId, double amount) {
        balances.get(userId).merge(otherUserId, amount, Double::sum);
    }

    @Override
    public String toString() {
        return "Group{id='" + id + "', name='" + name + "', members=" + members.size() + "}";
    }
}

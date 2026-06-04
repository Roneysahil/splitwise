package com.splitwise.service;

import com.splitwise.model.Expense;
import com.splitwise.model.Group;
import com.splitwise.model.Split;
import com.splitwise.model.SplitType;
import com.splitwise.model.User;
import com.splitwise.strategy.SplitStrategy;
import com.splitwise.strategy.SplitStrategyFactory;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;

public class SplitwiseService {
    private final Map<String, User> users;
    private final Map<String, Group> groups;

    public SplitwiseService() {
        this.users = new HashMap<>();
        this.groups = new HashMap<>();
    }

    public User addUser(String name, String email) {
        String id = UUID.randomUUID().toString();
        User user = new User(id, name, email);
        users.put(id, user);
        return user;
    }

    public Group createGroup(String name, List<User> members) {
        String id = UUID.randomUUID().toString();
        Group group = new Group(id, name);
        for (User member : members) {
            group.addMember(member);
        }
        groups.put(id, group);
        return group;
    }

    public void addMemberToGroup(Group group, User user) {
        group.addMember(user);
    }

    /**
     * Adds an expense within a group. All participants must be members of the group.
     * Uses SplitStrategyFactory to resolve the appropriate split calculation strategy.
     */
    public Expense addExpense(Group group, String description, double amount, User paidBy,
                              SplitType splitType, List<Split> splits) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Expense amount must be positive.");
        }
        if (splits == null || splits.isEmpty()) {
            throw new IllegalArgumentException("Splits cannot be empty.");
        }

        // Validate group membership
        if (!group.isMember(paidBy)) {
            throw new IllegalArgumentException("Payer '" + paidBy.getName() + "' is not a member of group '" + group.getName() + "'.");
        }
        for (Split split : splits) {
            if (!group.isMember(split.getUser())) {
                throw new IllegalArgumentException("User '" + split.getUser().getName() + "' is not a member of group '" + group.getName() + "'.");
            }
        }

        // Get strategy from factory, validate, and calculate splits
        SplitStrategy strategy = SplitStrategyFactory.getStrategy(splitType);
        strategy.validate(amount, splits);
        strategy.calculateSplits(amount, splits);

        String id = UUID.randomUUID().toString();
        Expense expense = new Expense(id, description, amount, paidBy, splitType, splits, group.getId());
        group.addExpense(expense);

        // Update group-level balances
        for (Split split : splits) {
            User participant = split.getUser();
            if (!participant.getId().equals(paidBy.getId())) {
                group.updateBalance(paidBy.getId(), participant.getId(), split.getAmount());
                group.updateBalance(participant.getId(), paidBy.getId(), -split.getAmount());
            }
        }

        return expense;
    }

    /**
     * Shows balances for a user within a specific group.
     */
    public void showGroupBalances(Group group, User user) {
        Map<String, Double> userBalances = group.getBalances().get(user.getId());
        if (userBalances == null || userBalances.isEmpty()) {
            System.out.println(user.getName() + " has no balances in group '" + group.getName() + "'.");
            return;
        }
        System.out.println(user.getName() + " in group '" + group.getName() + "':");
        for (Map.Entry<String, Double> entry : userBalances.entrySet()) {
            User other = users.get(entry.getKey());
            double amount = entry.getValue();
            if (amount > 0) {
                System.out.println("  " + other.getName() + " owes " + user.getName() + ": " + String.format("%.2f", amount));
            } else if (amount < 0) {
                System.out.println("  " + user.getName() + " owes " + other.getName() + ": " + String.format("%.2f", -amount));
            }
        }
    }

    /**
     * Shows overall balances for a user across all groups.
     * This is a read-only global summary — no global transactions exist.
     */
    public void showOverallBalances(User user) {
        Map<String, Double> aggregated = new HashMap<>();

        for (Group group : groups.values()) {
            Map<String, Double> groupBalances = group.getBalances().get(user.getId());
            if (groupBalances != null) {
                for (Map.Entry<String, Double> entry : groupBalances.entrySet()) {
                    aggregated.merge(entry.getKey(), entry.getValue(), Double::sum);
                }
            }
        }

        if (aggregated.isEmpty()) {
            System.out.println(user.getName() + " has no balances.");
            return;
        }

        System.out.println(user.getName() + " (overall):");
        for (Map.Entry<String, Double> entry : aggregated.entrySet()) {
            User other = users.get(entry.getKey());
            double amount = entry.getValue();
            if (amount > 0) {
                System.out.println("  " + other.getName() + " owes " + user.getName() + ": " + String.format("%.2f", amount));
            } else if (amount < 0) {
                System.out.println("  " + user.getName() + " owes " + other.getName() + ": " + String.format("%.2f", -amount));
            }
        }
    }

    /**
     * Settles the balance between two users within a group.
     * The payer (who owes money) pays the payee (who is owed money) a specified amount.
     * If amount is not specified, settles the full outstanding balance.
     */
    public void settleBalance(Group group, User payer, User payee, double amount) {
        if (!group.isMember(payer)) {
            throw new IllegalArgumentException("User '" + payer.getName() + "' is not a member of group '" + group.getName() + "'.");
        }
        if (!group.isMember(payee)) {
            throw new IllegalArgumentException("User '" + payee.getName() + "' is not a member of group '" + group.getName() + "'.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Settlement amount must be positive.");
        }

        Map<String, Double> payerBalances = group.getBalances().get(payer.getId());
        double currentOwed = 0;
        if (payerBalances != null) {
            currentOwed = payerBalances.getOrDefault(payee.getId(), 0.0);
        }

        // currentOwed is negative if payer owes payee
        if (currentOwed >= 0) {
            throw new IllegalArgumentException(payer.getName() + " does not owe " + payee.getName() + " anything in group '" + group.getName() + "'.");
        }

        double absoluteOwed = -currentOwed;
        if (amount > absoluteOwed + 0.01) {
            throw new IllegalArgumentException("Settlement amount (" + amount + ") exceeds what " +
                    payer.getName() + " owes " + payee.getName() + " (" + String.format("%.2f", absoluteOwed) + ").");
        }

        // Adjust balances: reduce what payer owes payee
        group.updateBalance(payer.getId(), payee.getId(), amount);
        group.updateBalance(payee.getId(), payer.getId(), -amount);
    }

    /**
     * Settles the full balance between two users within a group.
     */
    public void settleBalance(Group group, User payer, User payee) {
        if (!group.isMember(payer)) {
            throw new IllegalArgumentException("User '" + payer.getName() + "' is not a member of group '" + group.getName() + "'.");
        }
        if (!group.isMember(payee)) {
            throw new IllegalArgumentException("User '" + payee.getName() + "' is not a member of group '" + group.getName() + "'.");
        }

        Map<String, Double> payerBalances = group.getBalances().get(payer.getId());
        double currentOwed = 0;
        if (payerBalances != null) {
            currentOwed = payerBalances.getOrDefault(payee.getId(), 0.0);
        }

        if (currentOwed >= 0) {
            throw new IllegalArgumentException(payer.getName() + " does not owe " + payee.getName() + " anything in group '" + group.getName() + "'.");
        }

        double absoluteOwed = -currentOwed;
        settleBalance(group, payer, payee, absoluteOwed);
    }

    /**
     * Edits an existing expense. Reverses old balances, applies new splits, and updates balances.
     * Cannot edit a deleted expense.
     */
    public Expense editExpense(Group group, String expenseId, String newDescription, double newAmount,
                               User newPaidBy, SplitType newSplitType, List<Split> newSplits) {
        Expense expense = findExpense(group, expenseId);

        if (expense.isDeleted()) {
            throw new IllegalArgumentException("Cannot edit a deleted expense.");
        }

        // Reverse old balances
        reverseBalances(group, expense);

        // Validate new data
        if (newAmount <= 0) {
            throw new IllegalArgumentException("Expense amount must be positive.");
        }
        if (newSplits == null || newSplits.isEmpty()) {
            throw new IllegalArgumentException("Splits cannot be empty.");
        }
        if (!group.isMember(newPaidBy)) {
            throw new IllegalArgumentException("Payer '" + newPaidBy.getName() + "' is not a member of group '" + group.getName() + "'.");
        }
        for (Split split : newSplits) {
            if (!group.isMember(split.getUser())) {
                throw new IllegalArgumentException("User '" + split.getUser().getName() + "' is not a member of group '" + group.getName() + "'.");
            }
        }

        // Calculate new splits via strategy
        SplitStrategy strategy = SplitStrategyFactory.getStrategy(newSplitType);
        strategy.validate(newAmount, newSplits);
        strategy.calculateSplits(newAmount, newSplits);

        // Update expense fields
        expense.setDescription(newDescription);
        expense.setAmount(newAmount);
        expense.setPaidBy(newPaidBy);
        expense.setSplitType(newSplitType);
        expense.setSplits(newSplits);

        // Apply new balances
        applyBalances(group, expense);

        return expense;
    }

    /**
     * Soft-deletes an expense. The expense remains in the list but is marked as deleted.
     * Balances are reversed.
     */
    public void deleteExpense(Group group, String expenseId) {
        Expense expense = findExpense(group, expenseId);

        if (expense.isDeleted()) {
            throw new IllegalArgumentException("Expense is already deleted.");
        }

        // Reverse balances
        reverseBalances(group, expense);

        // Mark as deleted
        expense.setDeleted(true);
    }

    public List<Group> getGroupsForUser(User user) {
        List<Group> userGroups = new ArrayList<>();
        for (Group group : groups.values()) {
            if (group.isMember(user)) {
                userGroups.add(group);
            }
        }
        return userGroups;
    }

    /**
     * Simplifies debts within a group using max-heap / min-heap approach.
     * Returns a list of simplified transactions as "payer -> payee : amount" entries.
     * This does NOT mutate group balances — it returns what the optimal settlements would be.
     */
    public List<String> simplifyGroupDebts(Group group) {
        List<String> transactions = new ArrayList<>();

        // Step 1: Compute net balance for each member
        // For each user, net = sum of all their balance entries (positive = creditor, negative = debtor)
        Map<String, Double> netBalances = new HashMap<>();
        Map<String, Map<String, Double>> groupBalances = group.getBalances();

        for (User member : group.getMembers()) {
            double net = 0.0;
            Map<String, Double> userBalances = groupBalances.get(member.getId());
            if (userBalances != null) {
                for (double val : userBalances.values()) {
                    net += val;
                }
            }
            netBalances.put(member.getId(), net);
        }

        // Step 2: Separate into creditors (max-heap) and debtors (min-heap)
        // Max-heap: largest creditor on top (descending order of net balance)
        PriorityQueue<Map.Entry<String, Double>> maxHeap = new PriorityQueue<>(
                (a, b) -> Double.compare(b.getValue(), a.getValue())
        );
        // Min-heap: largest debtor on top (ascending order, most negative first)
        PriorityQueue<Map.Entry<String, Double>> minHeap = new PriorityQueue<>(
                Comparator.comparingDouble(Map.Entry::getValue)
        );

        for (Map.Entry<String, Double> entry : netBalances.entrySet()) {
            double net = entry.getValue();
            if (net > 0.01) {
                maxHeap.offer(new AbstractMap.SimpleEntry<>(entry.getKey(), net));
            } else if (net < -0.01) {
                minHeap.offer(new AbstractMap.SimpleEntry<>(entry.getKey(), net));
            }
        }

        // Step 3: Greedily match largest debtor with largest creditor
        while (!maxHeap.isEmpty() && !minHeap.isEmpty()) {
            Map.Entry<String, Double> creditorEntry = maxHeap.poll();
            Map.Entry<String, Double> debtorEntry = minHeap.poll();

            String creditorId = creditorEntry.getKey();
            double credit = creditorEntry.getValue();

            String debtorId = debtorEntry.getKey();
            double debt = -debtorEntry.getValue(); // make positive

            double settleAmount = Math.min(credit, debt);

            User creditor = findUserById(creditorId);
            User debtor = findUserById(debtorId);

            transactions.add(debtor.getName() + " pays " + creditor.getName() + ": " + String.format("%.2f", settleAmount));

            double remainingCredit = credit - settleAmount;
            double remainingDebt = debt - settleAmount;

            if (remainingCredit > 0.01) {
                maxHeap.offer(new AbstractMap.SimpleEntry<>(creditorId, remainingCredit));
            }
            if (remainingDebt > 0.01) {
                minHeap.offer(new AbstractMap.SimpleEntry<>(debtorId, -remainingDebt));
            }
        }

        return transactions;
    }

    private User findUserById(String userId) {
        User user = users.get(userId);
        if (user == null) {
            throw new IllegalArgumentException("User with id '" + userId + "' not found.");
        }
        return user;
    }

    private Expense findExpense(Group group, String expenseId) {
        for (Expense e : group.getExpenses()) {
            if (e.getId().equals(expenseId)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Expense with id '" + expenseId + "' not found in group '" + group.getName() + "'.");
    }

    private void reverseBalances(Group group, Expense expense) {
        for (Split split : expense.getSplits()) {
            User participant = split.getUser();
            if (!participant.getId().equals(expense.getPaidBy().getId())) {
                group.updateBalance(expense.getPaidBy().getId(), participant.getId(), -split.getAmount());
                group.updateBalance(participant.getId(), expense.getPaidBy().getId(), split.getAmount());
            }
        }
    }

    private void applyBalances(Group group, Expense expense) {
        for (Split split : expense.getSplits()) {
            User participant = split.getUser();
            if (!participant.getId().equals(expense.getPaidBy().getId())) {
                group.updateBalance(expense.getPaidBy().getId(), participant.getId(), split.getAmount());
                group.updateBalance(participant.getId(), expense.getPaidBy().getId(), -split.getAmount());
            }
        }
    }
}

package com.splitwise;

import com.splitwise.model.Expense;
import com.splitwise.model.Group;
import com.splitwise.model.Split;
import com.splitwise.model.SplitType;
import com.splitwise.model.User;
import com.splitwise.service.SplitwiseService;

import java.util.Arrays;
import java.util.List;

public class App {
    public static void main(String[] args) {
        SplitwiseService service = new SplitwiseService();

        // Create users
        User alice = service.addUser("Alice", "alice@example.com");
        User bob = service.addUser("Bob", "bob@example.com");
        User charlie = service.addUser("Charlie", "charlie@example.com");

        // Create a group — all expenses must belong to a group
        Group tripGroup = service.createGroup("Goa Trip", Arrays.asList(alice, bob, charlie));
        System.out.println("Created group: " + tripGroup);

        // Add expense: Alice pays 300 for dinner, split equally
        Expense e1 = service.addExpense(
                tripGroup, "Dinner", 300.0, alice, SplitType.EQUAL,
                Arrays.asList(new Split(alice, 0), new Split(bob, 0), new Split(charlie, 0))
        );
        System.out.println("Added: " + e1);

        // Add expense: Bob pays 500 for travel, exact split
        Expense e2 = service.addExpense(
                tripGroup, "Travel", 500.0, bob, SplitType.EXACT,
                Arrays.asList(new Split(alice, 200), new Split(bob, 150), new Split(charlie, 150))
        );
        System.out.println("Added: " + e2);

        // Another group
        Group flatGroup = service.createGroup("Flat Expenses", Arrays.asList(alice, bob));

        // Add expense: Alice pays 1000 rent, split 60-40
        Expense e3 = service.addExpense(
                flatGroup, "Rent", 1000.0, alice, SplitType.PERCENT,
                Arrays.asList(new Split(alice, 60), new Split(bob, 40))
        );
        System.out.println("Added: " + e3);

        // Show group balances
        System.out.println("\n--- Goa Trip Balances ---");
        service.showGroupBalances(tripGroup, alice);
        service.showGroupBalances(tripGroup, bob);
        service.showGroupBalances(tripGroup, charlie);

        System.out.println("\n--- Flat Expenses Balances ---");
        service.showGroupBalances(flatGroup, alice);
        service.showGroupBalances(flatGroup, bob);

        // Show overall balances (aggregated across all groups, read-only)
        System.out.println("\n--- Overall Balances ---");
        service.showOverallBalances(alice);
        service.showOverallBalances(bob);
        service.showOverallBalances(charlie);

        // Simplify debts
        System.out.println("\n--- Simplified Debts (Goa Trip) ---");
        List<String> simplified = service.simplifyGroupDebts(tripGroup);
        for (String txn : simplified) {
            System.out.println("  " + txn);
        }

        System.out.println("\n--- Simplified Debts (Flat Expenses) ---");
        List<String> simplifiedFlat = service.simplifyGroupDebts(flatGroup);
        for (String txn : simplifiedFlat) {
            System.out.println("  " + txn);
        }
    }
}

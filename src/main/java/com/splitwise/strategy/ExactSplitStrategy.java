package com.splitwise.strategy;

import com.splitwise.model.Split;

import java.util.List;

public class ExactSplitStrategy implements SplitStrategy {

    @Override
    public List<Split> calculateSplits(double amount, List<Split> splits) {
        // Amounts are already set by the caller; just return as-is
        return splits;
    }

    @Override
    public void validate(double amount, List<Split> splits) {
        double total = splits.stream().mapToDouble(Split::getAmount).sum();
        if (Math.abs(total - amount) > 0.01) {
            throw new IllegalArgumentException(
                    "Split amounts (" + total + ") do not add up to the expense amount (" + amount + ").");
        }
    }
}

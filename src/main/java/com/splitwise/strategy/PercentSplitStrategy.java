package com.splitwise.strategy;

import com.splitwise.model.Split;

import java.util.List;

public class PercentSplitStrategy implements SplitStrategy {

    @Override
    public List<Split> calculateSplits(double amount, List<Split> splits) {
        for (Split split : splits) {
            split.setAmount(amount * split.getAmount() / 100.0);
        }
        return splits;
    }

    @Override
    public void validate(double amount, List<Split> splits) {
        double totalPercent = splits.stream().mapToDouble(Split::getAmount).sum();
        if (Math.abs(totalPercent - 100.0) > 0.01) {
            throw new IllegalArgumentException(
                    "Split percentages (" + totalPercent + ") do not add up to 100.");
        }
    }
}

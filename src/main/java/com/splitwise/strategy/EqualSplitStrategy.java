package com.splitwise.strategy;

import com.splitwise.model.Split;

import java.util.List;

public class EqualSplitStrategy implements SplitStrategy {

    @Override
    public List<Split> calculateSplits(double amount, List<Split> splits) {
        double splitAmount = amount / splits.size();
        for (Split split : splits) {
            split.setAmount(splitAmount);
        }
        return splits;
    }

    @Override
    public void validate(double amount, List<Split> splits) {
        // No extra validation needed for equal splits
    }
}

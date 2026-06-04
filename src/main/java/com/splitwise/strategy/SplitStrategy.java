package com.splitwise.strategy;

import com.splitwise.model.Split;

import java.util.List;

public interface SplitStrategy {
    List<Split> calculateSplits(double amount, List<Split> splits);
    void validate(double amount, List<Split> splits);
}

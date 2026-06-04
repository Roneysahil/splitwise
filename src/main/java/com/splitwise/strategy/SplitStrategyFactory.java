package com.splitwise.strategy;

import com.splitwise.model.SplitType;

public class SplitStrategyFactory {

    public static SplitStrategy getStrategy(SplitType splitType) {
        switch (splitType) {
            case EQUAL:
                return new EqualSplitStrategy();
            case EXACT:
                return new ExactSplitStrategy();
            case PERCENT:
                return new PercentSplitStrategy();
            default:
                throw new IllegalArgumentException("Unknown split type: " + splitType);
        }
    }
}

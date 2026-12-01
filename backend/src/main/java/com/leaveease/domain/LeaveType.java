package com.leaveease.domain;

/** Leave types and how many days of each an employee gets per calendar year. */
public enum LeaveType {
    CASUAL(12),
    SICK(10),
    EARNED(15);

    private final int annualAllowance;

    LeaveType(int annualAllowance) {
        this.annualAllowance = annualAllowance;
    }

    public int annualAllowance() {
        return annualAllowance;
    }
}

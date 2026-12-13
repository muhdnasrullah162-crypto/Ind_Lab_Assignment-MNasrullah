package com.example.voltsense;

/**
 * BillRecord - one saved electricity bill (one row in the "bills" table).
 */
public class BillRecord {

    private final long id;          // unique database ID
    private final String month;     // e.g. "March"
    private final int units;        // kWh used
    private final int rebate;       // rebate percentage 0 - 5
    private final double total;     // total charges (RM, 2 decimals)
    private final double finalCost; // final cost after rebate (RM, 2 decimals)

    public BillRecord(long id, String month, int units, int rebate,
                      double total, double finalCost) {
        this.id = id;
        this.month = month;
        this.units = units;
        this.rebate = rebate;
        this.total = total;
        this.finalCost = finalCost;
    }

    public long getId() {
        return id;
    }

    public String getMonth() {
        return month;
    }

    public int getUnits() {
        return units;
    }

    public int getRebate() {
        return rebate;
    }

    public double getTotal() {
        return total;
    }

    public double getFinalCost() {
        return finalCost;
    }

    /** Rebate savings = total - final cost (both already rounded). */
    public double getRebateAmount() {
        return total - finalCost;
    }
}
package com.example.voltsense;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * BillCalculator - all electricity bill maths for VoltSense in ONE place.
 *
 * It is used by MainActivity (calculate + save) and DetailActivity (edit),
 * so every page calculates bills in exactly the same way.
 *
 * BigDecimal is used instead of double because double cannot store values
 * like 0.218 exactly, which can cause small rounding mistakes with money.
 */
public final class BillCalculator {

    // ----- Input limits (from the assignment brief) -----
    public static final int MIN_UNITS = 1;
    public static final int MAX_UNITS = 1000;
    public static final int MIN_REBATE = 0;
    public static final int MAX_REBATE = 5;

    // ----- Progressive tariff blocks -----
    // Block sizes in kWh: first 200, next 100, next 300, next 400 (601 to 1000)
    private static final int BLOCK_1_LIMIT = 200;   // 1 - 200 kWh
    private static final int BLOCK_2_LIMIT = 300;   // 201 - 300 kWh
    private static final int BLOCK_3_LIMIT = 600;   // 301 - 600 kWh

    // Rates in RM per kWh (21.8 sen, 33.4 sen, 51.6 sen, 54.6 sen)
    private static final BigDecimal RATE_1 = new BigDecimal("0.218");
    private static final BigDecimal RATE_2 = new BigDecimal("0.334");
    private static final BigDecimal RATE_3 = new BigDecimal("0.516");
    private static final BigDecimal RATE_4 = new BigDecimal("0.546");

    // ----- Results of checking the kWh text typed by the user -----
    public static final int UNITS_OK = 0;
    public static final int UNITS_EMPTY = 1;      // nothing typed
    public static final int UNITS_INVALID = 2;    // letters, decimals, minus sign...
    public static final int UNITS_OUT_OF_RANGE = 3; // 0, or more than 1000

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    // Private constructor: this class only has static helper methods.
    private BillCalculator() {
    }

    /**
     * Checks the kWh text from an EditText.
     * Returns one of UNITS_OK, UNITS_EMPTY, UNITS_INVALID or UNITS_OUT_OF_RANGE.
     */
    public static int checkUnitsInput(String text) {
        if (text == null || text.trim().isEmpty()) {
            return UNITS_EMPTY;
        }
        String value = text.trim();

        // Only the digits 0-9 are allowed (rejects "-5", "12.5", "abc", "1e3")
        if (!value.matches("\\d+")) {
            return UNITS_INVALID;
        }
        // More than 4 digits is always above 1000 (also avoids number overflow)
        if (value.length() > 4) {
            return UNITS_OUT_OF_RANGE;
        }
        int units = Integer.parseInt(value);
        if (units < MIN_UNITS || units > MAX_UNITS) {
            return UNITS_OUT_OF_RANGE;
        }
        return UNITS_OK;
    }

    /** True if the rebate is a whole number from 0 to 5. */
    public static boolean isValidRebate(int rebatePercent) {
        return rebatePercent >= MIN_REBATE && rebatePercent <= MAX_REBATE;
    }

    /**
     * Calculates the EXACT total charges (not rounded) using the progressive blocks.
     * Each block is charged separately at its own rate.
     */
    public static BigDecimal calculateTotalCharges(int units) {
        if (units < MIN_UNITS || units > MAX_UNITS) {
            throw new IllegalArgumentException("Units must be between 1 and 1000");
        }

        // How many kWh fall into each block
        int block1 = Math.min(units, BLOCK_1_LIMIT);
        int block2 = Math.max(0, Math.min(units, BLOCK_2_LIMIT) - BLOCK_1_LIMIT);
        int block3 = Math.max(0, Math.min(units, BLOCK_3_LIMIT) - BLOCK_2_LIMIT);
        int block4 = Math.max(0, units - BLOCK_3_LIMIT);

        // kWh x rate for each block, then add them together
        return RATE_1.multiply(BigDecimal.valueOf(block1))
                .add(RATE_2.multiply(BigDecimal.valueOf(block2)))
                .add(RATE_3.multiply(BigDecimal.valueOf(block3)))
                .add(RATE_4.multiply(BigDecimal.valueOf(block4)));
    }

    /**
     * Full calculation: total charges, rebate savings and final cost.
     * All three values are rounded to 2 decimal places (HALF_UP) for display and saving.
     */
    public static Result calculate(int units, int rebatePercent) {
        if (!isValidRebate(rebatePercent)) {
            throw new IllegalArgumentException("Rebate must be between 0 and 5");
        }

        BigDecimal exactTotal = calculateTotalCharges(units);

        // Rebate = total x rebate% / 100
        BigDecimal exactRebate = exactTotal
                .multiply(BigDecimal.valueOf(rebatePercent))
                .divide(ONE_HUNDRED);

        // Final cost = total - rebate (rounded only at the end)
        BigDecimal exactFinal = exactTotal.subtract(exactRebate);

        return new Result(
                units,
                rebatePercent,
                round(exactTotal),
                round(exactRebate),
                round(exactFinal));
    }

    /** Rounds money to 2 decimal places, 0.005 and above rounds up. */
    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** Formats money as text with 2 decimals, e.g. 231.8 becomes "231.80". */
    public static String formatMoney(BigDecimal value) {
        return round(value).toPlainString();
    }

    /** Formats a money value saved in the database (stored as a double). */
    public static String formatMoney(double value) {
        return formatMoney(BigDecimal.valueOf(value));
    }

    /**
     * Holds the result of one calculation.
     * "final" fields cannot be changed after the result is created.
     */
    public static final class Result {
        public final int units;
        public final int rebatePercent;
        public final BigDecimal totalCharges;
        public final BigDecimal rebateAmount;
        public final BigDecimal finalCost;

        Result(int units, int rebatePercent, BigDecimal totalCharges,
               BigDecimal rebateAmount, BigDecimal finalCost) {
            this.units = units;
            this.rebatePercent = rebatePercent;
            this.totalCharges = totalCharges;
            this.rebateAmount = rebateAmount;
            this.finalCost = finalCost;
        }
    }
}
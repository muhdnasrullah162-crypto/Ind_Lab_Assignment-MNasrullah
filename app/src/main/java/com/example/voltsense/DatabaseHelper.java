package com.example.voltsense;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * DatabaseHelper - creates and manages the local SQLite database for VoltSense.
 * Every page uses this ONE class, so all database code is in one place.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";

    // ----- Database and table names -----
    private static final String DATABASE_NAME = "electricity_bills.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_BILLS = "bills";
    public static final String COL_ID = "id";
    public static final String COL_MONTH = "month";
    public static final String COL_UNITS = "units";
    public static final String COL_REBATE = "rebate";
    public static final String COL_TOTAL = "total";
    public static final String COL_FINAL_COST = "final_cost";

    // SQL that creates the table (runs only once, the first time the app uses the database)
    private static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + TABLE_BILLS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_MONTH + " TEXT NOT NULL UNIQUE, "
                    + COL_UNITS + " INTEGER NOT NULL, "
                    + COL_REBATE + " INTEGER NOT NULL, "
                    + COL_TOTAL + " REAL NOT NULL, "
                    + COL_FINAL_COST + " REAL NOT NULL)";

    // Only ONE DatabaseHelper is shared by the whole app (the "singleton" pattern)
    private static DatabaseHelper instance;

    // ORDER BY rule that sorts months January -> December (not A -> Z)
    private final String monthOrderClause;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            // Application context avoids keeping an old Activity in memory
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        String[] months = context.getResources().getStringArray(R.array.months);
        monthOrderClause = buildMonthOrderClause(months);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Simple upgrade strategy for this assignment: recreate the table
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILLS);
        onCreate(db);
    }

    // =====================================================================
    // CREATE: insert a new bill. Returns the new ID, or -1 if it failed.
    // =====================================================================
    public long insertBill(String month, BillCalculator.Result result) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            return db.insertOrThrow(TABLE_BILLS, null, toContentValues(month, result));
        } catch (SQLException e) {
            Log.e(TAG, "insertBill failed", e);
            return -1;
        }
    }

    // =====================================================================
    // READ: all bills, sorted January -> December
    // =====================================================================
    public List<BillRecord> getAllBills() {
        List<BillRecord> bills = new ArrayList<>();
        try {
            SQLiteDatabase db = getReadableDatabase();
            // try-with-resources closes the Cursor automatically
            try (Cursor cursor = db.query(TABLE_BILLS, null, null, null,
                    null, null, monthOrderClause)) {
                while (cursor.moveToNext()) {
                    bills.add(fromCursor(cursor));
                }
            }
        } catch (SQLException e) {
            Log.e(TAG, "getAllBills failed", e);
        }
        return bills;
    }

    // READ: one bill by its ID (returns null if not found)
    public BillRecord getBillById(long id) {
        return querySingle(COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    // READ: one bill by month name (returns null if not found)
    public BillRecord getBillByMonth(String month) {
        return querySingle(COL_MONTH + " = ?", new String[]{month});
    }

    // Does this month already have a saved record?
    public boolean monthExists(String month) {
        return getBillByMonth(month) != null;
    }

    // Is this month used by a DIFFERENT record? (used when editing)
    public boolean monthUsedByOtherBill(String month, long excludeId) {
        BillRecord other = getBillByMonth(month);
        return other != null && other.getId() != excludeId;
    }

    // COUNT: number of saved bills
    public int countBills() {
        try {
            return (int) DatabaseUtils.queryNumEntries(getReadableDatabase(), TABLE_BILLS);
        } catch (SQLException e) {
            Log.e(TAG, "countBills failed", e);
            return 0;
        }
    }

    // =====================================================================
    // UPDATE: change an existing bill. Returns true if one row was updated.
    // =====================================================================
    public boolean updateBill(long id, String month, BillCalculator.Result result) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            int rows = db.update(TABLE_BILLS, toContentValues(month, result),
                    COL_ID + " = ?", new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (SQLException e) {
            Log.e(TAG, "updateBill failed", e);
            return false;
        }
    }

    // =====================================================================
    // DELETE: remove a bill. Returns true if one row was deleted.
    // =====================================================================
    public boolean deleteBill(long id) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            int rows = db.delete(TABLE_BILLS, COL_ID + " = ?",
                    new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (SQLException e) {
            Log.e(TAG, "deleteBill failed", e);
            return false;
        }
    }

    // ----- Helper methods -----

    private BillRecord querySingle(String where, String[] args) {
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.query(TABLE_BILLS, null, where, args,
                    null, null, null)) {
                if (cursor.moveToFirst()) {
                    return fromCursor(cursor);
                }
            }
        } catch (SQLException e) {
            Log.e(TAG, "querySingle failed", e);
        }
        return null;
    }

    private ContentValues toContentValues(String month, BillCalculator.Result result) {
        ContentValues values = new ContentValues();
        values.put(COL_MONTH, month);
        values.put(COL_UNITS, result.units);
        values.put(COL_REBATE, result.rebatePercent);
        values.put(COL_TOTAL, result.totalCharges.doubleValue());
        values.put(COL_FINAL_COST, result.finalCost.doubleValue());
        return values;
    }

    private BillRecord fromCursor(Cursor cursor) {
        return new BillRecord(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_MONTH)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_UNITS)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_REBATE)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_TOTAL)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_FINAL_COST)));
    }

    /** Builds: CASE month WHEN 'January' THEN 1 WHEN 'February' THEN 2 ... END */
    private static String buildMonthOrderClause(String[] months) {
        StringBuilder sb = new StringBuilder("CASE " + COL_MONTH);
        for (int i = 0; i < months.length; i++) {
            sb.append(" WHEN ")
                    .append(DatabaseUtils.sqlEscapeString(months[i]))
                    .append(" THEN ")
                    .append(i + 1);
        }
        sb.append(" ELSE 99 END");
        return sb.toString();
    }
}
package com.example.voltsense;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/**
 * DetailActivity - PAGE 3: Bill Details.
 * Shows every detail of ONE saved bill, and lets the user edit or delete it.
 */
public class DetailActivity extends AppCompatActivity {

    /** Key used to pass the database record ID inside the Intent. */
    public static final String EXTRA_BILL_ID = "extra_bill_id";

    private DatabaseHelper dbHelper;
    private long billId;
    private BillRecord currentBill;

    private TextView tvDetailHeader;
    private TextView tvDetailFinalBig;
    private TextView tvDetailSubtitle;
    private TextView tvDetailMonth;
    private TextView tvDetailUnits;
    private TextView tvDetailTotal;
    private TextView tvDetailRebate;
    private TextView tvDetailRebateAmount;
    private TextView tvDetailFinal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);

        tvDetailHeader = findViewById(R.id.tvDetailHeader);
        tvDetailFinalBig = findViewById(R.id.tvDetailFinalBig);
        tvDetailSubtitle = findViewById(R.id.tvDetailSubtitle);
        tvDetailMonth = findViewById(R.id.tvDetailMonth);
        tvDetailUnits = findViewById(R.id.tvDetailUnits);
        tvDetailTotal = findViewById(R.id.tvDetailTotal);
        tvDetailRebate = findViewById(R.id.tvDetailRebate);
        tvDetailRebateAmount = findViewById(R.id.tvDetailRebateAmount);
        tvDetailFinal = findViewById(R.id.tvDetailFinal);

        Button btnEdit = findViewById(R.id.btnEdit);
        Button btnDelete = findViewById(R.id.btnDelete);
        Button btnBackHistory = findViewById(R.id.btnBackHistory);

        btnEdit.setOnClickListener(v -> showEditDialog());
        btnDelete.setOnClickListener(v -> showDeleteDialog());
        btnBackHistory.setOnClickListener(v -> finish());

        // STEP 45: receive the record ID sent by HistoryActivity (-1 if missing)
        billId = getIntent().getLongExtra(EXTRA_BILL_ID, -1);

        loadBill();
    }

    // STEP 47: read the selected record from SQLite
    private void loadBill() {
        currentBill = dbHelper.getBillById(billId);
        if (currentBill == null) {
            // Wrong ID or the record was deleted: tell the user and go back
            Toast.makeText(this, R.string.msg_record_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        displayBill(currentBill);
    }

    // STEP 48: show all billing information
    private void displayBill(BillRecord bill) {
        String finalText = getString(R.string.money_format,
                BillCalculator.formatMoney(bill.getFinalCost()));

        tvDetailHeader.setText(getString(R.string.detail_header, bill.getMonth()));
        tvDetailFinalBig.setText(finalText);
        tvDetailSubtitle.setText(getString(R.string.detail_subtitle, bill.getRebate()));

        tvDetailMonth.setText(bill.getMonth());
        tvDetailUnits.setText(getString(R.string.units_format, bill.getUnits()));
        tvDetailTotal.setText(getString(R.string.money_format,
                BillCalculator.formatMoney(bill.getTotal())));
        tvDetailRebate.setText(getString(R.string.rebate_value, bill.getRebate()));
        tvDetailRebateAmount.setText(getString(R.string.money_minus_format,
                BillCalculator.formatMoney(bill.getRebateAmount())));
        tvDetailFinal.setText(finalText);
    }

    // =====================================================================
    // STEPS 50 + 51: Edit dialog with validation and duplicate-month check
    // =====================================================================
    private void showEditDialog() {
        if (currentBill == null) {
            return;
        }

        // Build the dialog content from dialog_edit_bill.xml
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_bill, null);
        Spinner spinnerEditMonth = dialogView.findViewById(R.id.spinnerEditMonth);
        EditText etEditUnits = dialogView.findViewById(R.id.etEditUnits);
        SeekBar seekEditRebate = dialogView.findViewById(R.id.seekEditRebate);
        TextView tvEditRebateValue = dialogView.findViewById(R.id.tvEditRebateValue);

        // Pre-fill with the current values
        spinnerEditMonth.setSelection(findMonthPosition(currentBill.getMonth()));
        etEditUnits.setText(String.valueOf(currentBill.getUnits()));
        etEditUnits.setSelection(etEditUnits.getText().length()); // cursor at the end
        seekEditRebate.setProgress(currentBill.getRebate());
        tvEditRebateValue.setText(getString(R.string.rebate_value, currentBill.getRebate()));

        seekEditRebate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvEditRebateValue.setText(getString(R.string.rebate_value, progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_edit_title)
                .setView(dialogView)
                .setPositiveButton(R.string.btn_update, null) // click handled below
                .setNegativeButton(R.string.btn_cancel, null)
                .create();

        // We set the Update click AFTER the dialog is shown, so the dialog
        // stays open when the input is invalid (instead of closing automatically).
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String unitsText = etEditUnits.getText().toString();

                    // STEP 51: same validation as the Calculator page
                    int check = BillCalculator.checkUnitsInput(unitsText);
                    if (check != BillCalculator.UNITS_OK) {
                        etEditUnits.setError(getString(errorMessageFor(check)));
                        etEditUnits.requestFocus();
                        return; // keep the dialog open
                    }

                    String newMonth = spinnerEditMonth.getSelectedItem().toString();

                    // STEP 51: another record already uses this month?
                    if (dbHelper.monthUsedByOtherBill(newMonth, billId)) {
                        Toast.makeText(this, getString(R.string.msg_duplicate_month, newMonth),
                                Toast.LENGTH_LONG).show();
                        return; // keep the dialog open
                    }

                    // Recalculate with the SAME shared calculator
                    int newUnits = Integer.parseInt(unitsText.trim());
                    int newRebate = seekEditRebate.getProgress();
                    BillCalculator.Result result = BillCalculator.calculate(newUnits, newRebate);

                    // UPDATE the existing row (not insert)
                    if (dbHelper.updateBill(billId, newMonth, result)) {
                        Toast.makeText(this, R.string.msg_updated, Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadBill(); // refresh the page with the new values
                    } else {
                        Toast.makeText(this, R.string.msg_save_failed, Toast.LENGTH_SHORT).show();
                    }
                }));

        dialog.show();
    }

    /** Position of a month name in the months array (0 = January). */
    private int findMonthPosition(String month) {
        String[] months = getResources().getStringArray(R.array.months);
        for (int i = 0; i < months.length; i++) {
            if (months[i].equals(month)) {
                return i;
            }
        }
        return 0;
    }

    private int errorMessageFor(int check) {
        if (check == BillCalculator.UNITS_EMPTY) {
            return R.string.error_units_empty;
        } else if (check == BillCalculator.UNITS_INVALID) {
            return R.string.error_units_invalid;
        }
        return R.string.error_units_range;
    }

    // =====================================================================
    // STEP 52: Delete with confirmation
    // =====================================================================
    private void showDeleteDialog() {
        if (currentBill == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, currentBill.getMonth()))
                .setPositiveButton(R.string.btn_delete_confirm, (dialog, which) -> {
                    if (dbHelper.deleteBill(billId)) {
                        Toast.makeText(this, R.string.msg_deleted, Toast.LENGTH_SHORT).show();
                        finish(); // back to History, which refreshes in onResume()
                    } else {
                        Toast.makeText(this, R.string.msg_save_failed, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null) // only deletes on confirm
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
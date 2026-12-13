package com.example.voltsense;

import android.content.Intent;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/**
 * MainActivity - PAGE 1: Electricity Calculator.
 * Reads the month, kWh and rebate, validates them, shows the bill on the same page,
 * and saves it to the SQLite database.
 */
public class MainActivity extends AppCompatActivity {

    // ----- Views from activity_main.xml (IDs must match the XML) -----
    private ScrollView scrollMain;
    private Spinner spinnerMonth;
    private EditText etUnits;
    private SeekBar seekRebate;
    private TextView tvRebateValue;
    private LinearLayout cardResult;
    private TextView tvResultPlaceholder;
    private LinearLayout layoutResultDetails;
    private TextView tvResultTitle;
    private TextView tvTotal;
    private TextView tvRebateLabel;
    private TextView tvRebateAmount;
    private TextView tvFinal;

    // ----- The latest VALID calculation (null = nothing calculated / input changed) -----
    private BillCalculator.Result currentResult = null;
    private String currentMonth = null;

    // NEW (Phase 4): shared database helper
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // NEW (Phase 4)
        dbHelper = DatabaseHelper.getInstance(this);

        // 1. Connect Java variables to the views in the layout
        scrollMain = findViewById(R.id.main);
        spinnerMonth = findViewById(R.id.spinnerMonth);
        etUnits = findViewById(R.id.etUnits);
        seekRebate = findViewById(R.id.seekRebate);
        tvRebateValue = findViewById(R.id.tvRebateValue);
        cardResult = findViewById(R.id.cardResult);
        tvResultPlaceholder = findViewById(R.id.tvResultPlaceholder);
        layoutResultDetails = findViewById(R.id.layoutResultDetails);
        tvResultTitle = findViewById(R.id.tvResultTitle);
        tvTotal = findViewById(R.id.tvTotal);
        tvRebateLabel = findViewById(R.id.tvRebateLabel);
        tvRebateAmount = findViewById(R.id.tvRebateAmount);
        tvFinal = findViewById(R.id.tvFinal);

        Button btnCalculate = findViewById(R.id.btnCalculate);
        Button btnReset = findViewById(R.id.btnReset);
        Button btnSave = findViewById(R.id.btnSave);   // NEW (Phase 4)

        // 2. Show the starting rebate value (0%)
        updateRebateLabel(seekRebate.getProgress());

        // 3. Set up listeners
        setupRebateSeekBar();
        setupChangeWatchers();

        btnCalculate.setOnClickListener(v -> calculateBill());
        btnReset.setOnClickListener(v -> resetForm());
        btnSave.setOnClickListener(v -> saveRecord());  // NEW (Phase 4)
        Button btnHistory = findViewById(R.id.btnHistory);
        btnHistory.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));

        Button btnAbout = findViewById(R.id.btnAbout);
        btnAbout.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));
        // Pressing "Done" on the keyboard also calculates
        etUnits.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                calculateBill();
                return true;
            }
            return false;
        });
    }

    // =====================================================================
    // STEP 23: Rebate SeekBar shows the current percentage
    // =====================================================================
    private void setupRebateSeekBar() {
        seekRebate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateRebateLabel(progress);
                if (fromUser) {
                    clearResult(); // rebate changed -> old result is outdated
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
    }

    private void updateRebateLabel(int percent) {
        tvRebateValue.setText(getString(R.string.rebate_value, percent));
    }

    // =====================================================================
    // Outdated-result protection: any input change hides the old result
    // =====================================================================
    private void setupChangeWatchers() {
        // kWh text changed
        etUnits.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearResult();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Month changed
        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                if (currentMonth != null && !currentMonth.equals(selected)) {
                    clearResult();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    // =====================================================================
    // STEPS 26 + 27: Validate input, calculate, and show results
    // =====================================================================
    private void calculateBill() {
        String unitsText = etUnits.getText().toString();

        // STEP 26: validation (same rules as the Edit dialog, from BillCalculator)
        int check = BillCalculator.checkUnitsInput(unitsText);
        if (check != BillCalculator.UNITS_OK) {
            showUnitsError(check);
            clearResult();
            return; // stop: do NOT calculate invalid input
        }

        int units = Integer.parseInt(unitsText.trim());
        int rebate = seekRebate.getProgress();          // always 0 to 5
        String month = spinnerMonth.getSelectedItem().toString();

        // Calculate using the shared BillCalculator
        currentResult = BillCalculator.calculate(units, rebate);
        currentMonth = month;

        // STEP 27: show the result on the same page
        showResult(currentResult, currentMonth);
        hideKeyboard();
    }

    /** Shows a red error on the kWh box with the right message. */
    private void showUnitsError(int check) {
        int messageId;
        if (check == BillCalculator.UNITS_EMPTY) {
            messageId = R.string.error_units_empty;
        } else if (check == BillCalculator.UNITS_INVALID) {
            messageId = R.string.error_units_invalid;
        } else {
            messageId = R.string.error_units_range;
        }
        etUnits.setError(getString(messageId));
        etUnits.requestFocus();
    }

    private void showResult(BillCalculator.Result result, String month) {
        tvResultTitle.setText(getString(R.string.result_title, month));
        tvTotal.setText(getString(R.string.money_format,
                BillCalculator.formatMoney(result.totalCharges)));
        tvRebateLabel.setText(getString(R.string.label_rebate_savings, result.rebatePercent));
        tvRebateAmount.setText(getString(R.string.money_minus_format,
                BillCalculator.formatMoney(result.rebateAmount)));
        tvFinal.setText(getString(R.string.money_format,
                BillCalculator.formatMoney(result.finalCost)));

        tvResultPlaceholder.setVisibility(View.GONE);
        layoutResultDetails.setVisibility(View.VISIBLE);

        // Scroll down so the user can see the result card
        scrollMain.post(() -> scrollMain.smoothScrollTo(0, cardResult.getTop()));
    }

    /** Hides the result and forgets it, so it cannot be saved. */
    private void clearResult() {
        if (currentResult == null) {
            return; // nothing to clear
        }
        currentResult = null;
        currentMonth = null;
        layoutResultDetails.setVisibility(View.GONE);
        tvResultPlaceholder.setVisibility(View.VISIBLE);
    }

    // =====================================================================
    // NEW (Phase 4) STEPS 33 - 35: Save record, check duplicate month, replace dialog
    // =====================================================================
    private void saveRecord() {
        // Safety check: only a fresh, valid calculation can be saved
        if (currentResult == null || currentMonth == null) {
            Toast.makeText(this, R.string.msg_calculate_first, Toast.LENGTH_SHORT).show();
            return;
        }

        // Keep a copy, so the dialog saves exactly what is on screen now
        final BillCalculator.Result resultToSave = currentResult;
        final String monthToSave = currentMonth;

        // STEP 34: does this month already have a record?
        BillRecord existing = dbHelper.getBillByMonth(monthToSave);

        if (existing == null) {
            // STEP 33: new month -> INSERT
            long newId = dbHelper.insertBill(monthToSave, resultToSave);
            if (newId != -1) {
                Toast.makeText(this, getString(R.string.msg_saved, monthToSave),
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.msg_save_failed, Toast.LENGTH_SHORT).show();
            }
        } else {
            // STEP 35: month exists -> ask before replacing
            showReplaceDialog(existing.getId(), monthToSave, resultToSave);
        }
    }

    private void showReplaceDialog(long existingId, String month, BillCalculator.Result result) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_replace_title)
                .setMessage(getString(R.string.dialog_replace_message, month))
                .setPositiveButton(R.string.btn_replace, (dialog, which) -> {
                    // UPDATE the existing row (no duplicate is created)
                    boolean ok = dbHelper.updateBill(existingId, month, result);
                    int msg = ok ? R.string.msg_replaced : R.string.msg_save_failed;
                    Toast.makeText(this, getString(msg, month), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.btn_cancel, null) // just closes the dialog
                .show();
    }

    // =====================================================================
    // STEP 28: Reset the whole form
    // =====================================================================
    private void resetForm() {
        etUnits.setText("");
        etUnits.setError(null);
        seekRebate.setProgress(0);
        spinnerMonth.setSelection(0);
        clearResult();
        hideKeyboard();
        Toast.makeText(this, R.string.msg_reset, Toast.LENGTH_SHORT).show();
    }

    private void hideKeyboard() {
        View view = getCurrentFocus();
        if (view != null) {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
            view.clearFocus();
        }
    }
}
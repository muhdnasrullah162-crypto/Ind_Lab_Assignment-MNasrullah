package com.example.voltsense;

import android.content.Intent;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * HistoryActivity - PAGE 2: Bill History.
 * Shows every saved bill (month + final cost) in a ListView, sorted January to December.
 */
public class HistoryActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private TextView tvCount;
    private BillAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Show the back arrow in the title bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = DatabaseHelper.getInstance(this);
        tvCount = findViewById(R.id.tvCount);
        ListView listBills = findViewById(R.id.listBills);
        Button btnBackCalculator = findViewById(R.id.btnBackCalculator);

        // STEP 41: connect the ListView to an adapter
        adapter = new BillAdapter(this, new ArrayList<>());
        listBills.setAdapter(adapter);

        // STEP 43: show tvEmpty automatically when the list has no items
        listBills.setEmptyView(findViewById(R.id.tvEmpty));

        // STEP 42: tapping a row opens Bill Details and passes the record ID
        listBills.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_BILL_ID, id);
            startActivity(intent);
        });

        btnBackCalculator.setOnClickListener(v -> finish());
    }

    /** onResume runs every time this page appears, so the list is always fresh. */
    @Override
    protected void onResume() {
        super.onResume();
        loadBills();
    }

    // STEP 40: read records from SQLite and refresh the list + counter
    private void loadBills() {
        List<BillRecord> bills = dbHelper.getAllBills();
        adapter.clear();
        adapter.addAll(bills);
        tvCount.setText(String.valueOf(dbHelper.countBills()));
    }

    /** Title-bar back arrow: close this page and return to the Calculator. */
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // =====================================================================
    // Adapter: turns each BillRecord into one item_bill.xml row
    // =====================================================================
    static class BillAdapter extends ArrayAdapter<BillRecord> {

        BillAdapter(Context context, List<BillRecord> bills) {
            super(context, 0, bills);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            ViewHolder holder;
            if (convertView == null) {
                // Create a new row from item_bill.xml
                convertView = LayoutInflater.from(getContext())
                        .inflate(R.layout.item_bill, parent, false);
                holder = new ViewHolder();
                holder.tvMonth = convertView.findViewById(R.id.tvItemMonth);
                holder.tvFinal = convertView.findViewById(R.id.tvItemFinal);
                convertView.setTag(holder);
            } else {
                // Re-use an old row (faster scrolling)
                holder = (ViewHolder) convertView.getTag();
            }

            BillRecord bill = getItem(position);
            if (bill != null) {
                holder.tvMonth.setText(bill.getMonth());
                holder.tvFinal.setText(getContext().getString(R.string.money_format,
                        BillCalculator.formatMoney(bill.getFinalCost())));
            }
            return convertView;
        }

        /** Return the database ID, so a click can tell which record was chosen. */
        @Override
        public long getItemId(int position) {
            BillRecord bill = getItem(position);
            return bill != null ? bill.getId() : -1;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }

    /** Holds the TextViews of one row, so findViewById is not repeated. */
    static class ViewHolder {
        TextView tvMonth;
        TextView tvFinal;
    }
}
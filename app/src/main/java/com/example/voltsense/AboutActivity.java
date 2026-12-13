package com.example.voltsense;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * AboutActivity - PAGE 4: About VoltSense.
 * Shows app info, developer details, instructions, copyright and the GitHub link.
 */
public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // STEP 58: copyright uses the name from strings.xml (written in only one place)
        TextView tvCopyright = findViewById(R.id.tvCopyright);
        tvCopyright.setText(getString(R.string.copyright_format, getString(R.string.student_name)));

        // STEP 60: both the button and the URL text open GitHub
        Button btnGithub = findViewById(R.id.btnGithub);
        TextView tvGithubUrl = findViewById(R.id.tvGithubUrl);
        btnGithub.setOnClickListener(v -> openGithub());
        tvGithubUrl.setOnClickListener(v -> openGithub());

        Button btnAboutBack = findViewById(R.id.btnAboutBack);
        btnAboutBack.setOnClickListener(v -> finish());
    }

    /** Opens the GitHub repository in the phone's web browser (ACTION_VIEW Intent). */
    private void openGithub() {
        String url = getString(R.string.github_url).trim();

        // Missing or invalid URL: explain instead of crashing
        if (url.isEmpty() || !url.startsWith("http")) {
            Toast.makeText(this, R.string.msg_no_url, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // No browser app installed
            Toast.makeText(this, R.string.msg_no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
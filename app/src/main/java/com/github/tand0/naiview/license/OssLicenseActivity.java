package com.github.tand0.naiview.license;

import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.github.tand0.naiview.R;
import com.github.tand0.naiview.databinding.ActivityOssLicenseBinding;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** open source license activity.
 * Lists this app and the open source libraries it contains. Tapping an entry shows its
 * notice and the full license text (read from assets/licenses).
 * @author T.Ando
 */
public class OssLicenseActivity extends AppCompatActivity {

    /** asset of the Apache License 2.0 text */
    private static final String APACHE = "licenses/apache-2.0.txt";

    /** the notice of the Apache Software Foundation products */
    private static final String ASF_NOTICE = "This product includes software developed at\n"
            + "The Apache Software Foundation (https://www.apache.org/).";

    /**
     * one entry of the license list
     * @param name library name
     * @param license license name
     * @param notice copyright / NOTICE text shown before the license text
     * @param asset asset path of the full license text
     */
    record Entry(String name, String license, String notice, String asset) {
        /**
         * text shown in the list
         * @return name and license
         */
        @NonNull
        @Override
        public String toString() {
            return name + "\n" + license;
        }
    }

    /** entries. Keep this in sync with the dependencies in app/build.gradle. */
    private static final List<Entry> ENTRIES = List.of(
            new Entry("NovelAI Input Support for Android", "Apache License 2.0",
                    "Copyright T.Ando", APACHE),
            new Entry("Apache Commons Imaging", "Apache License 2.0",
                    "Apache Commons Imaging\nCopyright 2007-2025 The Apache Software Foundation\n\n"
                            + ASF_NOTICE, "licenses/commons-imaging.txt"),
            new Entry("Apache Commons IO", "Apache License 2.0",
                    "Apache Commons IO\nCopyright 2002-2025 The Apache Software Foundation\n\n"
                            + ASF_NOTICE, APACHE),
            new Entry("Apache Commons Lang", "Apache License 2.0",
                    "Apache Commons Lang\nCopyright 2001-2024 The Apache Software Foundation\n\n"
                            + ASF_NOTICE, APACHE),
            new Entry("AndroidX libraries", "Apache License 2.0",
                    "Copyright The Android Open Source Project", APACHE),
            new Entry("Material Components for Android", "Apache License 2.0",
                    "Copyright The Android Open Source Project", APACHE),
            new Entry("Kotlin Standard Library", "Apache License 2.0",
                    "Copyright JetBrains s.r.o. and Kotlin Programming Language contributors", APACHE),
            new Entry("kotlinx.coroutines / kotlinx.serialization", "Apache License 2.0",
                    "Copyright JetBrains s.r.o. and respective authors and developers", APACHE),
            new Entry("JetBrains Java Annotations", "Apache License 2.0",
                    "Copyright JetBrains s.r.o.", APACHE),
            new Entry("JSpecify", "Apache License 2.0",
                    "Copyright The JSpecify Authors", APACHE),
            new Entry("Guava ListenableFuture", "Apache License 2.0",
                    "Copyright The Guava Authors", APACHE),
            new Entry("Error Prone Annotations", "Apache License 2.0",
                    "Copyright The Error Prone Authors", APACHE)
    );

    /**
     * on create
     * @param savedInstanceState saved state, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityOssLicenseBinding binding = ActivityOssLicenseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        binding.licenseList.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, ENTRIES));
        binding.licenseList.setOnItemClickListener(
                (parent, view, position, id) -> showLicense(ENTRIES.get(position)));
    }

    /**
     * show the notice and the license text of the entry
     * @param entry entry
     */
    private void showLicense(Entry entry) {
        StringBuilder text = new StringBuilder();
        if (!entry.notice().isEmpty()) {
            text.append(entry.notice()).append("\n\n");
        }
        text.append(readAsset(entry.asset()));

        TextView view = new TextView(this);
        view.setText(text);
        view.setTypeface(Typeface.MONOSPACE);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        view.setTextIsSelectable(true);
        int padding = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16,
                getResources().getDisplayMetrics());
        view.setPadding(padding, padding, padding, padding);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(view);

        new MaterialAlertDialogBuilder(this)
                .setTitle(entry.name())
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /**
     * read a text file of assets
     * @param path asset path
     * @return text, or an error message
     */
    private String readAsset(String path) {
        try (InputStream is = getAssets().open(path)) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return getString(R.string.oss_license_read_error) + "\n" + e.getMessage();
        }
    }

    /**
     * option menu selected (the up button closes this screen)
     * @param item selected menu item
     * @return true if handled
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

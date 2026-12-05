package com.github.tand0.naiview;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.github.tand0.naiview.databinding.ActivityMainBinding;

import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

/** main activity.
 * Shows the log and the menu buttons, and receives images shared from other applications.
 * @author T.Ando
 */
public class MainActivity extends AppCompatActivity {

    /** binding */
    private ActivityMainBinding binding;


    /** log holder (owned by MyApplication) */
    private MainViewModel viewModel;

    /**
     * on create
     * @param savedInstanceState If the activity is being re-initialized after
     *     previously being shut down then this Bundle contains the data it most
     *     recently supplied in {@link #onSaveInstanceState}.  <b><i>Note: Otherwise it is null.</i></b>
     *
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        // The log holder and the tree are owned by MyApplication (created in MyApplication.onCreate),
        // so they survive this activity being recreated and are available from every activity.
        MyApplication a = (MyApplication) this.getApplication();
        viewModel = a.getViewModel();
        viewModel.getLogLiveData().observe(this, newScore -> {
            // データが更新されたら、自動的にここが実行されてUIが更新されます
            MainActivity.this.onMyResume();
        });
        //
        // version information
        try {
            String name = this.getPackageName();
            PackageManager pm = this.getPackageManager();
            PackageInfo info = pm.getPackageInfo(name, PackageManager.GET_META_DATA);
            viewModel.appendLog("Version:" + info.versionName);
            //
            String message = getString(R.string.message);
            viewModel.appendLog(message);
        } catch (PackageManager.NameNotFoundException e) {
            viewModel.appendLog(e.getMessage());
        }

        // Get intent, action and MIME type
        Intent intent = getIntent();
        String action = intent.getAction();
        String type = intent.getType();
        //
        ViewGroup viewGroup = (ViewGroup) ((ViewGroup) this.findViewById(android.R.id.content)).getChildAt(0);
        addButton(viewGroup);
        //
        //
        if ((action != null) && (type != null)
                && type.startsWith("image/") ) {
            if (Intent.ACTION_SEND.equals(action)) {
                handleSendImage(intent);
            }
        }

    }

    /**
     * set {@link #myAction(View)} as the click listener of all buttons under the view
     * @param view root view
     */
    public void addButton(View view) {
        if (view instanceof Button) {
            view.setOnClickListener(this::myAction);
        } else if (view instanceof ViewGroup viewGroup) {
            for (int i = 0 ; i < viewGroup.getChildCount() ; i++) {
                addButton(viewGroup.getChildAt(i));
            }
        }
    }

    /**
     * create the option menu
     * @param menu menu
     * @return always true
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    /**
     * option menu selected. See {@link MyApplication#action(android.content.Context, int)}.
     * @param menuButton selected menu item
     * @return true if handled
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem menuButton){
        int buttonId = menuButton.getItemId();
        MyApplication a = (MyApplication) this.getApplication();
        return a.action(this, buttonId) || super.onOptionsItemSelected(menuButton);
    }

    /**
     * click event for button
     * @param v view
     */
    public void myAction(View v) {
        MyApplication a = (MyApplication) this.getApplication();
        if (a.action(MainActivity.this,v.getId())) {
            if (v instanceof Button) {
                String text = ((Button)v).getText().toString();
                viewModel.appendLog("Action: " + text);
            }
        }
    }

    /**
     * event for other application. Load the shared image (ACTION_SEND).
     * @param intent intent
     */
    private void handleSendImage(Intent intent) {
        Uri imageUri = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
        String mime = intent.getType();
        if (imageUri != null) {
            MyApplication a = (MyApplication) this.getApplication();
            // a shared image is not in the media list, so allow saving it from the image dialog
            a.setDownloadFlag(true);
            a.load(this,imageUri,mime);
        }
    }

    /**
     * on resume
     */
    @Override
    public void onResume() {
        super.onResume();
        this.onMyResume();
    }

    /**
     * repaint data. Show the log and scroll to the bottom.
     */
    public void onMyResume() {
        String test = viewModel.getLogLiveData().getValue();
        //
        // テキストを設定する
        binding.textLog.setText(test);
        //
        // 最下部までスクロールさせる
        binding.scrollView.fullScroll(View.FOCUS_DOWN);
    }
}
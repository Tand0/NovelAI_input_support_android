package com.github.tand0.naiview;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.PreferenceManager;

import com.google.android.material.appbar.MaterialToolbar;


/**
 * Base class of setting activities.
 * Every {@link DoubleSeekBarView}, {@link EditText}, {@link SwitchCompat} and {@link Spinner}
 * in the layout is loaded from the default shared preferences on resume and saved on pause.
 * The preference key is the view's id name (e.g. "setting_exif" for R.id.setting_exif).
 * @author T.Ando
 */
public abstract class SettingAbstractActivity extends AppCompatActivity {
    /**
     * get the layout of this activity
     * @return layout resource id
     */
    public abstract int getLayoutName();

    /**
     * get the toolbar in the layout
     * @return view id of the MaterialToolbar
     */
    public abstract int getMaterialToolbarName();

    /**
     * called at the end of onCreate()
     * @param savedInstanceState saved state, or null
     */
    public abstract void onMyCreate(Bundle savedInstanceState);

    /**
     * called at the end of onResume(), after the values are loaded
     */
    public abstract void onMyResume();

    /**
     * set the layout and the toolbar, then call {@link #onMyCreate(Bundle)}
     * @param savedInstanceState saved state, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //
        EdgeToEdge.enable(this);
        setContentView(getLayoutName());
        MaterialToolbar toolbar = this.findViewById(getMaterialToolbarName());
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            ActionBar actionBar = getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        //
        //
        onMyCreate(savedInstanceState);
    }

    /**
     * option menu selected. The home (back) button closes this activity.
     * @param menuButton selected menu item
     * @return true if handled
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem menuButton){
        int buttonId = menuButton.getItemId();
        if (buttonId == android.R.id.home) {
            finish();
            return true;
        }
        return  super.onOptionsItemSelected(menuButton);
    }

    /**
     * load all setting views from the preferences, then call {@link #onMyResume()}
     */
    @Override
    public void onResume() {
        super.onResume();
        //
        ViewGroup viewGroup = (ViewGroup) ((ViewGroup) this.findViewById(android.R.id.content)).getChildAt(0);
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        MyApplication a =  (MyApplication) this.getApplication();
        load(a, preferences, viewGroup);
        //
        //
        onMyResume();
    }

    /**
     * load the view (and its children) from the preferences.
     * The current value of the view is used as the default.
     * @param a application (for log)
     * @param preferences preferences
     * @param view view
     */
    public void load(MyApplication a, SharedPreferences preferences, View view) {
        if (view instanceof DoubleSeekBarView seekBarView) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            int progress = seekBarView.getValue();
            try {
                progress = preferences.getInt(idString, progress);
                seekBarView.setValue(progress);
                a.appendLog("load:" + idString + ": " + progress + " : " + seekBarView.getDisplayValue());
            } catch(ClassCastException e) {
                a.appendLog( e.getMessage());
            }
        } else if (view instanceof EditText editText) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            String text = editText.getText().toString();
            int inputType = editText.getInputType();
            try {
                text = preferences.getString(idString, text);
                editText.setText(text);
                if ((inputType & InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0) {
                    text = "***";
                }
                a.appendLog("load:" + idString + ": " + text);
            } catch(ClassCastException e) {
                a.appendLog(e.getMessage());
            }
        } else if (view instanceof SwitchCompat sm) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            boolean checked = sm.isChecked();
            try {
                checked = preferences.getBoolean(idString, checked);
                sm.setChecked(checked);
                a.appendLog("load:" + idString + ": " + checked);
            } catch(ClassCastException e) {
                a.appendLog( e.getMessage());
            }
        } else if (view instanceof Spinner sm) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            Object item = sm.getSelectedItem();
            SpinnerAdapter sa = sm.getAdapter();
            if ((item == null) || (sa == null)) {
                return;
            }
            String preferencesText = preferences.getString(idString, item.toString());
            try {
                for (int i = 0 ; i < sa.getCount() ; i++) {
                    Object target = sa.getItem(i);
                    if (preferencesText.equals(target.toString())) {
                        sm.setSelection(i);
                        a.appendLog("load:" + idString + ": " + preferencesText);
                        break;
                    }
                }
            } catch(ClassCastException e) {
                a.appendLog(e.getMessage());
            }
        } else if (view instanceof ViewGroup vg) {
            for (int i = 0 ; i < vg.getChildCount() ; i++) {
                load(a, preferences, vg.getChildAt(i));
            }
        }
    }

    /**
     * save all setting views to the preferences
     */
    @Override
    public void onPause() {
        super.onPause();
        //
        ViewGroup viewGroup = (ViewGroup) ((ViewGroup) this.findViewById(android.R.id.content)).getChildAt(0);
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        final SharedPreferences.Editor editor = preferences.edit();
        MyApplication a =  (MyApplication) this.getApplication();
        save(a, editor, viewGroup);
        editor.apply();
    }

    /**
     * save the view (and its children) to the preferences
     * @param a application (for log)
     * @param editor preferences editor; the caller applies it
     * @param view view
     */
    public void save(MyApplication a,SharedPreferences.Editor editor, View view) {
        if (view instanceof DoubleSeekBarView sb) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            int progress = sb.getValue();
            editor.putInt(idString, progress);
            a.appendLog("save:" + idString + ": " + progress + " : " + sb.getDisplayValue());
        } else if (view instanceof EditText editText) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            int inputType = editText.getInputType();
            String text = editText.getText().toString();
            editor.putString(idString, text);
            if ((inputType & InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0) {
                text = "***";
            }
            a.appendLog("save:" + idString + ": " + text);
        } else if (view instanceof SwitchCompat sm) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            boolean checked = sm.isChecked();
            editor.putBoolean(idString, checked);
            a.appendLog("save:" + idString + ": " + checked);
        } else if (view instanceof Spinner sm) {
            String idString = getIdString(a, view);
            if (idString == null) {
                return;
            }
            Object item = sm.getSelectedItem();
            if (item == null) {
                return;
            }
            editor.putString(idString, item.toString());
            a.appendLog("save:" + idString + ": " + item);
        } else if (view instanceof ViewGroup vg) {
            for (int i = 0 ; i < vg.getChildCount() ; i++) {
                save(a,editor, vg.getChildAt(i));
            }
        }
    }
    /**
     * get the preference key of the view: its id name without the package / type prefix
     * @param a application (for log)
     * @param view view
     * @return key, or null if the view has no id name
     */
    private String getIdString(MyApplication a, View view) {
        String idString = null;
        try {
            idString = view.getResources().getResourceName(view.getId());
            int index = idString.indexOf('/');
            if (0 <= index) {
                idString = idString.substring(index + 1);
            }
        } catch(android.content.res.Resources.NotFoundException e) {
            a.appendLog(e.getMessage());
        }
        return idString;
    }
}
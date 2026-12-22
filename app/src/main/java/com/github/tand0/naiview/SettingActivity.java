package com.github.tand0.naiview;

import android.os.Bundle;

/**
 * Setting activity (image loading options and model name).
 * Values are loaded / saved automatically by {@link SettingAbstractActivity}.
 * @author T.Ando
 */
public class SettingActivity extends SettingAbstractActivity {
    /**
     * {@inheritDoc}
     * @return R.layout.activity_setting
     */
    @Override
    public int getLayoutName() {
        return R.layout.activity_setting;
    }

    /**
     * {@inheritDoc}
     * @return R.id.setting_nai
     */
    @Override
    public int getMaterialToolbarName() {
        return R.id.setting_nai;
    }

    /**
     * set the click listeners of the privacy policy, issues report and open source license buttons.
     * See {@link MyApplication#action(android.content.Context, int)}.
     * @param savedInstanceState saved state, or null
     */
    @Override
    public void onMyCreate(Bundle savedInstanceState) {
        MyApplication a = (MyApplication) this.getApplication();
        for (int id : new int[]{R.id.action_policy, R.id.action_report, R.id.action_oss_licenses}) {
            findViewById(id).setOnClickListener(v -> a.action(this, v.getId()));
        }
    }

    /**
     * nothing to do
     */
    @Override
    public void onMyResume() {
    }
}

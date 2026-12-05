package com.github.tand0.naiview;

import android.os.Bundle;

/**
 * Setting activity (image loading options and model name).
 * Values are loaded / saved automatically by {@link SettingAbstractActivity}.
 * @author T.Ando
 */
public class Setting2Activity extends SettingAbstractActivity {
    /**
     * {@inheritDoc}
     * @return R.layout.activity_setting2
     */
    @Override
    public int getLayoutName() {
        return R.layout.activity_setting2;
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
     * nothing to do
     * @param savedInstanceState saved state, or null
     */
    @Override
    public void onMyCreate(Bundle savedInstanceState) {
    }

    /**
     * nothing to do
     */
    @Override
    public void onMyResume() {
    }
}

package com.github.tand0.naiview.miviewer;

/**
 * Listener called when the setting dialog of the moving image viewer is closed.
 * @author T.Ando
 */
public interface MISettingFinishListener {
    /**
     * dialog result
     * @param id id of the selected button (mode)
     */
    void result(int id);
}

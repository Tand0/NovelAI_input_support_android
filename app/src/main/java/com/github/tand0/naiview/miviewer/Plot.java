package com.github.tand0.naiview.miviewer;

/**
 * One recorded operation of the moving image viewer.
 * Recorded operations are replayed in time order.
 * @author T.Ando
 */
public abstract class Plot {
    /** elapsed time from the start of the recording (milliseconds) */
    public long time = 0;
}

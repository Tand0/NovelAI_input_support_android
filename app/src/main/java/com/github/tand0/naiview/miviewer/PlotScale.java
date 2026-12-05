package com.github.tand0.naiview.miviewer;

/**
 * Recorded scale (pinch) operation.
 * @author T.Ando
 */
public class PlotScale extends Plot {
    /** scale factor of this step */
    public float lastScaleFactor;
    /** focus point x of the pinch (display pixels) */
    public float touchPointX;
    /** focus point y of the pinch (display pixels) */
    public float touchPointY;
}

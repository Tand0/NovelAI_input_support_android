package com.github.tand0.naiview.miviewer;

/**
 * Rectangle area on the bitmap, used by the box mode of the moving image viewer.
 * Coordinates are bitmap coordinates.
 * @author T.Ando
 */
public class Box {
    /** left (bitmap x) */
    public float startX;
    /** top (bitmap y) */
    public float startY;
    /** right (bitmap x) */
    public float endX;
    /** bottom (bitmap y) */
    public float endY;
}

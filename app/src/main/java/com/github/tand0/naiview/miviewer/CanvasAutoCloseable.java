package com.github.tand0.naiview.miviewer;

import android.graphics.Canvas;
import android.view.SurfaceHolder;

import androidx.annotation.NonNull;

/**
 * Locks the canvas of a surface and posts it when closed,
 * so that it can be used with try-with-resources.
 * @author T.Ando
 */
public class CanvasAutoCloseable implements AutoCloseable {
    /** surface holder */
    private final SurfaceHolder holder;
    /** locked canvas, null if the surface is not available */
    private final Canvas canvas;

    /**
     * Lock the canvas.
     * @param holder surface holder
     */
    public CanvasAutoCloseable(@NonNull SurfaceHolder holder) {
        this.holder = holder;
        this.canvas = this.holder.lockCanvas();
    }

    /**
     * getter for the canvas
     * @return locked canvas, or null if the surface is not available
     */
    public Canvas getCanvas() {
        return this.canvas;
    }

    /**
     * Unlock the canvas and post it to the surface.
     * Does nothing if the canvas could not be locked.
     */
    @Override
    public void close() {
        if (this.canvas != null) {
            holder.unlockCanvasAndPost(this.canvas);
        }
    }
}

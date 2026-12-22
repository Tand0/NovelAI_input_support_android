package com.github.tand0.naiview.image;

/**
 * Callback from {@link ImageJumper} to the image view.
 * @author T.Ando
 */
public interface ImageJumperCallBack {
    /**
     * Reload the bitmap from the image buffer of the application and show it.
     */
    void onMyLoadBitmap();

    /**
     * Show the dialog for the current image (save / back / reload).
     */
    void onMyShowDialog();

    /**
     * Called by the downward swipe. Opens the moving image viewer.
     */
    void onMyDownSelect();

    /**
     * Reset the zoom / position of the image.
     * @return true if the image was reset
     */
    boolean onClearImage();
}

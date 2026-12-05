package com.github.tand0.naiview.miviewer;

import android.graphics.Color;

import java.util.LinkedList;

/**
 * Settings and state of the moving image viewer.
 * One instance is held by the application, so the settings are kept while the app is alive.
 * Color settings are indexes of a fixed color table.
 * @author T.Ando
 */
public class MIViewerData {
    /**
     * constructor. Sets the default values.
     */
    public MIViewerData() {
        this.reset();
    }

    /**
     * set all settings to the default values
     */
    public void reset() {
        boxColorProgress = 0;
        meshFlag = false;
        meshMovingFlag = false;
        meshMovingProgress = 50;
        meshMovingFlexibility = 50;
        vibrationType = 1;
        vibrationSpeed = 100;
        vibrationLoop = true;
        colorFilterFlag = false;
        colorFilterProgress = 1;
        colorFilterAlpha = 40;
        //
        concentratedFlag = true;
        concentratedColor = 1;
        concentratedAlpha = 110;
        concentratedCount = 10;
        concentratedRandomAngle = 20;
        concentratedRandomLine = 150;
        concentratedLineLen = 400;
        concentratedWide = 5;
        //
        sparklingFlag = false;
        sparklingColor = 1;
        sparklingAlpha = 50;
        sparklingCount = 5;
        sparklingLen = 2;
        sparklingRandom = 20;
        //
    }

    /** color table used by the color settings */
    private final int[] colorArray = {
            Color.BLACK,
            Color.WHITE,
            Color.RED,
            Color.GREEN,
            Color.YELLOW,
            Color.BLUE,
            Color.CYAN,
            0xFF6B4A2B,
            0xffFFC0CB,
            0x88000000,
    };

    /** color index of the box */
    private int boxColorProgress;

    /**
     * getter for the color index of the box
     * @return color index
     */
    public int getBoxColorProgress() {
        return this.boxColorProgress;
    }

    /**
     * setter for the color index of the box
     * @param x color index
     */
    public void setBoxColorProgress(int x) {
        this.boxColorProgress = x;
    }

    /**
     * get the color of the box
     * @return ARGB color
     */
    public int getBoxColorColor() {
        return colorArray[this.boxColorProgress % colorArray.length];
    }

    /** true: show the mesh */
    private boolean meshFlag;

    /**
     * getter for the mesh display flag
     * @return true: show the mesh
     */
    public boolean getMeshFlag() {
        return this.meshFlag;
    }

    /**
     * setter for the mesh display flag
     * @param x true: show the mesh
     */
    public void setMeshFlag(boolean x) {
        this.meshFlag = x;
    }

    /** true: deform the image with the mesh */
    private boolean meshMovingFlag;

    /**
     * getter for the mesh deformation flag
     * @return true: deform the image with the mesh
     */
    public boolean getMeshMovingFlag() {
        return this.meshMovingFlag;
    }

    /**
     * setter for the mesh deformation flag
     * @param x true: deform the image with the mesh
     */
    public void setMeshMovingFlag(boolean x) {
        this.meshMovingFlag = x;
    }

    /** strength of the mesh deformation against the move speed (percent) */
    private int meshMovingProgress;

    /**
     * getter for the strength of the mesh deformation
     * @return strength
     */
    public int getMeshMovingProgress() {
        return this.meshMovingProgress;
    }

    /**
     * setter for the strength of the mesh deformation
     * @param x strength
     */
    public void setMeshMovingProgress(int x) {
        this.meshMovingProgress = x;
    }

    /** flexibility of the mesh deformation (percent; 0: fades smoothly toward the box edge, 100: the whole box moves together) */
    private int meshMovingFlexibility;

    /**
     * getter for the flexibility of the mesh deformation
     * @return flexibility
     */
    public int getMeshMovingFlexibility() {
        return this.meshMovingFlexibility;
    }

    /**
     * setter for the flexibility of the mesh deformation
     * @param x flexibility
     */
    public void setMeshMovingFlexibility(int x) {
        this.meshMovingFlexibility = x;
    }

    /** vibration type (0: replay the learned moves) */
    private int vibrationType;

    /**
     * getter for the vibration type
     * @return vibration type (0: replay the learned moves)
     */
    public int getVibrationType() {
        return this.vibrationType;
    }

    /**
     * setter for the vibration type
     * @param x vibration type (0: replay the learned moves)
     */
    public void setVibrationType(int x) {
        this.vibrationType = x;
    }

    /** true: repeat the vibration */
    private boolean vibrationLoop;

    /**
     * getter for the vibration loop flag
     * @return true: repeat the vibration
     */
    public boolean getVibrationLoop() {
        return this.vibrationLoop;
    }

    /**
     * setter for the vibration loop flag
     * @param x true: repeat the vibration
     */
    public void setVibrationLoop(boolean x) {
        this.vibrationLoop = x;
    }

    /** time scale of the vibration steps (larger is slower) */
    private int vibrationSpeed;

    /**
     * getter for the time scale of the vibration steps (larger is slower)
     * @return time scale
     */
    public int getVibrationSpeed() {
        return this.vibrationSpeed;
    }

    /**
     * setter for the time scale of the vibration steps (larger is slower)
     * @param x time scale
     */
    public void setVibrationSpeed(int x) {
        this.vibrationSpeed = x;
    }

    /** true: overlay the color filter */
    private boolean colorFilterFlag;

    /**
     * getter for the color filter flag
     * @return true: overlay the color filter
     */
    public boolean getColorFilterFlag() {
        return this.colorFilterFlag;
    }

    /**
     * setter for the color filter flag
     * @param x true: overlay the color filter
     */
    public void setColorFilterFlag(boolean x) {
        this.colorFilterFlag = x;
    }

    /** color index of the color filter */
    private int colorFilterProgress;

    /**
     * getter for the color index of the color filter
     * @return color index
     */
    public int getColorFilterProgress() {
        return this.colorFilterProgress;
    }

    /**
     * setter for the color index of the color filter
     * @param x color index
     */
    public void setColorFilterProgress(int x) {
        this.colorFilterProgress = x;
    }

    /**
     * get the color of the color filter
     * @return ARGB color
     */
    public int getColorFilterColor() {
        return colorArray[this.colorFilterProgress % colorArray.length];
    }

    /** alpha of the color filter (0..255) */
    private int colorFilterAlpha;

    /**
     * setter for the alpha of the color filter
     * @param x alpha (0..255)
     */
    public void setColorFilterAlpha(int x) {
        this.colorFilterAlpha = x;
    }

    /**
     * getter for the alpha of the color filter
     * @return alpha (0..255)
     */
    public int getColorFilterAlpha() {
        return this.colorFilterAlpha;
    }

    /** recorded moves (learning mode) */
    private final PlotIndex plotIndex = new PlotIndex();

    /**
     * get the recorded moves (learning mode)
     * @return recorded moves
     */
    public PlotIndex getPlot() {
        return this.plotIndex;
    }

    /** recorded sparkle positions; each entry is a sequence of {@link PlotBitmap} */
    private final LinkedList<PlotIndex> sparkList = new LinkedList<>();

    /**
     * get the recorded sparkling points
     * @return sparkling points
     */
    public LinkedList<PlotIndex> getSparkList() {
        return this.sparkList;
    }

    /** boxes */
    private final LinkedList<Box> boxList = new LinkedList<>();

    /**
     * get the boxes
     * @return boxes
     */
    public LinkedList<Box> getBoxList() {
        return this.boxList;
    }

    /** image matrix values which fit the image to the screen */
    public final float[] baseFloat = new float[9];

    /** image matrix values at the start of the vibration */
    public final float[] baseMovingFloat = new float[9];

    /** center x of the concentrated lines (bitmap coordinates) */
    private float concentratedX;

    /**
     * getter for the center x of the concentrated lines
     * @return bitmap x
     */
    public float getConcentratedX() {
        return this.concentratedX;
    }

    /**
     * setter for the center x of the concentrated lines
     * @param concentratedX bitmap x
     */
    public void setConcentratedX(float concentratedX) {
        this.concentratedX = concentratedX;
    }

    /** center y of the concentrated lines (bitmap coordinates) */
    private float concentratedY;

    /**
     * getter for the center y of the concentrated lines
     * @return bitmap y
     */
    public float getConcentratedY() {
        return this.concentratedY;
    }

    /**
     * setter for the center y of the concentrated lines
     * @param concentratedY bitmap y
     */
    public void setConcentratedY(float concentratedY) {
        this.concentratedY = concentratedY;
    }

    /** true: draw the concentrated lines */
    private boolean concentratedFlag;

    /**
     * getter for the concentrated lines flag
     * @return true: draw the concentrated lines
     */
    public boolean getConcentratedFlag() {
        return this.concentratedFlag;
    }

    /**
     * setter for the concentrated lines flag
     * @param concentratedFlag true: draw the concentrated lines
     */
    public void setConcentratedFlag(boolean concentratedFlag) {
        this.concentratedFlag = concentratedFlag;
    }

    /** random range of the line angle (degrees, 1..20) */
    private int concentratedRandomAngle; // 1..20

    /**
     * getter for the random range of the line angle
     * @return degrees (1..20)
     */
    public int getConcentratedRandomAngle() {
        return this.concentratedRandomAngle;
    }

    /**
     * setter for the random range of the line angle
     * @param concentratedRandomAngle degrees (1..20)
     */
    public void setConcentratedRandomAngle(int concentratedRandomAngle) {
        this.concentratedRandomAngle = concentratedRandomAngle;
    }

    /** random range of the line start distance (0..200) */
    private int concentratedRandomLine; // 0..200

    /**
     * getter for the random range of the line start distance
     * @return distance (0..200)
     */
    public int getConcentratedRandomLine() {
        return this.concentratedRandomLine;
    }

    /**
     * setter for the random range of the line start distance
     * @param concentratedRandomLine distance (0..200)
     */
    public void setConcentratedRandomLine(int concentratedRandomLine) {
        this.concentratedRandomLine = concentratedRandomLine;
    }

    /** number of the lines (5..20) */
    private int concentratedCount; // 5..20

    /**
     * getter for the number of the lines
     * @return number (5..20)
     */
    public int getConcentratedCount() {
        return this.concentratedCount;
    }

    /**
     * setter for the number of the lines
     * @param concentratedCount number (5..20)
     */
    public void setConcentratedCount(int concentratedCount) {
        this.concentratedCount = concentratedCount;
    }

    /** distance from the center to the start of the lines (10..800) */
    private float concentratedLineLen; // 10..800

    /**
     * getter for the distance from the center to the start of the lines
     * @return distance (10..800)
     */
    public float getConcentratedLineLen() {
        return this.concentratedLineLen;
    }

    /**
     * setter for the distance from the center to the start of the lines
     * @param concentratedLineLen distance (10..800)
     */
    public void setConcentratedLineLen(float concentratedLineLen) {
        this.concentratedLineLen = concentratedLineLen;
    }

    /** width of a line (degrees, 1..40) */
    private int concentratedWide;  // 1to40

    /**
     * getter for the width of a line
     * @return degrees (1..40)
     */
    public int getConcentratedWide() {
        return this.concentratedWide;
    }

    /**
     * setter for the width of a line
     * @param concentratedWide degrees (1..40)
     */
    public void setConcentratedWide(int concentratedWide) {
        this.concentratedWide = concentratedWide;
    }

    /** color index of the lines */
    private int concentratedColor;

    /**
     * getter for the color index of the lines
     * @return color index
     */
    public int getConcentratedColor() {
        return this.concentratedColor;
    }

    /**
     * setter for the color index of the lines
     * @param concentratedColor color index
     */
    public void setConcentratedColor(int concentratedColor) {
        this.concentratedColor = concentratedColor;
    }

    /**
     * get the color of the lines
     * @return ARGB color
     */
    public int getConcentratedColorColor() {
        return colorArray[this.concentratedColor % colorArray.length];
    }

    /** alpha of the lines (0..255) */
    private int concentratedAlpha;

    /**
     * getter for the alpha of the lines
     * @return alpha (0..255)
     */
    public int getConcentratedAlpha() {
        return this.concentratedAlpha;
    }

    /**
     * setter for the alpha of the lines
     * @param concentratedAlpha alpha (0..255)
     */
    public void setConcentratedAlpha(int concentratedAlpha) {
        this.concentratedAlpha = concentratedAlpha;
    }

    /** true: draw the sparkling */
    boolean sparklingFlag;

    /**
     * getter for the sparkling flag
     * @return true: draw the sparkling
     */
    public boolean getSparklingFlag() {
        return this.sparklingFlag;
    }

    /**
     * setter for the sparkling flag
     * @param sparklingFlag true: draw the sparkling
     */
    public void setSparklingFlag(boolean sparklingFlag) {
        this.sparklingFlag = sparklingFlag;
    }

    /** color index of the sparkling */
    private int sparklingColor;

    /**
     * getter for the color index of the sparkling
     * @return color index
     */
    public int getSparklingColor() {
        return this.sparklingColor;
    }

    /**
     * setter for the color index of the sparkling
     * @param sparklingColor color index
     */
    public void setSparklingColor(int sparklingColor) {
        this.sparklingColor = sparklingColor;
    }

    /**
     * get the color of the sparkling
     * @return ARGB color
     */
    public int getSparklingColorColor() {
        return colorArray[this.sparklingColor % colorArray.length];
    }

    /** alpha of the sparkling (0..255) */
    private int sparklingAlpha;

    /**
     * getter for the alpha of the sparkling
     * @return alpha (0..255)
     */
    public int getSparklingAlpha() {
        return this.sparklingAlpha;
    }

    /**
     * setter for the alpha of the sparkling
     * @param sparklingAlpha alpha (0..255)
     */
    public void setSparklingAlpha(int sparklingAlpha) {
        this.sparklingAlpha = sparklingAlpha;
    }

    /** number of the sparkles (per position) */
    private int sparklingCount;

    /**
     * getter for the number of the sparkles
     * @return number
     */
    public int getSparklingCount() {
        return this.sparklingCount;
    }

    /**
     * setter for the number of the sparkles
     * @param sparklingCount number
     */
    public void setSparklingCount(int sparklingCount) {
        this.sparklingCount = sparklingCount;
    }

    /** radius of a sparkle (display pixels) */
    private int sparklingLen;

    /**
     * getter for the radius of a sparkle
     * @return radius (display pixels)
     */
    public int getSparklingLen() {
        return this.sparklingLen;
    }

    /**
     * setter for the radius of a sparkle
     * @param sparklingLen radius (display pixels)
     */
    public void setSparklingLen(int sparklingLen) {
        this.sparklingLen = sparklingLen;
    }

    /** random scatter of the sparkle positions around the recorded position (bitmap pixels) */
    private int sparklingRandom;

    /**
     * getter for the random scatter of the sparkle positions
     * @return scatter (bitmap pixels)
     */
    public int getSparklingRandom() {
        return this.sparklingRandom;
    }

    /**
     * setter for the random scatter of the sparkle positions
     * @param sparklingRandom scatter (bitmap pixels)
     */
    public void setSparklingRandom(int sparklingRandom) {
        this.sparklingRandom = sparklingRandom;
    }
}

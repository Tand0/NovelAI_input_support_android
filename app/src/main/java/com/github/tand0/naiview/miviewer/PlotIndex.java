package com.github.tand0.naiview.miviewer;

import java.util.LinkedList;

/**
 * Recorded operations and the replay position of the moving image viewer.
 * @author T.Ando
 */
public class PlotIndex {
    /** index of the next operation to replay (negative: not started) */
    private int index = 0;

    /**
     * getter for the replay index
     * @return index of the next operation to replay
     */
    public int getIndex() {
        return this.index;
    }

    /**
     * setter for the replay index
     * @param index index of the next operation to replay
     */
    public void setIndex(int index) {
        this.index = index;
    }

    /** base time of the recording / replay (System.currentTimeMillis()), 0 if not started */
    private long timeMoveBase = 0;

    /**
     * getter for the base time
     * @return base time (milliseconds), 0 if not started
     */
    public long getTimeMoveBase() {
        return this.timeMoveBase;
    }

    /**
     * setter for the base time
     * @param timeMoveBase base time (milliseconds), 0 to reset
     */
    public void setTimeMoveBase(long timeMoveBase) {
        this.timeMoveBase = timeMoveBase;
    }

    /** recorded operations in time order */
    private final LinkedList<Plot> plotList = new LinkedList<>();

    /**
     * getter for the recorded operations
     * @return recorded operations in time order
     */
    public LinkedList<Plot> getPlotList() {
        return this.plotList;
    }
}

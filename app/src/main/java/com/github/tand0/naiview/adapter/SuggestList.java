package com.github.tand0.naiview.adapter;

import java.util.Locale;

/**
 * suggest list. One suggested tag.
 *
 * @author T.Ando
 * @param tag tag
 * @param count number of uses of the tag
 * @param confidence confidence of the suggestion
 * @param jpTag Japanese tag, or null
 * @param power weight used when jpTag is set
 */
public record SuggestList(String tag, int count, double confidence, String jpTag, int power) {
    /**
     * get the text shown in the list (count and confidence, or power and Japanese tag)
     * @return text
     */
    public String toTextString() {
        String format;
        if (jpTag == null) {
            format = String.format(Locale.getDefault(), "%05d ", this.count);
            format += String.format(Locale.getDefault(), " %1$.4f  ", this.confidence);
        } else {
            format = String.format(Locale.getDefault(), "%05d  %s  ", this.power, this.jpTag);
        }
        return format;
    }
}

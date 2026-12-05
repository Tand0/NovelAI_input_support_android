package com.github.tand0.naiview.adapter;

import android.net.Uri;

/**
 * URI etc. One image in the media store.
 * Two instances are equal when their URIs are equal.
 * @author T.Ando
 */
public class UriEtc {
    /**
     * constructor
     * @param uri content uri of the image
     * @param mime mime type
     */
    public UriEtc(Uri uri, String mime) {
        this.uri = uri;
        this.mime = mime;
    }

    /** content uri of the image */
    public Uri uri;

    /** mime type */
    public String mime;

    /**
     * compare by uri
     * @param o other object
     * @return true if o is a UriEtc with the same uri
     */
    @Override
    public boolean equals(Object o) {
        if (o instanceof UriEtc) {
            return java.util.Objects.equals(this.uri, ((UriEtc) o).uri);
        }
        return false;
    }

    /**
     * hash code of the uri
     * @return hash code
     */
    @Override
    public int hashCode() {
        return java.util.Objects.hashCode(this.uri);
    }
}

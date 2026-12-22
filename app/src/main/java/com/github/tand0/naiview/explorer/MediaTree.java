package com.github.tand0.naiview.explorer;

import android.net.Uri;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.TreeMap;

/**
 * Folder tree of the images and the music of the media store.
 * The folders come from the relative path of each file; one root folder per storage volume.
 * Does not depend on the Android UI, so it can be unit tested.
 */
public class MediaTree {

    /** name of the primary storage volume ({@code MediaStore.VOLUME_EXTERNAL_PRIMARY}) */
    public static final String VOLUME_PRIMARY = "external_primary";

    /** kind of a file */
    public enum Kind {
        /** image */
        IMAGE,
        /** music */
        MUSIC
    }

    /** an image or a music file */
    public static final class Item {
        /** content uri */
        public final Uri uri;
        /** file name */
        public final String name;
        /** mime type, may be null */
        public final String mime;
        /** kind */
        public final Kind kind;
        /** play time in milliseconds (music only, 0 if unknown) */
        public final long durationMs;

        /**
         * constructor
         * @param uri content uri
         * @param name file name
         * @param mime mime type, may be null
         * @param kind kind
         * @param durationMs play time in milliseconds (0 if unknown)
         */
        public Item(Uri uri, String name, String mime, Kind kind, long durationMs) {
            this.uri = uri;
            this.name = (name == null) ? "" : name;
            this.mime = mime;
            this.kind = kind;
            this.durationMs = durationMs;
        }
    }

    /** a folder */
    public static final class Folder {
        /** unique key: volume, ":" and the relative path (for example "external_primary:Music/Rock/") */
        public final String key;
        /** name shown in the tree */
        public final String name;
        /** depth in the tree (0 for the volume) */
        public final int depth;
        /** parent folder (null for the volume) */
        public final Folder parent;
        /** sub folders, sorted by name (case is ignored, as in the shared storage) */
        private final TreeMap<String, Folder> children = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        /** images directly in this folder */
        private final List<Item> images = new ArrayList<>();
        /** music directly in this folder */
        private final List<Item> music = new ArrayList<>();
        /** number of images in this folder and its sub folders */
        private int imageCount = 0;
        /** number of music files in this folder and its sub folders */
        private int musicCount = 0;

        /**
         * constructor
         * @param key unique key
         * @param name name shown in the tree
         * @param depth depth in the tree
         * @param parent parent folder, null for the volume
         */
        Folder(String key, String name, int depth, Folder parent) {
            this.key = key;
            this.name = name;
            this.depth = depth;
            this.parent = parent;
        }

        /**
         * get or create a sub folder
         * @param childName folder name
         * @return sub folder
         */
        Folder child(String childName) {
            return children.computeIfAbsent(childName,
                    n -> new Folder(key + n + "/", n, depth + 1, this));
        }

        /** @return sub folders, sorted by name */
        public List<Folder> getChildren() {
            return new ArrayList<>(children.values());
        }

        /** @return images directly in this folder, sorted by name */
        public List<Item> getImages() {
            return Collections.unmodifiableList(images);
        }

        /** @return music directly in this folder, sorted by name */
        public List<Item> getMusic() {
            return Collections.unmodifiableList(music);
        }

        /** @return number of images in this folder and its sub folders */
        public int getImageCount() {
            return imageCount;
        }

        /** @return number of music files in this folder and its sub folders */
        public int getMusicCount() {
            return musicCount;
        }
    }

    /** one row of the tree list: a folder, or a file in a folder */
    public static final class Row {
        /** the folder of the row, or the folder that contains the file */
        public final Folder folder;
        /** the file, null for a folder row */
        public final Item item;
        /** depth for the indentation */
        public final int depth;

        /**
         * constructor
         * @param folder folder
         * @param item file, null for a folder row
         * @param depth depth for the indentation
         */
        Row(Folder folder, Item item, int depth) {
            this.folder = folder;
            this.item = item;
            this.depth = depth;
        }
    }

    /** volumes (root folders), by volume name */
    private final TreeMap<String, Folder> roots = new TreeMap<>();

    /**
     * add a file
     * @param volume volume name (for example "external_primary")
     * @param volumeLabel name shown for the volume
     * @param relativePath relative path of the folder (for example "Music/Rock/"), may be null
     * @param item file
     */
    public void add(String volume, String volumeLabel, String relativePath, Item item) {
        Folder folder = roots.computeIfAbsent(volume,
                v -> new Folder(v + ":", volumeLabel, 0, null));
        if (relativePath != null) {
            for (String part : relativePath.split("/")) {
                if (!part.isEmpty()) {
                    folder = folder.child(part);
                }
            }
        }
        if (item.kind == Kind.IMAGE) {
            folder.images.add(item);
        } else {
            folder.music.add(item);
        }
        for (Folder f = folder; f != null; f = f.parent) {
            if (item.kind == Kind.IMAGE) {
                f.imageCount++;
            } else {
                f.musicCount++;
            }
        }
    }

    /** sort the files of every folder by name. Call after adding all files. */
    public void sort() {
        Comparator<Item> byName = (a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.name, b.name);
        for (Folder root : roots.values()) {
            sort(root, byName);
        }
    }

    /**
     * sort the files of a folder and its sub folders
     * @param folder folder
     * @param byName comparator
     */
    private void sort(Folder folder, Comparator<Item> byName) {
        folder.images.sort(byName);
        folder.music.sort(byName);
        for (Folder child : folder.children.values()) {
            sort(child, byName);
        }
    }

    /** @return volumes; the primary volume first, then by name */
    public List<Folder> getRoots() {
        List<Folder> list = new ArrayList<>();
        Folder primary = roots.get(VOLUME_PRIMARY);
        if (primary != null) {
            list.add(primary);
        }
        for (Folder folder : roots.values()) {
            if (folder != primary) {
                list.add(folder);
            }
        }
        return list;
    }

    /**
     * find the folder that contains a music file
     * @param match condition of the music file
     * @return folder, or null if not found
     */
    public Folder findMusicFolder(Predicate<Item> match) {
        for (Folder root : getRoots()) {
            Folder found = findMusicFolder(root, match);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * find the folder that contains a music file, in a folder and its sub folders
     * @param folder folder
     * @param match condition of the music file
     * @return folder, or null if not found
     */
    private Folder findMusicFolder(Folder folder, Predicate<Item> match) {
        for (Item item : folder.music) {
            if (match.test(item)) {
                return folder;
            }
        }
        for (Folder child : folder.children.values()) {
            Folder found = findMusicFolder(child, match);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * keys of a folder and all its parents, to expand the tree down to the folder
     * @param folder folder
     * @return keys from the volume to the folder
     */
    public static List<String> getPathKeys(Folder folder) {
        List<String> keys = new ArrayList<>();
        for (Folder f = folder; f != null; f = f.parent) {
            keys.add(0, f.key);
        }
        return keys;
    }

    /** @return true if no file was added */
    public boolean isEmpty() {
        return roots.isEmpty();
    }

    /**
     * the rows shown in the list. In an expanded folder, the sub folders come first,
     * then the images, then the music.
     * @param expanded keys of the expanded folders
     * @return rows
     */
    public List<Row> getRows(Set<String> expanded) {
        List<Row> rows = new ArrayList<>();
        for (Folder root : getRoots()) {
            addRows(rows, root, expanded);
        }
        return rows;
    }

    /**
     * add the rows of a folder
     * @param rows rows
     * @param folder folder
     * @param expanded keys of the expanded folders
     */
    private void addRows(List<Row> rows, Folder folder, Set<String> expanded) {
        rows.add(new Row(folder, null, folder.depth));
        if (!expanded.contains(folder.key)) {
            return;
        }
        for (Folder child : folder.children.values()) {
            addRows(rows, child, expanded);
        }
        for (Item item : folder.images) {
            rows.add(new Row(folder, item, folder.depth + 1));
        }
        for (Item item : folder.music) {
            rows.add(new Row(folder, item, folder.depth + 1));
        }
    }
}

package com.github.tand0.naiview.explorer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** tests of {@link MediaTree} and the play order of {@link MusicPlayer} */
public class MediaTreeTest {

    private static MediaTree.Item image(String name) {
        return new MediaTree.Item(null, name, "image/png", MediaTree.Kind.IMAGE, 0);
    }

    private static MediaTree.Item music(String name) {
        return new MediaTree.Item(null, name, "audio/mpeg", MediaTree.Kind.MUSIC, 1000);
    }

    private static MediaTree sample() {
        MediaTree tree = new MediaTree();
        tree.add("1234-5678", "SD", "Music/", music("sd.mp3"));
        tree.add(MediaTree.VOLUME_PRIMARY, "Internal", "Pictures/b.png/", image("ignored-folder-name.png"));
        tree.add(MediaTree.VOLUME_PRIMARY, "Internal", "Music/Rock/", music("b.mp3"));
        tree.add(MediaTree.VOLUME_PRIMARY, "Internal", "Music/Rock/", music("A.mp3"));
        tree.add(MediaTree.VOLUME_PRIMARY, "Internal", "Music/", image("cover.jpg"));
        tree.add(MediaTree.VOLUME_PRIMARY, "Internal", "music/Jazz/", music("j.mp3"));
        tree.add(MediaTree.VOLUME_PRIMARY, "Internal", null, image("root.png"));
        tree.sort();
        return tree;
    }

    @Test
    public void rootsPrimaryFirst() {
        List<MediaTree.Folder> roots = sample().getRoots();
        assertEquals(2, roots.size());
        assertEquals("Internal", roots.get(0).name);
        assertEquals("SD", roots.get(1).name);
    }

    @Test
    public void countsIncludeSubFolders() {
        MediaTree.Folder internal = sample().getRoots().get(0);
        assertEquals(3, internal.getImageCount());
        assertEquals(3, internal.getMusicCount());
        // "Music" and "music" are the same folder (the shared storage ignores case)
        MediaTree.Folder musicFolder = internal.getChildren().get(0);
        assertEquals("Music", musicFolder.name);
        assertEquals(1, musicFolder.getImageCount());
        assertEquals(3, musicFolder.getMusicCount());
        assertEquals(2, musicFolder.getChildren().size());
    }

    @Test
    public void collapsedShowsOnlyRoots() {
        List<MediaTree.Row> rows = sample().getRows(new HashSet<>());
        assertEquals(2, rows.size());
        assertNull(rows.get(0).item);
    }

    @Test
    public void expandedRowsOrder() {
        MediaTree tree = sample();
        Set<String> expanded = new HashSet<>();
        expanded.add("external_primary:");
        expanded.add("external_primary:Music/");
        expanded.add("external_primary:Music/Rock/");
        List<MediaTree.Row> rows = tree.getRows(expanded);
        StringBuilder text = new StringBuilder();
        for (MediaTree.Row row : rows) {
            text.append(row.depth).append(row.item == null ? row.folder.name + "/" : row.item.name).append(' ');
        }
        // sub folders first, then images, then music; files sorted by name ignoring case
        assertEquals("0Internal/ 1Music/ 2Jazz/ 2Rock/ 3A.mp3 3b.mp3 2cover.jpg 1Pictures/ 1root.png 0SD/ ",
                text.toString());
        // a file row knows its folder
        assertEquals("Rock", rows.get(4).folder.name);
    }

    @Test
    public void findMusicFolderAndPath() {
        MediaTree tree = sample();
        MediaTree.Folder folder = tree.findMusicFolder(item -> item.name.equals("b.mp3"));
        assertEquals("Rock", folder.name);
        assertEquals(java.util.Arrays.asList("external_primary:", "external_primary:Music/",
                "external_primary:Music/Rock/"), MediaTree.getPathKeys(folder));
        // the rows of the expanded path show the music
        List<MediaTree.Row> rows = tree.getRows(new HashSet<>(MediaTree.getPathKeys(folder)));
        boolean shown = false;
        for (MediaTree.Row row : rows) {
            shown |= (row.item != null) && row.item.name.equals("b.mp3");
        }
        assertTrue(shown);
        // images are not music
        assertNull(tree.findMusicFolder(item -> item.name.equals("cover.jpg")));
        assertNull(tree.findMusicFolder(item -> false));
    }

    @Test
    public void nextIndexInOrder() {
        Random random = new Random(1);
        assertEquals(1, MusicPlayer.getNextIndex(0, 3, true, false, random));
        assertEquals(2, MusicPlayer.getNextIndex(1, 3, true, false, random));
        // the last song of the folder: back to the first song
        assertEquals(0, MusicPlayer.getNextIndex(2, 3, true, false, random));
        // not continuous: stop
        assertEquals(-1, MusicPlayer.getNextIndex(0, 3, false, false, random));
        assertEquals(-1, MusicPlayer.getNextIndex(0, 3, false, true, random));
        // one song: play it again (in order and random)
        assertEquals(0, MusicPlayer.getNextIndex(0, 1, true, false, random));
        assertEquals(0, MusicPlayer.getNextIndex(0, 1, true, true, random));
        // one song, not continuous: stop
        assertEquals(-1, MusicPlayer.getNextIndex(0, 1, false, false, random));
    }

    @Test
    public void nextIndexRandomIsAnotherSong() {
        Random random = new Random(1);
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            int next = MusicPlayer.getNextIndex(2, 5, true, true, random);
            assertTrue(next >= 0 && next < 5 && next != 2);
            seen.add(next);
        }
        assertEquals(4, seen.size());
    }

    @Test
    public void formatTime() {
        assertEquals("0:00", MusicPlayer.formatTime(0));
        assertEquals("0:00", MusicPlayer.formatTime(-5));
        assertEquals("3:05", MusicPlayer.formatTime(185_999));
        assertEquals("1:02:03", MusicPlayer.formatTime(3_723_000));
    }
}

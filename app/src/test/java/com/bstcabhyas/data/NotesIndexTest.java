package com.bstcabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class NotesIndexTest {
    static final String TSV = "raj\traj/01\t1\tशुरुआत\tnotes\t\tपाठ्यक्रम\n"
            + "raj\traj/02\t2\tसंविधान निर्माण\tnotes\tसंविधान निर्माण एवं प्रस्तावना\tसभा, स्रोत\n"
            + "raj\traj/quick\t0\tत्वरित पुनरावृत्ति\tquick\t\tतथ्य\n"
            + "teach\tteach/04\t4\tभौतिक\tnotes\tभौतिक विज्ञान;रसायन विज्ञान\t\n"
            + "bad line\n";

    static NotesIndex index() throws Exception {
        return NotesIndex.parse(new StringReader(TSV));
    }

    @Test
    public void parsesAndGroups() throws Exception {
        NotesIndex n = index();
        assertEquals(Arrays.asList("raj", "teach"), n.subjects());
        List<NotesIndex.Chapter> pol = n.chapters("raj");
        assertEquals(3, pol.size());
        NotesIndex.Chapter c = pol.get(1);
        assertEquals("raj/02", c.key);
        assertEquals(2, c.no);
        assertEquals("संविधान निर्माण", c.title);
        assertEquals("सभा, स्रोत", c.description);
        assertEquals(Arrays.asList("संविधान निर्माण एवं प्रस्तावना"), c.topics);
        assertTrue(pol.get(2).isQuick());
        assertEquals("notes/raj/02.html", c.asset());
        assertEquals("notes/raj/quick.html", pol.get(2).asset());
        assertEquals("raj/quick", n.next(c).key);
        assertNull(n.next(pol.get(2)));
        assertEquals(Arrays.asList("भौतिक विज्ञान", "रसायन विज्ञान"), n.chapters("teach").get(0).topics);
        assertTrue(n.chapters("hindi").isEmpty());
        assertEquals("raj/02", n.byKey("raj/02").key);
        assertNull(n.byKey("nope/01"));
    }

    @Test
    public void chapterForTopicMatchesEitherNormalForm() throws Exception {
        NotesIndex n = index();
        assertEquals("teach/04", n.chapterFor("teach", "रसायन विज्ञान").key);
        String nfd = java.text.Normalizer.normalize("संविधान निर्माण एवं प्रस्तावना", java.text.Normalizer.Form.NFD);
        assertEquals("raj/02", n.chapterFor("raj", nfd).key);
        assertNull(n.chapterFor("raj", "संसद"));
    }

    @Test
    public void readingStateFromPercentRead() {
        assertEquals(NotesIndex.TODO, NotesIndex.state(null));
        assertEquals(NotesIndex.TODO, NotesIndex.state(0));
        assertEquals(NotesIndex.MID, NotesIndex.state(1));
        assertEquals(NotesIndex.MID, NotesIndex.state(89));
        assertEquals(NotesIndex.DONE, NotesIndex.state(90));
    }
}

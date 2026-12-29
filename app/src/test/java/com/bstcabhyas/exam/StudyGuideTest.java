package com.bstcabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.NotesIndex;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.store.Progress;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class StudyGuideTest {
    private static final long NOW = 1_765_000_000_000L;

    static Question q(String id, String code, String topic) {
        return new Question.Builder(id, "practice", code, topic).options(Arrays.asList("A", "B", "C", "D"), Collections.<String>emptyList(), 0).build();
    }

    static Bank bank() {
        List<Question> qs = new ArrayList<>();
        for (int i = 0; i < 4; i++) qs.add(q("rh-a" + i, "raj", "दुर्ग"));
        for (int i = 0; i < 4; i++) qs.add(q("rh-b" + i, "raj", "मेले"));
        for (int i = 0; i < 4; i++) qs.add(q("ip-" + i, "eng", "संसद"));
        for (int i = 0; i < 4; i++) qs.add(q("ip-f" + i, "eng", "अधिकार"));
        for (int i = 0; i < 4; i++) qs.add(q("m-" + i, "hindi", "प्रतिशत"));
        return new Bank(qs);
    }

    static NotesIndex notes() throws Exception {
        return NotesIndex.parse(new StringReader(
                "eng\teng/01\t1\tशुरुआत\tnotes\tसंसद\t\n"
                        + "eng\teng/02\t2\tअधिकार\tnotes\tअधिकार\t\n"
                        + "eng\teng/quick\t0\tत्वरित पुनरावृत्ति\tquick\t\t\n"));
    }

    static void answer(Progress p, Bank b, String id, boolean right) {
        for (Question q : b.all()) if (q.id.equals(id)) p.record(q, right ? 0 : 1, NOW, 30_000);
    }

    @Test
    public void subjectStateCountsQuestionsAndChaptersRead() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        answer(p, b, "ip-0", true);
        answer(p, b, "ip-1", false);
        p.noteRead.put("eng/01", 95);
        p.noteRead.put("eng/02", 40);
        StudyGuide.SubjectState s = StudyGuide.state(b, p, notes(), "eng");
        assertEquals(8, s.mcqs);
        assertEquals(2, s.seen);
        assertEquals(1, s.right);
        assertEquals(2, s.tries);
        assertEquals(2, s.chapters);
        assertEquals(1, s.chaptersRead);
        assertEquals(25, s.seenPercent());
        assertEquals(20, s.share);
    }

    @Test
    public void subjectsAreListedByExamShare() throws Exception {
        List<StudyGuide.SubjectState> all = StudyGuide.subjects(bank(), new Progress(), notes());
        assertEquals("raj", all.get(0).code);
        assertEquals("hindi", all.get(1).code);
        assertEquals("eng", all.get(2).code);
        assertEquals(3, all.size());
    }

    @Test
    public void firstStepIsTheBiggestExamShareWithTheLeastDone() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        StudyGuide.Step s = StudyGuide.next(b, p, notes(), 3).get(0);
        assertEquals("raj", s.subject);
        assertNull(s.chapter);
        assertEquals("दुर्ग", s.topic);
        assertEquals(4, s.questions);
        for (Question q : b.bySubject("raj")) answer(p, b, q.id, true);
        assertEquals("hindi", StudyGuide.next(b, p, notes(), 3).get(0).subject);
    }

    @Test
    public void unreadChapterComesBeforePractice() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        p.noteRead.put("eng/01", 100);
        StudyGuide.Step s = step(StudyGuide.next(b, p, notes(), 3), "eng");
        assertEquals("eng/02", s.chapter.key);
        assertEquals(4, s.questions);
        p.noteRead.put("eng/02", 92);
        s = step(StudyGuide.next(b, p, notes(), 3), "eng");
        assertNull(s.chapter);
        assertEquals("संसद", s.topic);
    }

    @Test
    public void startedTopicStaysTheSuggestionUntilItsQuestionsAreDone() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        answer(p, b, "rh-b0", true);
        assertEquals("मेले", StudyGuide.next(b, p, notes(), 1).get(0).topic);
        answer(p, b, "rh-b1", false);
        answer(p, b, "rh-b2", true);
        assertEquals("मेले", StudyGuide.next(b, p, notes(), 1).get(0).topic);
        answer(p, b, "rh-b3", true);
        assertEquals("दुर्ग", step(StudyGuide.next(b, p, notes(), 3), "raj").topic);
    }

    @Test
    public void theTopicBeingPractisedWinsOverOtherStartedTopics() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        answer(p, b, "rh-a0", true);
        answer(p, b, "rh-a1", true);
        answer(p, b, "rh-b0", true);
        assertEquals("दुर्ग", StudyGuide.next(b, p, notes(), 1).get(0).topic);
        p.lastSubject = "raj";
        p.lastTopic = "मेले";
        assertEquals("मेले", StudyGuide.next(b, p, notes(), 1).get(0).topic);
    }

    @Test
    public void resumeOffersTheLastThingOpened() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        assertNull(StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList()));
        p.lastSubject = "hindi";
        p.lastTopic = "प्रतिशत";
        p.lastNote = "eng/02";
        p.noteRead.put("eng/02", 40);
        StudyGuide.Resume r = StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList());
        assertNull(r.chapter);
        assertEquals("hindi", r.subject);
        assertEquals("प्रतिशत", r.topic);
        assertEquals(4, r.left);
        p.lastWasNote = true;
        r = StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList());
        assertEquals("eng/02", r.chapter.key);
        assertEquals(40, r.left);
    }

    @Test
    public void resumeSkipsWhatIsAlreadySuggestedOrFinished() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        p.lastSubject = "raj";
        p.lastTopic = "दुर्ग";
        answer(p, b, "rh-a0", true);
        List<StudyGuide.Step> shown = StudyGuide.next(b, p, notes(), 3);
        assertEquals("दुर्ग", shown.get(0).topic);
        assertNull(StudyGuide.resume(b, p, notes(), shown));
        p.lastNote = "eng/01";
        p.noteRead.put("eng/01", 95);
        assertNull(StudyGuide.resume(b, p, notes(), shown));
        p.lastSubject = "hindi";
        p.lastTopic = "प्रतिशत";
        for (Question q : b.bySubject("hindi")) answer(p, b, q.id, true);
        assertNull(StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList()));
    }

    @Test
    public void fullyDoneButWeakSubjectStaysOnTheListAndStrongOneLeavesIt() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        for (int k = 0; k < 3; k++) for (Question q : b.bySubject("hindi")) answer(p, b, q.id, false);
        for (Question q : b.bySubject("raj")) if (q.topic.equals("दुर्ग")) answer(p, b, q.id, true);
        // raj 50 × ½ unseen = 25, eng 20 × 1 = 20, hindi: all seen but 0% right, 30 × .6 = 18
        List<StudyGuide.Step> steps = StudyGuide.next(b, p, notes(), 3);
        assertEquals("raj", steps.get(0).subject);
        assertEquals("eng", steps.get(1).subject);
        assertEquals("hindi", steps.get(2).subject);
        for (Question q : b.bySubject("hindi")) for (int k = 0; k < 30; k++) answer(p, b, q.id, true);
        for (StudyGuide.Step s : StudyGuide.next(b, p, notes(), 3)) assertEquals(false, s.subject.equals("hindi"));
    }

    @Test
    public void onlyOneStepPerSubjectAndAtMostN() throws Exception {
        List<StudyGuide.Step> steps = StudyGuide.next(bank(), new Progress(), notes(), 2);
        assertEquals(2, steps.size());
        assertEquals("raj", steps.get(0).subject);
        assertEquals("hindi", steps.get(1).subject);
    }

    @Test
    public void introChapterWithoutQuestionsIsNotSuggested() throws Exception {
        NotesIndex n = NotesIndex.parse(new StringReader(
                "eng\teng/01\t1\tशुरुआत\tnotes\t\t\n"
                        + "eng\teng/02\t2\tअधिकार\tnotes\tअधिकार\t\n"));
        assertEquals("eng/02", step(StudyGuide.next(bank(), new Progress(), n, 3), "eng").chapter.key);
    }

    private static StudyGuide.Step step(List<StudyGuide.Step> steps, String code) {
        for (StudyGuide.Step s : steps) if (s.subject.equals(code)) return s;
        throw new AssertionError("no step for " + code);
    }
}

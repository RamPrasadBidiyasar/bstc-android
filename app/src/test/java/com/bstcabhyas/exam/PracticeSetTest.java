package com.bstcabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.store.Progress;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class PracticeSetTest {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    static final long NOW = LocalDate.of(2026, 12, 15).atTime(10, 0).atZone(IST).toInstant().toEpochMilli();
    static final long DAY = 86_400_000L;

    static Question q(String id, Format f, boolean pyq, String set, int paper) {
        return new Question.Builder(id, set, "teach", "नेतृत्व").paper(paper, 1).format(f)
                .options(Arrays.asList("A", "B", "C", "D"), Collections.<String>emptyList(), 0).pyq(pyq).build();
    }

    static Question q(String id) {
        return q(id, Format.SINGLE, false, "practice", 0);
    }

    static Progress fresh() {
        Progress p = new Progress();
        p.zone = IST;
        return p;
    }

    static List<String> ids(List<Question> qs) {
        List<String> out = new ArrayList<>();
        for (Question x : qs) out.add(x.id);
        return out;
    }

    @Test
    public void newFirst() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 20; i++) pool.add(q("n" + i));
        Progress p = fresh();
        for (int i = 0; i < 10; i++) p.record(pool.get(i), 0, NOW, 1000);
        p.record(pool.get(3), 1, NOW, 1000);
        List<Question> set = PracticeSet.build(pool, p, 15, PracticeSet.Mode.NEW_FIRST, 7, NOW);
        assertEquals(15, set.size());
        Set<String> firstTen = new HashSet<>(ids(set.subList(0, 10)));
        for (int i = 10; i < 20; i++) assertTrue(firstTen.contains("n" + i));
        assertEquals("n3", set.get(10).id);
    }

    @Test
    public void wrongOnly() {
        List<Question> pool = Arrays.asList(q("a"), q("b"), q("c"));
        Progress p = fresh();
        p.record(pool.get(1), 2, NOW, 1000);
        p.record(pool.get(2), 0, NOW, 1000);
        assertTrue(PracticeSet.build(pool, p, 15, PracticeSet.Mode.WRONG_ONLY, 1, NOW).isEmpty());
        assertEquals(Collections.singletonList("b"), ids(PracticeSet.build(pool, p, 15, PracticeSet.Mode.WRONG_ONLY, 1, NOW + DAY)));
    }

    @Test
    public void pyqOnly() {
        List<Question> pool = Arrays.asList(q("a"), q("p", Format.SINGLE, true, "official_2026", 0), q("b"));
        assertEquals(Collections.singletonList("p"), ids(PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.PYQ_ONLY, 1, NOW)));
    }

    @Test
    public void smallPoolReturnsAll() {
        List<Question> pool = Arrays.asList(q("a"), q("b"), q("c"));
        assertEquals(3, PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.NEW_FIRST, 1, NOW).size());
    }

    @Test
    public void hidesMocksNotYetTaken() {
        List<Question> pool = Arrays.asList(q("a"), q("m1", Format.SINGLE, false, "mock_paper", 1), q("m2", Format.SINGLE, false, "mock_paper", 2));
        Progress p = fresh();
        com.bstcabhyas.exam.MockSession s = new com.bstcabhyas.exam.MockSession(2, 200, MockSession.MODE_APP);
        s.submitted = true;
        p.mocks.put(2, s);
        Set<String> got = new HashSet<>(ids(PracticeSet.build(pool, p, 15, PracticeSet.Mode.MIXED, 1, NOW)));
        assertEquals(new HashSet<>(Arrays.asList("a", "m2")), got);
        assertFalse(PracticeSet.available(pool, p).contains(pool.get(1)));
    }

    @Test
    public void sameSeedSameOrder() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 30; i++) pool.add(q("n" + i));
        assertEquals(ids(PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.MIXED, 42, NOW)),
                ids(PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.MIXED, 42, NOW)));
    }

    @Test
    public void masteryIsShareAnsweredRightAtLeastOnce() {
        List<Question> pool = Arrays.asList(q("a"), q("b"), q("c"), q("d"));
        Progress p = fresh();
        p.record(pool.get(0), 0, NOW, 1000);
        p.record(pool.get(1), 1, NOW, 1000);
        assertEquals(.25f, PracticeSet.mastery(pool, p), 1e-6);
        assertEquals(1, PracticeSet.level(.25f));
        assertEquals(1, PracticeSet.level(.2f));
        assertEquals(0, PracticeSet.level(0f));
        assertEquals(4, PracticeSet.level(.99f));
        assertEquals(5, PracticeSet.level(1f));
    }

    @Test
    public void formatsModeLeavesOutDirectQuestions() {
        List<Question> pool = Arrays.asList(q("a"), q("p", Format.PICTURE, false, "x", 0), q("b"),
                q("m", Format.MATCH, false, "x", 0), q("st", Format.SITUATION, false, "x", 0));
        assertEquals(new HashSet<>(Arrays.asList("p", "m", "st")),
                new HashSet<>(ids(PracticeSet.build(pool, fresh(), 10, PracticeSet.Mode.FORMATS, 1, NOW))));
    }

    @Test
    public void quickTakesHalfFromWeakTopics() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 30; i++) pool.add(topicQ("w" + i, "कमज़ोर"));
        for (int i = 0; i < 30; i++) pool.add(topicQ("s" + i, "मज़बूत"));
        Progress p = fresh();
        for (int i = 0; i < 5; i++) p.record(pool.get(i), 3, NOW, 1000);
        for (int i = 30; i < 35; i++) p.record(pool.get(i), 0, NOW, 1000);
        List<Question> set = PracticeSet.build(pool, p, 10, PracticeSet.Mode.QUICK, 3, NOW);
        assertEquals(10, set.size());
        int weak = 0;
        for (Question x : set) if (x.topic.equals("कमज़ोर")) weak++;
        assertTrue(weak >= 5);
    }

    @Test
    public void sizesFollowTheTopicBoard() {
        assertEquals(10, PracticeSet.SIZE);
        assertEquals(20, PracticeSet.TIMED_SIZE);
        assertEquals(54, PracticeSet.TIMED_SECONDS_PER_QUESTION);
    }

    static Question topicQ(String id, String topic) {
        return new Question.Builder(id, "practice", "teach", topic).options(Arrays.asList("A", "B", "C", "D"), Collections.<String>emptyList(), 0).build();
    }
}

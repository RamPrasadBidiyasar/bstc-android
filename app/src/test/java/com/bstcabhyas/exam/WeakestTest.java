package com.bstcabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.store.Progress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class WeakestTest {
    static Question q(String id, String subject, String topic, Format f) {
        return new Question.Builder(id, "practice", subject, topic).format(f)
                .options(Arrays.asList("A", "B", "C", "D"), Collections.<String>emptyList(), 0).build();
    }

    static Question q(String id, String subject, String topic) {
        return q(id, subject, topic, Format.SINGLE);
    }

    @Test
    public void picksLowestAccuracyWithEnoughAttempts() {
        List<Question> all = new ArrayList<>();
        for (int i = 0; i < 10; i++) all.add(q("a" + i, "raj", "नदियाँ"));
        for (int i = 0; i < 10; i++) all.add(q("b" + i, "teach", "भौतिकी"));
        for (int i = 0; i < 10; i++) all.add(q("c" + i, "mental", "प्रतिशत"));
        Bank bank = new Bank(all);
        Progress p = new Progress();
        for (int i = 0; i < 6; i++) p.record(all.get(i), i < 2 ? 0 : 1, 0, 0);
        for (int i = 10; i < 16; i++) p.record(all.get(i), i < 15 ? 0 : 1, 0, 0);
        p.record(all.get(20), 1, 0, 0);
        assertArrayEquals(new String[]{"raj", "नदियाँ", "33%", "10"}, Weakest.topic(bank, p, 5));
    }

    @Test
    public void nullWhenNoData() {
        Bank bank = new Bank(Arrays.asList(q("a", "teach", "x")));
        assertNull(Weakest.topic(bank, new Progress(), 5));
    }

    @Test
    public void coverageCountsAttemptedMcqs() {
        Bank bank = new Bank(Arrays.asList(q("a", "teach", "x"), q("b", "teach", "x"), q("c", "teach", "x"), q("d", "teach", "x"),
                q("s", "teach", "x", Format.SHORT_ANSWER)));
        Progress p = new Progress();
        assertEquals(0, Weakest.coverage(bank, p));
        p.record(bank.byId("a"), 1, 0, 0);
        assertEquals(25, Weakest.coverage(bank, p));
    }
}

package com.bstcabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MockSessionTest {
    private static final long MIN = 60_000L;

    @Test
    public void encodeDecodeRoundTrip() {
        MockSession s = new MockSession(3, 200, MockSession.MODE_OMR);
        s.resume(1000);
        s.answers[0] = 2;
        s.answers[199] = 3;
        s.marked[5] = true;
        s.secs[0] = 45;
        s.secs[199] = 12;
        s.pause(1000 + 7 * MIN);
        MockSession d = MockSession.decode(s.encode());
        assertEquals(3, d.paper);
        assertEquals(MockSession.MODE_OMR, d.mode);
        assertArrayEquals(s.answers, d.answers);
        assertArrayEquals(s.marked, d.marked);
        assertArrayEquals(s.secs, d.secs);
        assertEquals(7 * MIN, d.elapsed(0));
        assertFalse(d.submitted);
    }

    @Test
    public void brokenTextDecodesToNull() {
        assertNull(MockSession.decode("nonsense"));
        assertNull(MockSession.decode(null));
    }

    @Test
    public void pausedTimeDoesNotCount() {
        MockSession s = new MockSession(1, 200, MockSession.MODE_APP);
        s.resume(0);
        s.pause(10 * MIN);
        s.resume(100 * MIN);
        assertEquals(15 * MIN, s.elapsed(105 * MIN));
        assertEquals(180 * MIN - 15 * MIN, s.remainingMs(105 * MIN));
    }

    @Test
    public void newSessionIsAllBlank() {
        MockSession s = new MockSession(1, 200, MockSession.MODE_APP);
        for (int a : s.answers) assertEquals(Scoring.NONE, a);
        assertEquals(0, s.answeredCount());
    }

    @Test
    public void untouchedUntilAnAnswerOrAMark() {
        MockSession s = new MockSession(1, 5, MockSession.MODE_OMR);
        assertTrue(s.untouched());
        s.answers[2] = 1;
        assertFalse(s.untouched());
        MockSession m = new MockSession(1, 5, MockSession.MODE_APP);
        m.marked[0] = true;
        assertFalse(m.untouched());
    }
}

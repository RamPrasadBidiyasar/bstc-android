package com.bstcabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class MockInsightsTest {
    static final List<Question> PAPER = ScoringTest.paper(200);

    static MockSession session(int[] answers) {
        MockSession s = new MockSession(1, 200, MockSession.MODE_APP);
        System.arraycopy(answers, 0, s.answers, 0, 200);
        return s;
    }

    @Test
    public void quickGuessesAreFastAnswers() {
        MockSession s = session(ScoringTest.fill(PAPER, 100, 40));
        for (int i = 0; i < 200; i++) s.secs[i] = 60;
        for (int i = 95; i < 110; i++) s.secs[i] = 10;
        s.secs[190] = 5;
        assertArrayEquals(new int[]{15, 10}, MockInsights.quickGuesses(PAPER, s, 30));
    }

    @Test
    public void minutesBySubject() {
        MockSession s = session(ScoringTest.fill(PAPER, 200, 0));
        for (int i = 0; i < 200; i++) s.secs[i] = i < 100 ? 60 : 180;
        Map<String, Integer> m = MockInsights.minutesBySubject(PAPER, s);
        assertEquals(Integer.valueOf(100), m.get("mental"));
        assertEquals(Integer.valueOf(300), m.get("raj"));
    }

    @Test
    public void slowestSubjectComparesMinutesPerQuestion() {
        MockSession s = session(ScoringTest.fill(PAPER, 200, 0));
        for (int i = 0; i < 200; i++) s.secs[i] = i < 100 ? 60 : 180;
        assertEquals("raj", MockInsights.slowestSubject(PAPER, s));
    }

    @Test
    public void weakestSubjectsByShareAnsweredRight() {
        Scoring.Result r = Scoring.score(PAPER, ScoringTest.fill(PAPER, 110, 30));
        assertEquals(Arrays.asList("raj", "mental"), MockInsights.weakestSubjects(r, 2));
    }

    @Test
    public void accuracyByFormatLeavesOutBlanks() {
        Map<Format, int[]> f = MockInsights.byFormat(PAPER, ScoringTest.fill(PAPER, 100, 25));
        assertArrayEquals(new int[]{100, 125}, f.get(Format.SINGLE));
    }

    @Test
    public void deltaToPreviousSubmittedMock() {
        assertEquals("▲ 15", MockInsights.delta(186, 171));
        assertEquals("▼ 6", MockInsights.delta(165, 171));
        assertEquals(null, MockInsights.delta(165, null));
    }
}

package com.bstcabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.store.Progress;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

/**
 * Past papers work like a mock but stay apart from the mocks, their dates, readiness and the practice pools.
 */
public class PastPaperTest {
    private static final int CANCELLED = -1;
    private static final long TOMORROW = PracticeSetTest.NOW + PracticeSetTest.DAY;

    private static Question question(final String id, final String set, final int paper, final int number, final int answerIndex) {
        return new Question.Builder(id, set, "raj", "दुर्ग").paper(paper, number).format(Format.SINGLE)
                .options(Arrays.asList("A", "B", "C", "D"), Collections.<String>emptyList(), answerIndex)
                .pyq(Question.PAST_PAPER_SET.equals(set)).build();
    }

    /**
     * One mock question, one practice question and past paper 201 with four questions, the last one cancelled.
     */
    private static Bank bank() {
        return new Bank(Arrays.asList(question("M1", Question.MOCK_SET, 1, 1, 0), question("N1", "practice", 0, 0, 0),
                question("P2", Question.PAST_PAPER_SET, 201, 2, 1), question("P1", Question.PAST_PAPER_SET, 201, 1, 0),
                question("P3", Question.PAST_PAPER_SET, 201, 3, 2), question("P4", Question.PAST_PAPER_SET, 201, 4, CANCELLED)));
    }

    private static MockSession submitted(final int paper, final long at, final int... answers) {
        MockSession session = new MockSession(paper, answers.length, MockSession.MODE_APP);
        System.arraycopy(answers, 0, session.answers, 0, answers.length);
        session.submitted = true;
        session.submittedAt = at;
        return session;
    }

    @Test
    public void pastQuestionsStayOutOfMocksAndPracticePools() {
        Bank bank = bank();
        assertEquals(Collections.singletonList(1), bank.mockPapers());
        assertEquals(Collections.singletonList(201), bank.pastPapers());
        assertEquals(2, bank.all().size());
        assertEquals(2, bank.bySubject("raj").size());
        assertEquals(2, bank.byTopic("raj", "दुर्ग").size());
        assertEquals(6, bank.withPast().size());
        assertEquals(Arrays.asList("P1", "P2", "P3", "P4"), PracticeSetTest.ids(bank.mock(201)));
        assertEquals(4, bank.pastBySubject("raj", "दुर्ग").size());
        assertTrue(bank.pastBySubject("raj", "झील").isEmpty());
        assertTrue(bank.pastBySubject("eng", null).isEmpty());
    }

    @Test
    public void submittedSessionsAreCountedApartAndInOrderOfTime() {
        Progress progress = PracticeSetTest.fresh();
        progress.mocks.put(1, submitted(1, 30, 0));
        progress.mocks.put(2, submitted(2, 10, 0));
        progress.mocks.put(201, submitted(201, 20, 0));
        progress.mocks.put(202, new MockSession(202, 1, MockSession.MODE_APP));
        List<Integer> mocks = new ArrayList<>();
        for (MockSession session : progress.submitted(false)) {
            mocks.add(session.paper);
        }
        assertEquals(Arrays.asList(2, 1), mocks);
        assertEquals(1, progress.submitted(true).size());
        assertEquals(201, progress.submitted(true).get(0).paper);
        assertEquals(new HashSet<>(Arrays.asList(1, 2)), progress.mockDates().keySet());
    }

    @Test
    public void takingAPastPaperChangesNeitherCoverageNorTheDailyGoal() {
        Bank bank = bank();
        Progress progress = PracticeSetTest.fresh();
        progress.recordMock(bank.mock(201), submitted(201, PracticeSetTest.NOW, 0, 0, 2, 0), PracticeSetTest.NOW);
        assertEquals(3, progress.attempts.size());
        assertEquals(0, Weakest.seen(bank, progress));
        assertEquals(0, Weakest.coverage(bank, progress));
    }

    @Test
    public void submittedPastPaperDoesNotMoveTheMockPlan() {
        LocalDate today = LocalDate.of(2027, 1, 2);
        Progress progress = PracticeSetTest.fresh();
        LocalDate before = progress.plan().nextMock(Arrays.asList(1, 2, 3), progress.mockDates(), today).date;
        progress.mocks.put(201, submitted(201, PracticeSetTest.NOW, 0));
        Plan.MockDay after = progress.plan().nextMock(Arrays.asList(1, 2, 3), progress.mockDates(), today);
        assertEquals(1, after.paper);
        assertEquals(before, after.date);
    }

    @Test
    public void cancelledQuestionsNeverCountForOrAgainst() {
        List<Question> paper = bank().mock(201);
        assertTrue(paper.get(3).isCancelled());
        for (int answer : new int[]{Scoring.NONE, 0, 3}) {
            Scoring.Result result = Scoring.score(paper, new int[]{0, 0, Scoring.NONE, answer});
            assertEquals(1, result.right);
            assertEquals(1, result.wrong);
            assertEquals(1, result.blank);
            assertEquals(1, result.cancelled);
            assertEquals(3, result.questions());
            assertEquals(3, result.marks());
            assertEquals(3, result.perSubject.get("raj").questions());
        }
    }

    @Test
    public void cancelledQuestionsNeverReachPracticeOrRevision() {
        List<Question> paper = bank().mock(201);
        Progress progress = PracticeSetTest.fresh();
        MockSession session = submitted(201, PracticeSetTest.NOW, 0, 0, Scoring.NONE, 1);
        progress.mocks.put(201, session);
        progress.recordMock(paper, session, PracticeSetTest.NOW);
        assertTrue(progress.attempts.containsKey("P1"));
        assertTrue(progress.revision.containsKey("P2"));
        assertFalse(progress.attempts.containsKey("P4"));
        assertEquals(Arrays.asList("P1", "P2", "P3"), PracticeSetTest.ids(PracticeSet.available(paper, progress)));
        assertEquals(2, MockInsights.byFormat(paper, session.answers).get(Format.SINGLE)[1]);
        assertEquals(2, MockInsights.quickGuesses(paper, session, 30)[0]);
    }

    @Test
    public void questionsOpenForPracticeOnlyAfterThePaper() {
        Bank bank = bank();
        Progress progress = PracticeSetTest.fresh();
        List<Question> pool = bank.pastBySubject("raj", null);
        assertTrue(PracticeSet.build(pool, progress, 10, PracticeSet.Mode.PYQ_ONLY, 1, PracticeSetTest.NOW).isEmpty());
        progress.mocks.put(201, submitted(201, PracticeSetTest.NOW, 0, 0, 0, 0));
        assertEquals(3, PracticeSet.build(pool, progress, 10, PracticeSet.Mode.PYQ_ONLY, 1, PracticeSetTest.NOW).size());
    }

    /**
     * The 2026 questions were ordinary practice before they became past papers; mistakes made then must still come back.
     */
    @Test
    public void questionsPractisedBeforeStayOpenAndKeepTheirRevision() {
        Bank bank = bank();
        Progress progress = PracticeSetTest.fresh();
        progress.record(bank.byId("P2"), 3, PracticeSetTest.NOW, 0);
        assertEquals(1, RevisionDeck.wrongMcqsDue(bank, progress, TOMORROW));
        assertEquals(Collections.singletonList("P2"),
                PracticeSetTest.ids(PracticeSet.build(bank.withPast(), progress, 10, PracticeSet.Mode.WRONG_ONLY, 1, TOMORROW)));
        assertEquals(Collections.singletonList("P2"), PracticeSetTest.ids(PracticeSet.available(bank.mock(201), progress)));
    }

    @Test
    public void titlesNameTheYearInsteadOfAMockNumber() {
        assertEquals("मॉक टेस्ट 07", PastPaper.titleOf(7));
        assertEquals("BSTC 2025 · पाली 2", PastPaper.titleOf(204));
        assertEquals("BSTC 2018", PastPaper.titleOf(206));
        assertEquals("BSTC 2021", PastPaper.titleOf(207));
        assertEquals("BSTC 2016", PastPaper.titleOf(211));
        assertNull(PastPaper.of(7));
        Set<Integer> numbers = new HashSet<>();
        for (PastPaper paper : PastPaper.values()) {
            assertTrue(PastPaper.isPast(paper.number));
            assertTrue(paper.name(), numbers.add(paper.number));
        }
    }
}

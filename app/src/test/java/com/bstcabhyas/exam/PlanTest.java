package com.bstcabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.bstcabhyas.store.Progress;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class PlanTest {
    private static final LocalDate EXAM = LocalDate.of(2027, 5, 20);
    private static final List<Integer> PAPERS = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
    private static final Map<Integer, LocalDate> NONE_TAKEN = Collections.emptyMap();
    private final Plan plan = new Plan(EXAM);

    @Test
    public void phasesAreCountedBackFromTheExam() {
        assertEquals(LocalDate.of(2027, 5, 10), plan.phaseStart(3));
        assertEquals(LocalDate.of(2027, 3, 26), plan.phaseStart(2));
        assertEquals(EXAM, plan.phaseStart(4));
        assertEquals(1, plan.phase(LocalDate.of(2026, 1, 1)));
        assertEquals(1, plan.phase(LocalDate.of(2027, 3, 25)));
        assertEquals(2, plan.phase(LocalDate.of(2027, 3, 26)));
        assertEquals(3, plan.phase(LocalDate.of(2027, 5, 10)));
        assertEquals(3, plan.phase(EXAM.plusDays(30)));
        assertEquals("2 · मॉक + कमज़ोर\n26 मार्च – 9 मई", plan.phaseLabel(2));
        assertEquals("1 · विषय-वार अभ्यास\n25 मार्च तक", plan.phaseLabel(1));
    }

    @Test
    public void phaseFractionStaysBetweenZeroAndOne() {
        assertEquals(0f, plan.phaseFraction(EXAM.minusDays(400)), 0f);
        assertEquals(.1f, plan.phaseFraction(LocalDate.of(2027, 5, 10)), 1e-6);
        assertEquals(1f, plan.phaseFraction(EXAM.plusDays(9)), 0f);
    }

    @Test
    public void mocksAreFiveDaysApartAndEndFourDaysBeforeTheExam() {
        List<Plan.MockDay> rows = plan.schedule(PAPERS, NONE_TAKEN, LocalDate.of(2026, 12, 26));
        assertEquals(12, rows.size());
        assertEquals(LocalDate.of(2027, 4, 1), rows.get(0).date);
        assertEquals(LocalDate.of(2027, 4, 6), rows.get(1).date);
        assertEquals(LocalDate.of(2027, 5, 16), rows.get(9).date);
        assertEquals(LocalDate.of(2027, 5, 17), rows.get(10).date);
        assertEquals(EXAM, rows.get(11).date);
        assertEquals("गुरु 20 मई", rows.get(11).dateLabel);
    }

    @Test
    public void lateStartSqueezesTheMocksIntoTheDaysLeft() {
        LocalDate today = LocalDate.of(2027, 5, 7);
        List<Plan.MockDay> rows = plan.schedule(PAPERS, NONE_TAKEN, today);
        assertEquals(today, rows.get(0).date);
        assertEquals(LocalDate.of(2027, 5, 16), rows.get(9).date);
        for (Plan.MockDay row : plan.schedule(PAPERS, NONE_TAKEN, EXAM.minusDays(1)).subList(0, 10)) {
            assertEquals(LocalDate.of(2027, 5, 16), row.date);
        }
    }

    @Test
    public void takenMocksKeepTheirDayAndTheRestAreStillPlanned() {
        LocalDate taken = LocalDate.of(2027, 1, 10);
        Map<Integer, LocalDate> submitted = Collections.singletonMap(1, taken);
        List<Plan.MockDay> rows = plan.schedule(PAPERS, submitted, LocalDate.of(2027, 1, 12));
        assertEquals(taken, rows.get(0).date);
        assertEquals(2, plan.nextMock(PAPERS, submitted, LocalDate.of(2027, 1, 12)).paper);
    }

    @Test
    public void nothingIsNextOnceEveryMockIsTaken() {
        Map<Integer, LocalDate> submitted = new HashMap<>();
        for (int paper : PAPERS) {
            submitted.put(paper, EXAM.minusDays(20));
        }
        assertNull(plan.nextMock(PAPERS, submitted, EXAM.minusDays(10)));
    }

    @Test
    public void movingTheExamMovesThePlan() {
        Plan later = new Plan(LocalDate.of(2027, 6, 6));
        assertEquals(LocalDate.of(2027, 5, 27), later.phaseStart(3));
        assertEquals(17, later.daysLeft(EXAM));
        assertEquals(0, later.daysLeft(LocalDate.of(2027, 7, 1)));
    }

    @Test
    public void autoGoalFinishesTheBankBeforeRevision() {
        LocalDate today = LocalDate.of(2026, 12, 26);
        int goal = plan.autoGoal(6694, today);
        assertEquals(50, goal);
        assertTrue(goal * (plan.daysLeft(today) - 10) >= 6694);
        assertEquals("rounded up, so nothing is left over", 60, plan.autoGoal(6800, today));
        assertEquals(Plan.GOAL_MIN, plan.autoGoal(10, today));
        assertEquals(Plan.GOAL_MAX, plan.autoGoal(6694, EXAM));
    }

    @Test
    public void aChosenGoalIsNotChanged() {
        Progress progress = new Progress();
        assertFalse(progress.goalCustom);
        progress.goalCustom = true;
        progress.goal = 70;
        Plan.syncAutoGoal(progress, RevisionDeckTest.bank());
        assertEquals(70, progress.goal);
    }
}

package com.bstcabhyas.exam;

import com.bstcabhyas.data.Bank;
import com.bstcabhyas.store.Progress;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The preparation plan, counted back from the exam date: three phases, dated mocks and the automatic daily goal.
 *
 * <p>The exam date can be changed in Settings, so an instance holds one date and is cheap to make again.
 */
public final class Plan {
    /** The 2026 exam was on 20 May; until the 2027 notice comes, the same day is assumed. */
    public static final LocalDate EXPECTED_EXAM = LocalDate.of(2027, 5, 20);
    public static final int GOAL_MIN = 20, GOAL_MAX = 300, GOAL_DEFAULT = 50;

    /** Lengths in days of the phases: subject practice, mocks with weak topics, revision. */
    public static final int[] PHASE_DAYS = {96, 45, 10};
    private static final String[] PHASE_NAMES = {"1 · विषय-वार अभ्यास", "2 · मॉक + कमज़ोर", "3 · रिवीजन"};
    /** The last days before the exam are for revision only. */
    private static final int REST_DAYS = 3;
    private static final int DAYS_BETWEEN_MOCKS = 5;

    private static final String[] DAYS_SHORT = {"सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि", "रवि"};
    private static final String[] MONTHS_SHORT = {"जन", "फ़र", "मार्च", "अप्रै", "मई", "जून", "जुल", "अग", "सित", "अक्टू", "नव", "दिस"};

    public final LocalDate exam;

    public Plan(final LocalDate exam) {
        this.exam = exam;
    }

    /**
     * One row of the mock plan.
     */
    public static final class MockDay {
        public final LocalDate date;
        public final String dateLabel, label;
        /** Mock paper number, or 0 for the revision days and the exam row. */
        public final int paper;

        MockDay(final LocalDate date, final String dateLabel, final String label, final int paper) {
            this.date = date;
            this.dateLabel = dateLabel;
            this.label = label;
            this.paper = paper;
        }
    }

    /**
     * Returns the days left before the exam.
     *
     * @param today Current date
     * @return Whole days, 0 on the exam day and after it
     */
    public int daysLeft(final LocalDate today) {
        return (int) Math.max(0, ChronoUnit.DAYS.between(today, exam));
    }

    /**
     * Returns the first day of a phase.
     *
     * @param phase Phase 1 to 3, or 4 for the day after the last phase, which is the exam day
     * @return The date
     */
    public LocalDate phaseStart(final int phase) {
        int days = 0;
        for (int index = phase - 1; index < PHASE_DAYS.length; index++) {
            days += PHASE_DAYS[index];
        }
        return exam.minusDays(days);
    }

    /**
     * Returns the phase of a day.
     *
     * @param today Current date
     * @return 1 (also before the plan starts), 2 or 3 (also after the exam)
     */
    public int phase(final LocalDate today) {
        if (today.isBefore(phaseStart(2))) {
            return 1;
        }
        return today.isBefore(phaseStart(3)) ? 2 : 3;
    }

    /**
     * Returns how much of the current phase has passed, counting today as started.
     *
     * @param today Current date
     * @return 0 to 1
     */
    public float phaseFraction(final LocalDate today) {
        int phase = phase(today);
        long passed = ChronoUnit.DAYS.between(phaseStart(phase), today) + 1;
        return Math.max(0f, Math.min(1f, passed / (float) PHASE_DAYS[phase - 1]));
    }

    /**
     * Returns the two-line label of a phase, for example "2 · मॉक + कमज़ोर" over "26 मार्च – 9 मई". The first phase
     * has already begun for the learner, whatever its counted start, so it only shows its last day.
     *
     * @param phase Phase 1 to 3
     * @return Name and dates, separated by a line break
     */
    public String phaseLabel(final int phase) {
        String lastDay = dayAndMonth(phaseStart(phase + 1).minusDays(1));
        String dates = phase == 1 ? lastDay + " तक" : dayAndMonth(phaseStart(phase)) + " – " + lastDay;
        return PHASE_NAMES[phase - 1] + "\n" + dates;
    }

    /**
     * Dates the mocks. Submitted papers keep the day they were taken. The others are spread evenly over the mock
     * phase, which shrinks to the days that are left when the exam is near.
     *
     * @param papers    Paper numbers in the bank, ascending
     * @param submitted Day on which each submitted paper was taken
     * @param today     Current date
     * @return Submitted papers, then the papers to do, the revision days and the exam
     */
    public List<MockDay> schedule(final List<Integer> papers, final Map<Integer, LocalDate> submitted, final LocalDate today) {
        List<MockDay> rows = new ArrayList<>(papers.size() + 2);
        List<Integer> open = new ArrayList<>();
        for (int paper : papers) {
            LocalDate taken = submitted.get(paper);
            if (taken == null) {
                open.add(paper);
            } else {
                rows.add(new MockDay(taken, shortDate(taken), mockName(paper), paper));
            }
        }
        LocalDate last = exam.minusDays(REST_DAYS + 1);
        LocalDate first = last.minusDays(DAYS_BETWEEN_MOCKS * Math.max(0, open.size() - 1));
        if (first.isBefore(today)) {
            first = today.isAfter(last) ? last : today;
        }
        long span = ChronoUnit.DAYS.between(first, last);
        for (int index = 0; index < open.size(); index++) {
            LocalDate date = open.size() == 1 ? last : first.plusDays(Math.round(index * span / (double) (open.size() - 1)));
            String label = mockName(open.get(index)) + (index == open.size() - 1 ? " · अंतिम, OMR पर" : "");
            rows.add(new MockDay(date, shortDate(date), label, open.get(index)));
        }
        LocalDate rest = exam.minusDays(REST_DAYS);
        rows.add(new MockDay(rest, dayAndMonth(rest), "केवल रिवीजन, कोई नया मॉक नहीं", 0));
        rows.add(new MockDay(exam, shortDate(exam), "Pre D.El.Ed. परीक्षा", 0));
        return rows;
    }

    /**
     * Returns the next mock to take.
     *
     * @param papers    Paper numbers in the bank, ascending
     * @param submitted Day on which each submitted paper was taken
     * @param today     Current date
     * @return Its row of the plan, or null when every paper is submitted
     */
    public MockDay nextMock(final List<Integer> papers, final Map<Integer, LocalDate> submitted, final LocalDate today) {
        for (MockDay row : schedule(papers, submitted, today)) {
            if (row.paper > 0 && !submitted.containsKey(row.paper)) {
                return row;
            }
        }
        return null;
    }

    /**
     * Returns the questions a day needed to finish the bank before the revision phase.
     *
     * @param questions Questions in the bank not answered yet
     * @param today     Current date
     * @return Goal rounded up to 10, within {@link #GOAL_MIN} and {@link #GOAL_MAX}
     */
    public int autoGoal(final int questions, final LocalDate today) {
        int activeDays = Math.max(1, daysLeft(today) - PHASE_DAYS[2]);
        return clampGoal((int) Math.ceil(questions / (double) activeDays / 10) * 10);
    }

    /**
     * Sets the learner's daily goal to the automatic one, unless a goal was chosen in Settings.
     *
     * @param progress Learner's progress; its goal is changed
     * @param bank     Question bank; an empty one leaves the goal as it is
     */
    public static void syncAutoGoal(final Progress progress, final Bank bank) {
        if (!progress.goalCustom && !bank.all().isEmpty()) {
            int left = bank.all().size() - Weakest.seen(bank, progress);
            progress.goal = progress.plan().autoGoal(left, LocalDate.now(progress.zone));
        }
    }

    public static int clampGoal(final int goal) {
        return Math.max(GOAL_MIN, Math.min(GOAL_MAX, goal));
    }

    private static String mockName(final int paper) {
        return String.format(Locale.US, "मॉक %02d", paper);
    }

    /** Text such as "गुरु 20 मई". */
    private static String shortDate(final LocalDate date) {
        return DAYS_SHORT[date.getDayOfWeek().getValue() - 1] + " " + dayAndMonth(date);
    }

    private static String dayAndMonth(final LocalDate date) {
        return date.getDayOfMonth() + " " + MONTHS_SHORT[date.getMonthValue() - 1];
    }
}

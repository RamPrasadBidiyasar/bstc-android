package com.bstcabhyas.exam;

import java.util.Arrays;

/**
 * One mock attempt in progress or finished. Time counts only while the screen is open (resume..pause), so an
 * interruption does not eat the paper's 180 minutes.
 */
public final class MockSession {
    public static final String MODE_APP = "app", MODE_OMR = "omr";
    public static final long PAPER_MS = 180 * 60_000L;

    public final int paper;
    public final String mode;
    public final int[] answers;
    public final boolean[] marked;
    /** Seconds the learner spent with each question on screen. */
    public final int[] secs;
    public boolean submitted;
    /** Time already spent in closed stretches. */
    private long elapsedMs;
    /** When the current open stretch began; meaningful only while running. */
    private long resumedAt;
    private boolean running;
    /** Wall-clock time of submission, for history. */
    public long submittedAt;

    public MockSession(int paper, int count, String mode) {
        this.paper = paper;
        this.mode = mode;
        answers = new int[count];
        Arrays.fill(answers, Scoring.NONE);
        marked = new boolean[count];
        secs = new int[count];
    }

    public void resume(long now) {
        if (!running) {
            resumedAt = now;
            running = true;
        }
    }

    public void pause(long now) {
        if (running) {
            elapsedMs += Math.max(0, now - resumedAt);
            running = false;
        }
    }

    public long elapsed(long now) {
        return elapsedMs + (running ? Math.max(0, now - resumedAt) : 0);
    }

    public long remainingMs(long now) {
        return Math.max(0, PAPER_MS - elapsed(now));
    }

    /** Nothing answered and nothing marked: the paper was only opened. */
    public boolean untouched() {
        for (int a : answers) if (a != Scoring.NONE) return false;
        for (boolean m : marked) if (m) return false;
        return true;
    }

    public int answeredCount() {
        int n = 0;
        for (int a : answers) if (a != Scoring.NONE) n++;
        return n;
    }

    public boolean isRunning() {
        return running;
    }

    /** paper|mode|submitted|elapsed|submittedAt|answers(csv)|marked(0/1 string)|secs(csv). Pause before encoding. */
    public String encode() {
        StringBuilder a = new StringBuilder();
        StringBuilder m = new StringBuilder();
        StringBuilder t = new StringBuilder();
        for (int i = 0; i < answers.length; i++) {
            if (i > 0) {
                a.append(',');
                t.append(',');
            }
            a.append(answers[i]);
            m.append(marked[i] ? '1' : '0');
            t.append(secs[i]);
        }
        return paper + "|" + mode + "|" + (submitted ? 1 : 0) + "|" + elapsedMs + "|" + submittedAt + "|" + a + "|" + m + "|" + t;
    }

    /** Returns null for text that is not a valid encoding. The decoded session is paused. */
    public static MockSession decode(String s) {
        if (s == null) return null;
        String[] p = s.split("\\|", -1);
        if (p.length != 8) return null;
        try {
            String[] a = p[5].split(",");
            MockSession m = new MockSession(Integer.parseInt(p[0]), a.length, p[1]);
            m.submitted = "1".equals(p[2]);
            m.elapsedMs = Long.parseLong(p[3]);
            m.submittedAt = Long.parseLong(p[4]);
            for (int i = 0; i < a.length; i++) m.answers[i] = Integer.parseInt(a[i]);
            for (int i = 0; i < a.length && i < p[6].length(); i++) m.marked[i] = p[6].charAt(i) == '1';
            String[] t = p[7].split(",");
            for (int i = 0; i < a.length && i < t.length; i++) m.secs[i] = Integer.parseInt(t[i]);
            return m;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

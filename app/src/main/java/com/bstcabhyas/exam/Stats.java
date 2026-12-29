package com.bstcabhyas.exam;

/** Number formatting shared by the screens. */
public final class Stats {
    private Stats() {}

    /** "78%", or "—" when nothing has been attempted. */
    public static String accuracy(int right, int total) {
        if (total <= 0) return "—";
        return Math.round(right * 100.0 / total) + "%";
    }

    /** Accuracy as 0..1, or -1 when nothing has been attempted. */
    public static float ratio(int right, int total) {
        return total <= 0 ? -1f : right / (float) total;
    }

    /** {right, tries} over all attempts at these questions. */
    public static int[] attempts(java.util.List<com.bstcabhyas.data.Question> qs, com.bstcabhyas.store.Progress p) {
        int right = 0, tries = 0;
        for (com.bstcabhyas.data.Question q : qs) {
            com.bstcabhyas.store.Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            right += a.right;
            tries += a.tries;
        }
        return new int[]{right, tries};
    }

    /** "45%", or "—" when nothing has been attempted yet. */
    public static String percentOrDash(int pct, int attempts) {
        return attempts == 0 ? "—" : pct + "%";
    }
}

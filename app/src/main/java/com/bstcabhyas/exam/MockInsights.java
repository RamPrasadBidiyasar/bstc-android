package com.bstcabhyas.exam;

import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Numbers behind the MockAnalysis board: quick guesses, time per subject, weak spots. */
public final class MockInsights {
    private MockInsights() {}

    /** {answers given in under {@code underSecs}, how many of them were wrong}. */
    public static int[] quickGuesses(List<Question> qs, MockSession s, int underSecs) {
        int n = 0, wrong = 0;
        for (int i = 0; i < qs.size(); i++) {
            int a = s.answers[i];
            if (a == Scoring.NONE || s.secs[i] >= underSecs || qs.get(i).isCancelled()) continue;
            n++;
            if (a != qs.get(i).answerIndex) wrong++;
        }
        return new int[]{n, wrong};
    }

    /** Whole minutes spent per subject, in paper order. */
    public static LinkedHashMap<String, Integer> minutesBySubject(List<Question> qs, MockSession s) {
        LinkedHashMap<String, Integer> secs = new LinkedHashMap<>();
        for (int i = 0; i < qs.size(); i++) {
            String c = qs.get(i).subjectCode;
            Integer v = secs.get(c);
            secs.put(c, (v == null ? 0 : v) + s.secs[i]);
        }
        LinkedHashMap<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : secs.entrySet()) out.put(e.getKey(), Math.round(e.getValue() / 60f));
        return out;
    }

    /** The subject with the most seconds per question, or null when no time was recorded. */
    public static String slowestSubject(List<Question> qs, MockSession s) {
        Map<String, int[]> t = new LinkedHashMap<>();
        for (int i = 0; i < qs.size(); i++) {
            int[] v = t.get(qs.get(i).subjectCode);
            if (v == null) t.put(qs.get(i).subjectCode, v = new int[2]);
            v[0] += s.secs[i];
            v[1]++;
        }
        String best = null;
        double most = 0;
        for (Map.Entry<String, int[]> e : t.entrySet()) {
            double per = e.getValue()[0] / (double) e.getValue()[1];
            if (per > most) {
                most = per;
                best = e.getKey();
            }
        }
        return best;
    }

    /** Subjects ordered by the share of their possible marks earned, weakest first; at most {@code n}. */
    public static List<String> weakestSubjects(final Scoring.Result r, int n) {
        List<String> codes = new ArrayList<>(r.perSubject.keySet());
        Collections.sort(codes, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Double.compare(share(r.perSubject.get(a)), share(r.perSubject.get(b)));
            }
        });
        return codes.subList(0, Math.min(n, codes.size()));
    }

    static double share(final Scoring.Tally tally) {
        return tally.questions() == 0 ? 1 : tally.right / (double) tally.questions();
    }

    /** Per format: {right, answered}. */
    public static LinkedHashMap<Format, int[]> byFormat(List<Question> qs, int[] answers) {
        LinkedHashMap<Format, int[]> out = new LinkedHashMap<>();
        for (int i = 0; i < qs.size(); i++) {
            int a = answers[i];
            if (a == Scoring.NONE || qs.get(i).isCancelled()) continue;
            Question q = qs.get(i);
            int[] v = out.get(q.format);
            if (v == null) out.put(q.format, v = new int[2]);
            if (a == q.answerIndex) v[0]++;
            v[1]++;
        }
        return out;
    }

    /** "▲ 15" / "▼ 6" against the previous paper, or null when there is none. */
    public static String delta(final int now, final Integer before) {
        if (before == null) {
            return null;
        }
        return (now >= before ? "▲ " : "▼ ") + Math.abs(now - before);
    }
}

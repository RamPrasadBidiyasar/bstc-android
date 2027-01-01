package com.bstcabhyas.exam;

import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.data.Subjects;
import com.bstcabhyas.store.Progress;
import java.util.List;

/** Home's "कमज़ोर टॉपिक" and "सिलेबस कवर". */
public final class Weakest {
    private Weakest() {}

    /**
     * The topic with the lowest accuracy among those with at least {@code minAttempts} answers:
     * {subjectCode, topic, accuracy text, practicable question count}, or null when no topic has enough answers.
     */
    public static String[] topic(Bank bank, Progress p, int minAttempts) {
        String[] best = null;
        double bestAcc = 2;
        for (String code : Subjects.ORDER) {
            for (String topic : bank.topics(code)) {
                List<Question> qs = bank.byTopic(code, topic);
                int[] at = Stats.attempts(qs, p);
                if (at[1] < minAttempts) continue;
                double acc = at[0] / (double) at[1];
                if (acc < bestAcc) {
                    bestAcc = acc;
                    best = new String[]{code, topic, Stats.accuracy(at[0], at[1]),
                            String.valueOf(PracticeSet.available(qs, p).size())};
                }
            }
        }
        return best;
    }

    /**
     * Returns how many questions of the bank were answered at least once. Past papers are not part of it.
     *
     * @param bank     Question bank
     * @param progress Learner's progress
     * @return Number of questions, at most the size of {@link Bank#all()}
     */
    public static int seen(final Bank bank, final Progress progress) {
        int seen = 0;
        for (Question question : bank.all()) {
            if (progress.attempts.containsKey(question.id)) {
                seen++;
            }
        }
        return seen;
    }

    /** Percent of all MCQs in the bank answered at least once. */
    public static int coverage(Bank bank, Progress p) {
        int total = bank.all().size();
        return total == 0 ? 0 : (int) Math.floor(seen(bank, p) * 100.0 / total);
    }
}

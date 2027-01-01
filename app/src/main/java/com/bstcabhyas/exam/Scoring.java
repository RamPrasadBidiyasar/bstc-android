package com.bstcabhyas.exam;

import com.bstcabhyas.data.Question;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Pre D.El.Ed. marking: 3 marks for a right answer, nothing taken off for a wrong or blank one.
 */
public final class Scoring {
    private Scoring() {}

    /** Answer value for a question left blank. */
    public static final int NONE = -1;
    public static final int RIGHT_MARKS = 3;

    /**
     * Counts of right, wrong and blank answers, for a paper or for one subject of it.
     */
    public static class Tally {
        public int right, wrong, blank;

        public int marks() {
            return right * RIGHT_MARKS;
        }

        public int questions() {
            return right + wrong + blank;
        }

        void add(final int answer, final int answerIndex) {
            if (answer == NONE) {
                blank++;
            } else if (answer == answerIndex) {
                right++;
            } else {
                wrong++;
            }
        }
    }

    /**
     * The tally of a whole paper, with one tally per subject in paper order.
     */
    public static final class Result extends Tally {
        public final LinkedHashMap<String, Tally> perSubject = new LinkedHashMap<>();
        /** Past-paper questions that do not count; they are in none of the other numbers. */
        public int cancelled;
    }

    /**
     * Marks a paper.
     *
     * @param questions Questions in paper order
     * @param answers   Chosen option per question, {@link #NONE} for blank; missing entries count as blank
     * @return The result
     */
    public static Result score(final List<Question> questions, final int[] answers) {
        Result result = new Result();
        for (int index = 0; index < questions.size(); index++) {
            Question question = questions.get(index);
            if (question.isCancelled()) {
                result.cancelled++;
                continue;
            }
            int answer = index < answers.length ? answers[index] : NONE;
            Tally subject = result.perSubject.get(question.subjectCode);
            if (subject == null) {
                subject = new Tally();
                result.perSubject.put(question.subjectCode, subject);
            }
            subject.add(answer, question.answerIndex);
            result.add(answer, question.answerIndex);
        }
        return result;
    }
}

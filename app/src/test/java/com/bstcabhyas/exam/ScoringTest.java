package com.bstcabhyas.exam;

import static org.junit.Assert.assertEquals;

import com.bstcabhyas.data.Question;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class ScoringTest {
    /** A paper whose first 100 questions are "mental" and the rest "raj"; the right option is always the first. */
    static List<Question> paper(final int size) {
        List<Question> questions = new ArrayList<>();
        for (int index = 0; index < size; index++) {
            questions.add(new Question.Builder("q" + index, Question.MOCK_SET, index < 100 ? "mental" : "raj", "t")
                    .paper(1, index + 1)
                    .options(Arrays.asList("A", "B", "C", "D"), Collections.<String>emptyList(), 0)
                    .build());
        }
        return questions;
    }

    /** Answers with {@code right} right ones first, then {@code wrong} wrong ones, then blanks. */
    static int[] fill(final List<Question> paper, final int right, final int wrong) {
        int[] answers = new int[paper.size()];
        for (int index = 0; index < answers.length; index++) {
            answers[index] = index < right ? 0 : index < right + wrong ? 2 : Scoring.NONE;
        }
        return answers;
    }

    @Test
    public void fullPaperIsSixHundredMarks() {
        List<Question> paper = paper(200);
        assertEquals(600, Scoring.score(paper, fill(paper, 200, 0)).marks());
    }

    @Test
    public void wrongAndBlankAnswersCostNothing() {
        List<Question> paper = paper(200);
        Scoring.Result result = Scoring.score(paper, fill(paper, 120, 50));
        assertEquals(360, result.marks());
        assertEquals(120, result.right);
        assertEquals(50, result.wrong);
        assertEquals(30, result.blank);
        assertEquals(200, result.questions());
    }

    @Test
    public void subjectsAreTalliedInPaperOrder() {
        List<Question> paper = paper(200);
        Scoring.Result result = Scoring.score(paper, fill(paper, 120, 50));
        assertEquals(Arrays.asList("mental", "raj"), new ArrayList<>(result.perSubject.keySet()));
        assertEquals(300, result.perSubject.get("mental").marks());
        assertEquals(20, result.perSubject.get("raj").right);
        assertEquals(30, result.perSubject.get("raj").blank);
    }

    @Test
    public void missingAnswersCountAsBlank() {
        assertEquals(4, Scoring.score(paper(5), new int[]{0}).blank);
    }
}

package com.bstcabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.bstcabhyas.exam.PastPaper;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The parser, and the shipped bank: complete papers, four options each, and every picture present.
 */
public class BankParserTest {
    private static final String US = "\u001f", RS = "\u001e";
    private static Bank shipped;

    @BeforeClass
    public static void loadShippedBank() throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/assets/bank.tsv"), StandardCharsets.UTF_8)) {
            shipped = new Bank(BankParser.parse(reader));
        }
    }

    private static List<Question> parse(final String... fields) throws Exception {
        return BankParser.parse(new StringReader(String.join("\t", fields) + "\n"));
    }

    @Test
    public void readsEveryField() throws Exception {
        Question question = parse("m1", "mock_paper", "3", "12", "mental", "आकृति", "picture", "पहला\\nदूसरा", "tri",
                "I" + US + "II", "क" + US + "ख" + RS + "1" + US + "2", "a" + US + "b", "pa" + US + "pb", "1", "", "व्याख्या", "0").get(0);
        assertEquals("m1", question.id);
        assertTrue(question.isMock());
        assertEquals(3, question.paper);
        assertEquals(12, question.qNo);
        assertEquals("mental", question.subjectCode);
        assertEquals("आकृति", question.topic);
        assertEquals(Format.PICTURE, question.format);
        assertEquals("पहला\nदूसरा", question.question);
        assertEquals("tri", question.picture);
        assertEquals(Arrays.asList("I", "II"), question.statements);
        assertEquals(Arrays.asList("1", "2"), question.table.get(1));
        assertEquals(Arrays.asList("a", "b"), question.options);
        assertEquals(Arrays.asList("pa", "pb"), question.optionPictures);
        assertEquals(1, question.answerIndex);
        assertEquals("व्याख्या", question.explanation);
        assertFalse(question.pyq);
    }

    @Test
    public void flashcardsStayApartFromQuestions() throws Exception {
        List<Question> rows = parse("c1", "cards", "0", "0", "hindi", "संधि", "short_answer", "?", "", "", "", "", "", "-1", "उत्तर", "", "0");
        Bank bank = new Bank(rows);
        assertTrue(bank.all().isEmpty());
        assertTrue(bank.bySubject("hindi").isEmpty());
        assertEquals("उत्तर", bank.cards().get(0).answerText);
        assertFalse(bank.byId("c1").hasOptions());
    }

    @Test
    public void incompleteLinesAreSkipped() throws Exception {
        assertEquals(Collections.<Question>emptyList(), parse("only", "three", "fields"));
    }

    @Test
    public void everyMockHasTheExamsSplit() {
        assertEquals(10, shipped.mockPapers().size());
        for (int paper : shipped.mockPapers()) {
            List<Question> questions = shipped.mock(paper);
            assertEquals(Subjects.EXAM_QUESTIONS, questions.size());
            for (String code : Subjects.ORDER) {
                int count = 0;
                for (Question question : questions) {
                    if (question.subjectCode.equals(code)) {
                        count++;
                    }
                }
                assertEquals("mock " + paper + " " + code, Subjects.examShare(code), count);
            }
            for (int index = 0; index < questions.size(); index++) {
                assertEquals(index + 1, questions.get(index).qNo);
            }
        }
    }

    @Test
    public void everyQuestionCanBeShownAndMarked() {
        Set<String> ids = new HashSet<>();
        for (Question question : shipped.withPast()) {
            assertTrue(question.id, ids.add(question.id));
            assertEquals(question.id, 4, question.options.size());
            assertTrue(question.id, question.isCancelled() || question.answerIndex >= 0 && question.answerIndex < 4);
            assertFalse(question.id, question.explanation.isEmpty());
            assertTrue(question.id, question.optionPictures.isEmpty() || question.optionPictures.size() == 4);
            for (List<String> row : question.table) {
                assertEquals(question.id, 2, row.size());
            }
        }
    }

    @Test
    public void everyPictureIsShipped() {
        int pictures = 0;
        for (Question question : shipped.withPast()) {
            for (String name : question.optionPictures) {
                assertTrue(name, new File("src/main/assets/pics/" + name + ".png").isFile());
            }
            if (!question.picture.isEmpty()) {
                pictures++;
                assertTrue(question.picture, new File("src/main/assets/pics/" + question.picture + ".png").isFile());
            }
        }
        assertTrue(pictures > 100);
    }

    @Test
    public void everyPastPaperIsCompleteAndNamed() {
        int cancelled = 0;
        assertEquals(PastPaper.values().length, shipped.pastPapers().size());
        for (PastPaper paper : PastPaper.values()) {
            List<Question> questions = shipped.mock(paper.number);
            assertEquals(paper.name(), paper == PastPaper.P2021 ? 198 : paper == PastPaper.P2016 ? 199 : Subjects.EXAM_QUESTIONS, questions.size());
            for (int index = 0; index < questions.size(); index++) {
                Question question = questions.get(index);
                assertEquals(index + 1, question.qNo);
                assertTrue(question.id, question.pyq);
                assertTrue(question.id, question.answerIndex < 4);
                cancelled += question.isCancelled() ? 1 : 0;
            }
        }
        assertEquals("2026 S2: 72; 2024: 11, 67; 2021: 76; 2019: 42, 194; 2018: 28, 33, 67; 2017: 198; 2016: 182", 11, cancelled);
    }
}

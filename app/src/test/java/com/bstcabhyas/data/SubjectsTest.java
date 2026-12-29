package com.bstcabhyas.data;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class SubjectsTest {
    @Test
    public void sharesAddUpToTheWholePaper() {
        int questions = 0;
        for (String code : Subjects.ORDER) {
            questions += Subjects.examShare(code);
        }
        assertEquals(Subjects.EXAM_QUESTIONS, questions);
        assertEquals(0, Subjects.examShare("sci"));
    }

    @Test
    public void groupsListEverySubjectOnceInPaperOrder() {
        List<String> grouped = new ArrayList<>();
        for (String[] group : Subjects.GROUPS) {
            grouped.addAll(Arrays.asList(group[1].split(",")));
        }
        assertEquals(Subjects.ORDER, grouped);
    }

    @Test
    public void unknownCodeHasNoName() {
        assertEquals("शिक्षण अभिक्षमता", Subjects.name("teach"));
        assertEquals("", Subjects.name("sci"));
        assertEquals("", Subjects.label("sci"));
    }
}

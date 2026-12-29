package com.bstcabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

/** The shipped notes index against the shipped bank: every linked topic exists, every notes subject has chapters, every chapter file exists. */
public class NotesBankLinkTest {
    static Reader asset(String name) throws Exception {
        return new InputStreamReader(new FileInputStream("src/main/assets/" + name), StandardCharsets.UTF_8);
    }

    @Test
    public void everyLinkedTopicIsInTheBank() throws Exception {
        Bank bank;
        NotesIndex n;
        try (Reader r = asset("bank.tsv")) {
            bank = new Bank(BankParser.parse(r));
        }
        try (Reader r = asset("notes/index.tsv")) {
            n = NotesIndex.parse(r);
        }
        assertEquals(new HashSet<>(Subjects.ORDER), new HashSet<>(n.subjects()));
        for (String code : n.subjects()) {
            for (NotesIndex.Chapter c : n.chapters(code)) {
                for (String t : c.topics) assertFalse(code + " / " + t, bank.byTopic(code, t).isEmpty());
            }
        }
        for (String code : Subjects.ORDER) {
            for (String topic : bank.topics(code)) {
                assertNotNull(code + " / " + topic + " has no chapter", n.chapterFor(code, topic));
            }
        }
    }

    @Test
    public void byTopicsJoinsTopicsWithoutRepeats() throws Exception {
        Bank bank;
        try (Reader r = asset("bank.tsv")) {
            bank = new Bank(BankParser.parse(r));
        }
        List<String> topics = Arrays.asList("संधि", "समास", "संधि");
        List<Question> both = bank.byTopics("hindi", topics);
        assertEquals(bank.byTopic("hindi", "संधि").size() + bank.byTopic("hindi", "समास").size(), both.size());
        assertEquals(both.size(), new HashSet<>(both).size());
        assertTrue(bank.byTopics("hindi", Arrays.<String>asList()).isEmpty());
    }

    @Test
    public void everyReadingChapterAndDiagramIsShipped() throws Exception {
        NotesIndex n;
        try (Reader r = asset("notes/index.tsv")) {
            n = NotesIndex.parse(r);
        }
        int reading = 0;
        java.util.regex.Pattern img = java.util.regex.Pattern.compile("<img src=\"([^\"]+)\"");
        for (String code : n.subjects()) {
            assertTrue(code + " theme", new java.io.File("src/main/assets/notes/" + code + "/theme.css").isFile());
            for (NotesIndex.Chapter c : n.chapters(code)) {
                reading++;
                assertTrue(c.asset(), c.asset().endsWith(".html"));
                java.io.File f = new java.io.File("src/main/assets/" + c.asset());
                assertTrue(f.getPath(), f.isFile());
                String html = new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                assertTrue(c.key + " has its section", html.contains("<h1>"));
                java.util.regex.Matcher m = img.matcher(html);
                while (m.find()) {
                    assertTrue(c.key + " " + m.group(1), new java.io.File("src/main/assets/notes/" + code + "/" + m.group(1)).isFile());
                }
            }
        }
        assertEquals(60 + 5, reading);
    }

    @Test
    public void notesStylesheetFindsItsFonts() throws Exception {
        String css = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/assets/notes/book.css")), StandardCharsets.UTF_8);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("url\\('([^']+)'\\)").matcher(css);
        int fonts = 0;
        while (m.find()) {
            fonts++;
            assertTrue(m.group(1), new java.io.File("src/main/assets/notes/" + m.group(1)).isFile());
        }
        assertEquals(8, fonts);
    }

}

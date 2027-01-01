package com.bstcabhyas.data;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Indexed, read-only view of the questions, with the revision flashcards and the past papers kept apart. Lookup keys are
 * NFC-normalised.
 */
public final class Bank {
    private final List<Question> all;
    private final Map<String, Question> byId = new HashMap<>();
    private final Map<String, List<Question>> bySubject = new HashMap<>();
    private final Map<String, LinkedHashMap<String, List<Question>>> byTopic = new HashMap<>();
    private final TreeMap<Integer, List<Question>> mocks = new TreeMap<>();
    private final TreeMap<Integer, List<Question>> pastPapers = new TreeMap<>();
    private final List<Question> cards;

    /**
     * Indexes the rows of the bank file.
     *
     * @param rows Questions with options and flashcards, in file order
     */
    public Bank(final List<Question> rows) {
        List<Question> questions = new ArrayList<>(rows.size());
        List<Question> flashcards = new ArrayList<>();
        for (Question row : rows) {
            byId.put(row.id, row);
            if (row.format == Format.SHORT_ANSWER) {
                flashcards.add(row);
            } else if (row.isPastPaper()) {
                addTo(pastPapers, row);
            } else {
                questions.add(row);
                index(row);
            }
        }
        all = Collections.unmodifiableList(questions);
        cards = Collections.unmodifiableList(flashcards);
        List<List<Question>> papers = new ArrayList<>(mocks.values());
        papers.addAll(pastPapers.values());
        for (List<Question> paper : papers) {
            Collections.sort(paper, new Comparator<Question>() {
                @Override
                public int compare(final Question first, final Question second) {
                    return Integer.compare(first.qNo, second.qNo);
                }
            });
        }
    }

    private void index(final Question question) {
        list(bySubject, question.subjectCode).add(question);
        LinkedHashMap<String, List<Question>> topics = byTopic.get(question.subjectCode);
        if (topics == null) {
            topics = new LinkedHashMap<>();
            byTopic.put(question.subjectCode, topics);
        }
        list(topics, nfc(question.topic)).add(question);
        if (question.isMock()) {
            addTo(mocks, question);
        }
    }

    private static void addTo(final TreeMap<Integer, List<Question>> papers, final Question question) {
        List<Question> paper = papers.get(question.paper);
        if (paper == null) {
            paper = new ArrayList<>();
            papers.put(question.paper, paper);
        }
        paper.add(question);
    }

    private static List<Question> list(Map<String, List<Question>> m, String key) {
        List<Question> l = m.get(key);
        if (l == null) m.put(key, l = new ArrayList<>());
        return l;
    }

    static String nfc(String s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFC);
    }

    /**
     * Returns every question with options, mock papers included.
     *
     * @return Questions in bank order, without the flashcards and the past papers
     */
    public List<Question> all() {
        return all;
    }

    /**
     * Returns every question with options, past papers included.
     *
     * @return The questions of {@link #all()}, then those of the past papers
     */
    public List<Question> withPast() {
        List<Question> questions = new ArrayList<>(all);
        for (List<Question> paper : pastPapers.values()) {
            questions.addAll(paper);
        }
        return questions;
    }

    /**
     * Returns what earlier exams asked from a subject.
     *
     * @param code  Subject code
     * @param topic Topic name, or {@code null} for the whole subject
     * @return Past-paper questions, oldest paper number first
     */
    public List<Question> pastBySubject(final String code, final String topic) {
        List<Question> questions = new ArrayList<>();
        for (List<Question> paper : pastPapers.values()) {
            for (Question question : paper) {
                if (question.subjectCode.equals(code) && (topic == null || nfc(question.topic).equals(nfc(topic)))) {
                    questions.add(question);
                }
            }
        }
        return questions;
    }

    /**
     * Returns the revision flashcards.
     *
     * @return Cards in the order they should be introduced
     */
    public List<Question> cards() {
        return cards;
    }

    public Question byId(String id) {
        return byId.get(id);
    }

    public List<Question> bySubject(String code) {
        List<Question> l = bySubject.get(code);
        return l == null ? Collections.<Question>emptyList() : Collections.unmodifiableList(l);
    }

    /** Topics of a subject in syllabus order (first-seen order in the bank). */
    public List<String> topics(String code) {
        LinkedHashMap<String, List<Question>> t = byTopic.get(code);
        return t == null ? Collections.<String>emptyList() : new ArrayList<>(t.keySet());
    }

    public List<Question> byTopic(String code, String topic) {
        LinkedHashMap<String, List<Question>> t = byTopic.get(code);
        List<Question> l = t == null ? null : t.get(nfc(topic));
        return l == null ? Collections.<Question>emptyList() : Collections.unmodifiableList(l);
    }

    /** Questions of several topics of one subject, topic by topic, each question once. */
    public List<Question> byTopics(String code, List<String> topics) {
        java.util.LinkedHashSet<Question> out = new java.util.LinkedHashSet<>();
        for (String t : topics) out.addAll(byTopic(code, t));
        return Collections.unmodifiableList(new ArrayList<>(out));
    }

    /**
     * Returns one mock or past paper.
     *
     * @param paper Paper number
     * @return Its questions in question-number order; empty when there is no such paper
     */
    public List<Question> mock(final int paper) {
        List<Question> questions = (paper > Question.PAST_PAPER_OFFSET ? pastPapers : mocks).get(paper);
        return questions == null ? Collections.<Question>emptyList() : Collections.unmodifiableList(questions);
    }

    public List<Integer> mockPapers() {
        return new ArrayList<>(mocks.keySet());
    }

    public List<Integer> pastPapers() {
        return new ArrayList<>(pastPapers.keySet());
    }
}

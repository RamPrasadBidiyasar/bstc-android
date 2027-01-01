package com.bstcabhyas.data;

import java.util.Collections;
import java.util.List;

/**
 * One question or flashcard from the bank. Immutable; built with {@link Builder}.
 */
public final class Question {
    /** Set name of the mock papers' questions. */
    public static final String MOCK_SET = "mock_paper";
    /** Set name of the official papers of earlier years. */
    public static final String PAST_PAPER_SET = "past_paper";
    /** Past papers are numbered from 201, so that they share the saved sessions with the mocks. */
    public static final int PAST_PAPER_OFFSET = 200;

    public final String id, set;
    /** Mock number, or past-paper number above {@link #PAST_PAPER_OFFSET}; 0 for practice questions. */
    public final int paper;
    /** Question number in its paper; 0 for practice questions. */
    public final int qNo;
    public final String subjectCode, topic;
    public final Format format;
    public final String question;
    /** Picture name (see {@code ui.Pictures}) shown under the question; empty when there is none. */
    public final String picture;
    public final List<String> statements;
    /** Rows of a matching question, two cells each, header row first. */
    public final List<List<String>> table;
    public final List<String> options;
    /** Picture name of each option; empty when the options are text. */
    public final List<String> optionPictures;
    /** Index of the right option; -1 for flashcards and for past-paper questions that do not count. */
    public final int answerIndex;
    /** The back of a flashcard; empty for questions with options. */
    public final String answerText;
    public final String explanation;
    /** Whether it was asked in an official paper. */
    public final boolean pyq;

    private Question(final Builder from) {
        id = from.id;
        set = from.set;
        paper = from.paper;
        qNo = from.qNo;
        subjectCode = from.subjectCode;
        topic = from.topic;
        format = from.format;
        question = from.question;
        picture = from.picture;
        statements = from.statements;
        table = from.table;
        options = from.options;
        optionPictures = from.optionPictures;
        answerIndex = from.answerIndex;
        answerText = from.answerText;
        explanation = from.explanation;
        pyq = from.pyq;
    }

    public boolean hasOptions() {
        return !options.isEmpty();
    }

    public boolean isMock() {
        return MOCK_SET.equals(set);
    }

    public boolean isPastPaper() {
        return PAST_PAPER_SET.equals(set);
    }

    /**
     * Returns whether a past-paper question does not count: the exam body dropped it, or none of its options is right.
     *
     * @return {@code true} when it can be shown but not marked
     */
    public boolean isCancelled() {
        return isPastPaper() && answerIndex < 0;
    }

    /**
     * Collects a question's fields; everything not set stays empty.
     */
    public static final class Builder {
        private final String id, set, subjectCode, topic;
        private int paper, qNo, answerIndex = -1;
        private Format format = Format.SINGLE;
        private String question = "", picture = "", answerText = "", explanation = "";
        private List<String> statements = Collections.emptyList();
        private List<List<String>> table = Collections.emptyList();
        private List<String> options = Collections.emptyList(), optionPictures = Collections.emptyList();
        private boolean pyq;

        public Builder(final String id, final String set, final String subjectCode, final String topic) {
            this.id = id;
            this.set = set;
            this.subjectCode = subjectCode;
            this.topic = topic;
        }

        /**
         * Places the question in a paper.
         *
         * @param paper Mock or past-paper number
         * @param qNo   Question number in that paper
         * @return This builder
         */
        public Builder paper(final int paper, final int qNo) {
            this.paper = paper;
            this.qNo = qNo;
            return this;
        }

        public Builder format(final Format format) {
            this.format = format;
            return this;
        }

        /**
         * Sets what is asked.
         *
         * @param question Question text, one paragraph
         * @param picture  Picture name, or an empty string
         * @return This builder
         */
        public Builder asks(final String question, final String picture) {
            this.question = question;
            this.picture = picture;
            return this;
        }

        public Builder statements(final List<String> statements) {
            this.statements = statements;
            return this;
        }

        public Builder table(final List<List<String>> table) {
            this.table = table;
            return this;
        }

        /**
         * Sets the options and the right one.
         *
         * @param options        Option texts
         * @param optionPictures Picture name of each option, or an empty list for text options
         * @param answerIndex    Index of the right option
         * @return This builder
         */
        public Builder options(final List<String> options, final List<String> optionPictures, final int answerIndex) {
            this.options = options;
            this.optionPictures = optionPictures;
            this.answerIndex = answerIndex;
            return this;
        }

        public Builder answerText(final String answerText) {
            this.answerText = answerText;
            return this;
        }

        public Builder explanation(final String explanation) {
            this.explanation = explanation;
            return this;
        }

        public Builder pyq(final boolean pyq) {
            this.pyq = pyq;
            return this;
        }

        public Question build() {
            return new Question(this);
        }
    }
}

package com.bstcabhyas.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The five parts of the Pre D.El.Ed. paper, with their Hindi names and question counts.
 */
public final class Subjects {
    private Subjects() {}

    /** Questions and marks of the whole paper. */
    public static final int EXAM_QUESTIONS = 200, EXAM_MARKS = 600;

    /** Subject codes in the order of the question paper. */
    public static final List<String> ORDER = Collections.unmodifiableList(Arrays.asList("mental", "raj", "teach", "eng", "hindi"));

    /** Groups of the Subjects screen: title, then member codes. */
    public static final String[][] GROUPS = {
            {"भाग अ, ब, स · 50-50 प्रश्न", "mental,raj,teach"},
            {"भाग द, भाषा · 20 + 30 प्रश्न", "eng,hindi"},
    };

    private static final class Subject {
        final String label, name;
        final int examShare;

        Subject(final String label, final String name, final int examShare) {
            this.label = label;
            this.name = name;
            this.examShare = examShare;
        }
    }

    private static final Map<String, Subject> BY_CODE = new LinkedHashMap<>();

    static {
        BY_CODE.put("mental", new Subject("मानसिक योग्यता", "मानसिक योग्यता", 50));
        BY_CODE.put("raj", new Subject("राजस्थान GK", "राजस्थान की सामान्य जानकारी", 50));
        BY_CODE.put("teach", new Subject("शिक्षण", "शिक्षण अभिक्षमता", 50));
        BY_CODE.put("eng", new Subject("English", "English", 20));
        BY_CODE.put("hindi", new Subject("हिंदी", "सामान्य हिंदी", 30));
    }

    /**
     * Returns how many of the 200 exam questions come from a subject.
     *
     * @param code Subject code
     * @return Question count, or 0 for an unknown code
     */
    public static int examShare(final String code) {
        Subject subject = BY_CODE.get(code);
        return subject == null ? 0 : subject.examShare;
    }

    /**
     * Returns the short name used on chips and tags.
     *
     * @param code Subject code
     * @return Name such as "राजस्थान GK", or an empty string for an unknown code
     */
    public static String label(final String code) {
        Subject subject = BY_CODE.get(code);
        return subject == null ? "" : subject.label;
    }

    /**
     * Returns the full name used in lists and headings.
     *
     * @param code Subject code
     * @return Name such as "राजस्थान की सामान्य जानकारी", or an empty string for an unknown code
     */
    public static String name(final String code) {
        Subject subject = BY_CODE.get(code);
        return subject == null ? "" : subject.name;
    }
}

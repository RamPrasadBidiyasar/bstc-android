package com.bstcabhyas.data;

/**
 * How a question is asked. {@link #of} maps the names written by tools/pack_bank.py.
 */
public enum Format {
    /** A direct question with one right option. */
    SINGLE,
    /** A classroom situation: what should the teacher do. */
    SITUATION,
    /** Numbered statements, conclusions or arguments to judge. */
    STATEMENTS,
    /** Two columns to match. */
    MATCH,
    /** "Which one is not…". */
    EXCEPTION,
    /** A picture in the question or in the options. */
    PICTURE,
    /** A revision flashcard: no options, the answer is on the back. */
    SHORT_ANSWER;

    /**
     * Returns the format for a name from bank.tsv.
     *
     * @param name Lower-case format name, for example {@code "short_answer"}
     * @return The format, or {@link #SINGLE} for an unknown name
     */
    public static Format of(final String name) {
        for (Format format : values()) {
            if (format.name().equalsIgnoreCase(name)) {
                return format;
            }
        }
        return SINGLE;
    }
}

package com.bstcabhyas.exam;

import com.bstcabhyas.data.Question;
import java.util.Locale;

/**
 * The real papers of earlier years, newest first as they are listed. They are taken like a mock, but have no date in
 * the plan and are counted apart from the mocks. The number is a key of saved progress: a new paper gets the next free
 * number, wherever its year places it in the list. 2021 has 198 questions, as two could not be found, and 2016 has 199,
 * as one is cut off in the only copy.
 */
public enum PastPaper {
    P2026_1(201, "2026 · पाली 1", "2026-1", "अंतिम आधिकारिक कुंजी"),
    P2026_2(202, "2026 · पाली 2", "2026-2", "अंतिम आधिकारिक कुंजी"),
    P2025_1(203, "2025 · पाली 1", "2025-1", "आधिकारिक कुंजी, आपत्तियों से पहले की"),
    P2025_2(204, "2025 · पाली 2", "2025-2", "आधिकारिक कुंजी, आपत्तियों से पहले की"),
    P2024(205, "2024", "2024", "आधिकारिक कुंजी, आपत्तियों से पहले की"),
    P2021(207, "2021", "2021", "आधिकारिक कुंजी नहीं, हल जाँचे हुए"),
    P2020(209, "2020", "2020", "आधिकारिक कुंजी नहीं, हल जाँचे हुए"),
    P2019(208, "2019", "2019", "आधिकारिक कुंजी नहीं, हल जाँचे हुए"),
    P2018(206, "2018", "2018", "आधिकारिक कुंजी"),
    P2017(210, "2017", "2017", "आधिकारिक कुंजी नहीं, हल जाँचे हुए"),
    P2016(211, "2016", "2016", "आधिकारिक कुंजी नहीं, हल जाँचे हुए");

    public final int number;
    /** Heading such as "2025 · पाली 1". */
    public final String title;
    /** Chart label such as "2025-1". */
    public final String shortTitle;
    /**
     * Which answer key its answers were checked against. Papers without an official key were solved twice and compared
     * with the publisher's answers where it printed them.
     */
    public final String key;

    PastPaper(final int number, final String title, final String shortTitle, final String key) {
        this.number = number;
        this.title = title;
        this.shortTitle = shortTitle;
        this.key = key;
    }

    public static boolean isPast(final int paper) {
        return paper > Question.PAST_PAPER_OFFSET;
    }

    /**
     * Returns the past paper with a number.
     *
     * @param number Paper number, such as 201
     * @return The paper, or {@code null} when the number belongs to a mock or to no paper
     */
    public static PastPaper of(final int number) {
        for (PastPaper paper : values()) {
            if (paper.number == number) {
                return paper;
            }
        }
        return null;
    }

    /**
     * Returns the heading of any paper.
     *
     * @param number Mock or past-paper number
     * @return "BSTC 2025 · पाली 1" for a past paper, "मॉक टेस्ट 07" for a mock
     */
    public static String titleOf(final int number) {
        PastPaper paper = of(number);
        return paper == null ? String.format(Locale.US, "मॉक टेस्ट %02d", number) : "BSTC " + paper.title;
    }
}

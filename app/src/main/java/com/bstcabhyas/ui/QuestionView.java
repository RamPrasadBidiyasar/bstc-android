package com.bstcabhyas.ui;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.UnderlineSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.exam.PastPaper;
import java.util.List;
import java.util.Locale;

/**
 * The question part of the Practice board: text, picture, then statements card or match table, and the content of an
 * option row.
 */
public final class QuestionView {
    private QuestionView() {}

    private static final int QUESTION_PICTURE_DP = 300, OPTION_PICTURE_DP = 96;
    private static final String[] NEGATIVES = {"नहीं", "असत्य", "ग़लत", "गलत", "NOT", "INCORRECT", "EXCEPT"};

    public static String formatLabel(Format f) {
        switch (f) {
            case STATEMENTS: return "कथन आधारित";
            case MATCH: return "सुमेलन";
            case EXCEPTION: return "कौन-सा नहीं";
            case SITUATION: return "कक्षा की स्थिति";
            case PICTURE: return "चित्र आधारित";
            default: return "एकल उत्तर";
        }
    }

    /**
     * Returns where a question comes from.
     *
     * @param question Question to describe
     * @return Text such as "मॉक 03 · Q12" or "2025 · पाली 1 · Q12"
     */
    public static String sourceLabel(final Question question) {
        if (question.isMock()) {
            return String.format(Locale.US, "मॉक %02d · Q%d", question.paper, question.qNo);
        }
        PastPaper paper = PastPaper.of(question.paper);
        return paper == null ? "अभ्यास प्रश्न" : paper.title + " · Q" + question.qNo;
    }

    /** The question text, 18sp bold; "which is NOT" questions get the negative word underlined. */
    public static CharSequence questionText(Question q) {
        if (q.format != Format.EXCEPTION) return q.question;
        SpannableString s = new SpannableString(q.question);
        String upper = q.question.toUpperCase(Locale.ROOT);
        for (String w : NEGATIVES) {
            int at = upper.indexOf(w.toUpperCase(Locale.ROOT));
            if (at >= 0) {
                s.setSpan(new UnderlineSpan(), at, at + w.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.setSpan(com.bstcabhyas.ui.UI.boldSpan(), at, at + w.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return s;
    }

    /** Adds the question text, picture, and statements or table to {@code into}, 12dp apart. */
    public static void bind(Context c, LinearLayout into, Question q, float textSp) {
        TextView t = UI.lines(UI.text(c, questionText(q), textSp, UI.INK, UI.BOLD), 1.3f);
        UI.add(into, t, 12);
        if (!q.picture.isEmpty()) {
            UI.add(into, Pictures.view(c, q.picture, QUESTION_PICTURE_DP, "प्रश्न का चित्र"), 12);
        }
        if (!q.statements.isEmpty()) {
            LinearLayout box = UI.col(c);
            box.setBackground(UI.outline(c, UI.CARD, 12, UI.LINE, 1));
            UI.pad(box, 12, 10, 12, 10);
            for (String st : q.statements) UI.add(box, UI.lines(UI.text(c, st, 15, UI.INK, UI.REG), 1.35f), 6);
            UI.add(into, box, 12);
        }
        if (!q.table.isEmpty()) UI.add(into, table(c, q.table), 12);
    }

    /**
     * Makes the content of an option: its text, or its picture.
     *
     * @param context Context of the screen
     * @param question Question the option belongs to
     * @param index   Option index
     * @return The view, without letter and frame
     */
    public static View option(final Context context, final Question question, final int index) {
        if (question.optionPictures.isEmpty()) {
            return UI.lines(UI.text(context, question.options.get(index), 15, UI.INK, UI.REG), 1.25f);
        }
        FrameLayout holder = new FrameLayout(context);
        holder.addView(Pictures.view(context, question.optionPictures.get(index), OPTION_PICTURE_DP, "विकल्प का चित्र"),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return holder;
    }

    private static View table(Context c, List<List<String>> rows) {
        LinearLayout box = UI.col(c);
        box.setBackground(UI.outline(c, UI.CARD, 12, UI.LINE, 1));
        box.setClipToOutline(true);
        for (int r = 0; r < rows.size(); r++) {
            List<String> row = rows.get(r);
            LinearLayout line = UI.row(c);
            line.setGravity(android.view.Gravity.TOP);
            line.setBackgroundColor(r == 0 ? UI.HOVER : UI.CARD);
            if (r > 0) UI.add(box, UI.divider(c, UI.LINE_SOFT), 0);
            for (int k = 0; k < 2; k++) {
                String cell = k < row.size() ? row.get(k) : "";
                TextView t = UI.text(c, cell, r == 0 ? 12 : 14, UI.INK, r == 0 ? UI.BOLD : UI.REG);
                UI.pad(t, 10, 6, 10, 6);
                if (k == 1) {
                    View sep = new View(c);
                    sep.setBackgroundColor(UI.LINE_SOFT);
                    line.addView(sep, new LinearLayout.LayoutParams(Math.max(1, UI.dp(c, 1)), LinearLayout.LayoutParams.MATCH_PARENT));
                }
                line.addView(t, UI.lpW(1));
            }
            box.addView(line, UI.matchWrap());
        }
        return box;
    }
}

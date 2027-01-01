package com.bstcabhyas.ui.screen;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.bstcabhyas.R;
import com.bstcabhyas.data.BankStore;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.data.Subjects;
import com.bstcabhyas.exam.MockSession;
import com.bstcabhyas.exam.PastPaper;
import com.bstcabhyas.exam.Scoring;
import com.bstcabhyas.store.Progress;
import com.bstcabhyas.store.Store;
import com.bstcabhyas.ui.Anim;
import com.bstcabhyas.ui.BaseActivity;
import com.bstcabhyas.ui.Nav;
import com.bstcabhyas.ui.QuestionView;
import com.bstcabhyas.ui.UI;
import java.util.List;
import java.util.Locale;

/**
 * A mock in progress (board 7). App mode: tap an option on each question, palette of all questions. OMR mode: questions are
 * read on screen and answers go on the bubble sheet. Time runs only while this screen is open and is saved on every change.
 */
public class MockLiveActivity extends BaseActivity {
    private static final String LETTERS = "ABCD";
    private static final int MARK = 0xFFD97706, MARK_BG = 0xFFFFF4E5, BUBBLE_LINE = 0xFFB9B1A3;

    private int paper, cur;
    private List<Question> qs;
    private MockSession s;
    private boolean omr;
    private long shownAt;

    private FrameLayout root;
    private LinearLayout content, options;
    private ScrollView scrollView;
    private TextView timer, markBtn;
    private View sheetScrim, sheet;
    private final Handler handler = new Handler();
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateTimer();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        staysAwake = true;
        paper = getIntent().getIntExtra("paper", 1);
        qs = BankStore.get(this).mock(paper);
        Progress p = progress();
        s = p.mocks.get(paper);
        if (s == null || s.submitted || s.answers.length != qs.size()) {
            s = new MockSession(paper, qs.size(), p.mockMode);
            p.mocks.put(paper, s);
        }
        omr = MockSession.MODE_OMR.equals(s.mode);
        build();
        cur = firstBlank();
        showQuestion();
    }

    private int firstBlank() {
        for (int i = 0; i < s.answers.length; i++) if (s.answers[i] == Scoring.NONE) return i;
        return 0;
    }

    @Override
    protected void onResume() {
        super.onResume();
        s.resume(System.currentTimeMillis());
        shownAt = SystemClock.elapsedRealtime();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        countTime();
        s.pause(System.currentTimeMillis());
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (sheet != null) {
            closeSheet();
            return;
        }
        Toast.makeText(this, (PastPaper.isPast(paper) ? "पेपर" : "मॉक") + " सेव है — बाद में जारी रखें", Toast.LENGTH_SHORT).show();
        super.onBackPressed();
    }

    /** Adds the time on the current question to its seconds. */
    private void countTime() {
        long now = SystemClock.elapsedRealtime();
        if (cur >= 0 && cur < s.secs.length) s.secs[cur] += (int) ((now - shownAt) / 1000);
        shownAt = now;
    }

    /** Folds running time into the session and writes it, so a killed app resumes where it was. */
    private void persist() {
        long now = System.currentTimeMillis();
        s.pause(now);
        s.resume(now);
        Store.save(this);
    }

    // ---- Layout -------------------------------------------------------------------------------------------------

    private void build() {
        root = new FrameLayout(this);
        root.setBackgroundColor(UI.PAPER);
        LinearLayout main = UI.col(this);
        root.addView(main, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = UI.row(this);
        head.setBackgroundColor(UI.CARD);
        UI.pad(head, 18, 14, 18, 10);
        LinearLayout ht = UI.col(this);
        ht.addView(UI.text(this, PastPaper.titleOf(paper), 16, UI.INK, UI.BOLD));
        ht.addView(UI.text(this, qs.size() + " प्रश्न · " + qs.size() * Scoring.RIGHT_MARKS + " अंक · नेगेटिव नहीं" + (omr ? " · OMR" : ""), 12, UI.MUTED, UI.REG));
        head.addView(ht, UI.lpW(1));
        timer = UI.text(this, "", 17, UI.INK, UI.BOLD);
        timer.setFontFeatureSettings("tnum");
        timer.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.Drawable clock = getDrawable(R.drawable.ic_timer).mutate();
        clock.setBounds(0, 0, UI.dp(this, 16), UI.dp(this, 16));
        timer.setCompoundDrawables(clock, null, null, null);
        timer.setCompoundDrawablePadding(UI.dp(this, 5));
        timer.setBackground(UI.rr(this, UI.HOVER, 10));
        UI.pad(timer, 10, 5, 10, 5);
        timer.setContentDescription("बचा समय");
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = tl.rightMargin = UI.dp(this, 10);
        head.addView(timer, tl);
        TextView submit = UI.text(this, "जमा करें", 14, UI.CARD, UI.BOLD);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(UI.press(this, UI.rr(this, UI.INK, 10), 10));
        UI.pad(submit, 12, 0, 12, 0);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openConfirm();
            }
        });
        head.addView(submit, new LinearLayout.LayoutParams(-2, UI.dp(this, 36)));
        main.addView(head);
        main.addView(UI.divider(this, UI.LINE));

        scrollView = new ScrollView(this);
        content = UI.col(this);
        UI.pad(content, 18, 14, 18, 14);
        scrollView.addView(content);
        main.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));

        main.addView(UI.divider(this, UI.LINE));
        LinearLayout bottom = UI.col(this);
        bottom.setBackgroundColor(UI.CARD);
        UI.pad(bottom, 18, 10, 18, 18);
        LinearLayout r1 = UI.row(this);
        markBtn = btn("बाद में देखें", R.drawable.ic_bookmark);
        markBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                s.marked[cur] = !s.marked[cur];
                persist();
                paintMark();
            }
        });
        r1.addView(markBtn, UI.lpW(1));
        TextView all = btn(omr ? "OMR शीट" : "सभी प्रश्न", R.drawable.ic_palette);
        all.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (omr) openOmrSheet();
                else openPalette();
            }
        });
        LinearLayout.LayoutParams al = UI.lpW(1);
        al.leftMargin = UI.dp(this, 8);
        r1.addView(all, al);
        bottom.addView(r1);
        LinearLayout r2 = UI.row(this);
        TextView prev = btn("← पिछला", 0);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go(cur - 1);
            }
        });
        prev.setSingleLine(true);
        r2.addView(prev, new LinearLayout.LayoutParams(UI.sp(this, 104), UI.dp(this, 48)));
        TextView next = btn(omr ? "अगला →" : "सेव करें और अगला →", 0);
        next.setTextColor(UI.CARD);
        next.setBackground(UI.press(this, UI.rr(this, UI.INDIGO, 12), 12));
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go(cur + 1);
            }
        });
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1);
        nl.leftMargin = UI.dp(this, 8);
        r2.addView(next, nl);
        LinearLayout.LayoutParams r2l = UI.matchWrap();
        r2l.topMargin = UI.dp(this, 10);
        bottom.addView(r2, r2l);
        main.addView(bottom);
        setContentView(root);
    }

    /** The board's .btn: 48dp, radius 12, 15sp bold, #D9D2C4 border. */
    private TextView btn(String label, int icon) {
        TextView t = UI.text(this, label, 15, UI.INK, UI.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
        t.setLayoutParams(new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1));
        t.setMinHeight(UI.dp(this, 48));
        UI.pad(t, 14, 0, 14, 0);
        if (icon != 0) {
            android.graphics.drawable.Drawable d = getDrawable(icon).mutate();
            d.setBounds(0, 0, UI.dp(this, 18), UI.dp(this, 18));
            d.setTint(UI.INK);
            t.setCompoundDrawables(d, null, null, null);
            t.setCompoundDrawablePadding(UI.dp(this, 6));
            UI.hugIcon(t);
        }
        return t;
    }

    private void paintMark() {
        boolean m = s.marked[cur];
        markBtn.setText(m ? "चिह्नित" : "बाद में देखें");
        markBtn.setBackground(UI.press(this, UI.outline(this, m ? UI.dk(MARK_BG) : UI.CARD, 12, m ? UI.dk(MARK) : UI.BTN_LINE, 1.5f), 12));
        markBtn.getCompoundDrawables()[0].setTint(m ? UI.dk(0xFFF2B45A) : UI.INK);
    }

    // ---- Question -----------------------------------------------------------------------------------------------

    private void go(int to) {
        if (to < 0 || to >= qs.size()) {
            if (to >= qs.size()) openConfirm();
            return;
        }
        countTime();
        cur = to;
        persist();
        showQuestion();
    }

    private void showQuestion() {
        Question q = qs.get(cur);
        content.removeAllViews();
        LinearLayout tags = UI.row(this);
        tags.addView(UI.tag(this, Subjects.label(q.subjectCode), UI.INDIGO_SOFT, UI.INDIGO));
        View gap = new View(this);
        tags.addView(gap, new LinearLayout.LayoutParams(0, 1, 1));
        tags.addView(UI.text(this, "प्रश्न " + (cur + 1) + " / " + qs.size(), 13, UI.MUTED, UI.SEMI));
        UI.add(content, tags, 0);
        QuestionView.bind(this, content, q, 18);
        options = UI.col(this);
        UI.add(content, options, 12);
        renderOptions();
        TextView note = UI.lines(UI.text(this, omr
                ? "उत्तर OMR शीट में भरें (नीचे “OMR शीट”)। ग़लत उत्तर पर अंक नहीं कटते, इसलिए कोई प्रश्न खाली न छोड़ें।"
                : "ग़लत उत्तर पर अंक नहीं कटते, इसलिए कोई प्रश्न खाली न छोड़ें। दोबारा टैप करने पर उत्तर हटेगा।", 12, UI.MUTED, UI.REG), 1.3f);
        note.setBackground(UI.rr(this, UI.nt(0xFFF1ECE3), 10));
        UI.pad(note, 10, 8, 10, 8);
        UI.add(content, note, 12);
        paintMark();
        scrollView.scrollTo(0, 0);
    }

    private void renderOptions() {
        options.removeAllViews();
        Question question = qs.get(cur);
        for (int index = 0; index < question.options.size(); index++) {
            UI.add(options, optionRow(question, index), 8);
        }
    }

    /** One option with its letter bubble; tappable only in app mode, since OMR answers go on the sheet. */
    private View optionRow(final Question question, final int index) {
        boolean chosen = s.answers[cur] == index;
        LinearLayout row = UI.row(this);
        UI.pad(row, 13, 11, 13, 11);
        row.setMinimumHeight(UI.dp(this, 44));
        GradientDrawable frame = UI.outline(this, chosen ? UI.INDIGO_BG : UI.CARD, 12, chosen ? UI.INDIGO : UI.LINE_OPT, 1.5f);
        row.setBackground(omr ? frame : UI.press(this, frame, 12));
        TextView bubble = UI.text(this, String.valueOf(LETTERS.charAt(index)), 13, chosen ? UI.CARD : UI.INK, UI.BOLD);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(chosen ? UI.rr(this, UI.INDIGO, 13) : UI.outline(this, 0, 13, UI.nt(BUBBLE_LINE), 1.5f));
        row.addView(bubble, new LinearLayout.LayoutParams(UI.dp(this, 26), UI.dp(this, 26)));
        LinearLayout.LayoutParams contentParams = UI.lpW(1);
        contentParams.leftMargin = UI.dp(this, 12);
        row.addView(QuestionView.option(this, question, index), contentParams);
        if (!omr) {
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    setAnswer(cur, index);
                    renderOptions();
                }
            });
        }
        return row;
    }

    /** Sets an answer or, when the same one is tapped again, clears it. */
    private void setAnswer(final int index, final int value) {
        s.answers[index] = s.answers[index] == value ? Scoring.NONE : value;
        persist();
    }

    private void updateTimer() {
        long now = System.currentTimeMillis();
        long left = s.remainingMs(now);
        if (left <= 0) {
            submit();
            return;
        }
        long sec = left / 1000;
        timer.setText(String.format(Locale.US, "%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60));
        int color = sec < 900 ? UI.WRONG : UI.INK;
        timer.setTextColor(color);
        timer.getCompoundDrawables()[0].setTint(color);
    }

    // ---- Sheets -------------------------------------------------------------------------------------------------

    private LinearLayout openSheet(String label) {
        closeSheet();
        sheetScrim = new View(this);
        sheetScrim.setBackgroundColor(0x6B1C1B19);
        sheetScrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheet();
            }
        });
        root.addView(sheetScrim, new FrameLayout.LayoutParams(-1, -1));
        Anim.fadeIn(sheetScrim, 200);
        LinearLayout sh = UI.col(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(UI.CARD);
        float r = UI.dp(this, 22);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sh.setBackground(bg);
        sh.setClickable(true);
        sh.setContentDescription(label);
        root.addView(sh, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        sheet = sh;
        return sh;
    }

    private void closeSheet() {
        if (sheet == null) return;
        final View sc = sheetScrim, sh = sheet;
        sheet = null;
        sheetScrim = null;
        root.removeView(sc);
        root.removeView(sh);
        showQuestion();
    }

    private LinearLayout sheetHeader(LinearLayout sh, String title) {
        LinearLayout h = UI.row(this);
        h.addView(UI.text(this, title, 18, UI.INK, UI.BOLD), UI.lpW(1));
        TextView x = UI.text(this, "×", 18, UI.INK, UI.REG);
        x.setGravity(Gravity.CENTER);
        x.setBackground(UI.press(this, UI.rr(this, UI.HOVER, 10), 10));
        x.setContentDescription("बंद करें");
        x.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheet();
            }
        });
        h.addView(x, new LinearLayout.LayoutParams(UI.dp(this, 36), UI.dp(this, 36)));
        sh.addView(h);
        return h;
    }

    /** {answered, marked for later, blank}. */
    private int[] counts() {
        int marked = 0;
        for (boolean mark : s.marked) {
            if (mark) {
                marked++;
            }
        }
        int answered = s.answeredCount();
        return new int[]{answered, marked, s.answers.length - answered};
    }

    private void openPalette() {
        countTime();
        LinearLayout sh = openSheet("प्रश्न पैलेट");
        UI.pad(sh, 18, 16, 18, 20);
        sheetHeader(sh, "सभी प्रश्न");
        int[] c = counts();
        LinearLayout legend = UI.row(this);
        legend.addView(legendItem(UI.INDIGO, 0, "उत्तर " + c[0]));
        legend.addView(legendItem(UI.dk(MARK_BG), UI.dk(MARK), "चिह्नित " + c[1]));
        legend.addView(legendItem(UI.CARD, UI.nt(0xFFCFC7B8), "खाली " + c[2]));
        UI.add(sh, legend, 12);
        LinearLayout grid = UI.col(this);
        for (int r = 0; r * 10 < qs.size(); r++) {
            LinearLayout line = UI.row(this);
            for (int k = 0; k < 10; k++) {
                final int i = r * 10 + k;
                if (i >= qs.size()) {
                    line.addView(new View(this), cellLp(k));
                    continue;
                }
                TextView cell = UI.text(this, String.valueOf(i + 1), 11, UI.INK2, UI.SEMI);
                cell.setGravity(Gravity.CENTER);
                int bg, ink, border = 0;
                float bw = 1.5f;
                if (i == cur) {
                    bg = UI.CARD; ink = UI.INDIGO; border = UI.INDIGO; bw = 2;
                } else if (s.marked[i]) {
                    bg = UI.dk(MARK_BG); ink = UI.dk(0xFF7A3E06); border = UI.dk(MARK);
                } else if (s.answers[i] != Scoring.NONE) {
                    bg = UI.INDIGO; ink = UI.CARD;
                } else {
                    bg = UI.CARD; ink = UI.INK2; border = UI.nt(0xFFCFC7B8);
                }
                cell.setTextColor(ink);
                cell.setBackground(border != 0 ? UI.outline(this, bg, 6, border, bw) : UI.rr(this, bg, 6));
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        cur = i;
                        shownAt = SystemClock.elapsedRealtime();
                        closeSheet();
                    }
                });
                line.addView(cell, cellLp(k));
            }
            UI.add(grid, line, 5);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(grid);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, Math.min(UI.dp(this, 31 * 15), getResources().getDisplayMetrics().heightPixels / 2));
        gl.topMargin = UI.dp(this, 12);
        sh.addView(sv, gl);
        Anim.sheetIn(sh);
    }

    private LinearLayout.LayoutParams cellLp(int k) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, 26), 1);
        if (k > 0) lp.leftMargin = UI.dp(this, 5);
        return lp;
    }

    private View legendItem(int fill, int border, String label) {
        LinearLayout r = UI.row(this);
        View sw = new View(this);
        sw.setBackground(border != 0 ? UI.outline(this, fill, 3, border, 1.5f) : UI.rr(this, fill, 3));
        r.addView(sw, new LinearLayout.LayoutParams(UI.dp(this, 12), UI.dp(this, 12)));
        TextView t = UI.text(this, label, 12, UI.nt(0xFF3E3A34), UI.REG);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = UI.dp(this, 4);
        tl.rightMargin = UI.dp(this, 12);
        r.addView(t, tl);
        return r;
    }

    /** OMR mode: the bubble sheet, one row of A–D per question, the current question's row highlighted. */
    private void openOmrSheet() {
        countTime();
        LinearLayout sh = openSheet("OMR शीट");
        UI.pad(sh, 18, 16, 18, 20);
        sheetHeader(sh, "OMR शीट");
        TextView hint = UI.text(this, "हर प्रश्न के सामने एक गोला भरें · दोबारा टैप करने पर गोला हटेगा", 12, UI.MUTED, UI.REG);
        UI.add(sh, hint, 6);
        final LinearLayout rows = UI.col(this);
        for (int i = 0; i < qs.size(); i++) rows.addView(omrRow(i));
        final ScrollView sv = new ScrollView(this);
        sv.addView(rows);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * .62f));
        lp.topMargin = UI.dp(this, 10);
        sh.addView(sv, lp);
        sv.post(new Runnable() {
            @Override
            public void run() {
                View r = rows.getChildAt(Math.max(0, cur - 2));
                if (r != null) sv.scrollTo(0, r.getTop());
            }
        });
        Anim.sheetIn(sh);
    }

    private View omrRow(final int i) {
        final LinearLayout r = UI.row(this);
        UI.pad(r, 8, 4, 8, 4);
        r.setBackground(i == cur ? UI.rr(this, UI.INDIGO_BG, 8) : null);
        TextView n = UI.text(this, String.valueOf(i + 1), 13, i == cur ? UI.INDIGO : UI.INK2, UI.BOLD);
        n.setFontFeatureSettings("tnum");
        r.addView(n, new LinearLayout.LayoutParams(UI.sp(this, 40), -2));
        for (int k = 0; k < LETTERS.length(); k++) {
            final int value = k;
            boolean on = s.answers[i] == value;
            TextView b = UI.text(this, String.valueOf(LETTERS.charAt(k)), 12, on ? UI.CARD : UI.INK2, UI.BOLD);
            b.setGravity(Gravity.CENTER);
            b.setBackground(on ? UI.rr(this, UI.INK, 14) : UI.outline(this, UI.CARD, 14, UI.nt(BUBBLE_LINE), 1.5f));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setAnswer(i, value);
                    ViewGroup parent = (ViewGroup) r.getParent();
                    int at = parent.indexOfChild(r);
                    parent.removeViewAt(at);
                    parent.addView(omrRow(i), at);
                }
            });
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(UI.dp(this, 32), UI.dp(this, 32));
            bl.leftMargin = UI.dp(this, 8);
            r.addView(b, bl);
        }
        return r;
    }

    private void openConfirm() {
        countTime();
        final LinearLayout sh = openSheet("जमा करने की पुष्टि");
        UI.pad(sh, 18, 20, 18, 22);
        sh.addView(UI.text(this, "जमा करने से पहले जाँच लें", 20, UI.INK, UI.BOLD));
        int[] c = counts();
        LinearLayout tiles = UI.row(this);
        tiles.addView(tile(c[0], "उत्तर दिए", UI.INDIGO_BG, UI.INDIGO), UI.lpW(1));
        tiles.addView(tile(c[1], "चिह्नित", UI.nt(0xFFF1ECE3), UI.INK), gapW());
        tiles.addView(tile(c[2], "खाली", c[2] > 0 ? UI.WRONG_BG : UI.nt(0xFFF1ECE3), c[2] > 0 ? UI.WRONG : UI.INK), gapW());
        UI.add(sh, tiles, 14);
        TextView note = UI.lines(UI.text(this, c[2] > 0
                ? c[2] + " प्रश्न खाली हैं। ग़लत उत्तर पर अंक नहीं कटते, इसलिए अंदाज़े से भी उत्तर भर दें: चार में से एक सही बैठ सकता है।"
                : "हर प्रश्न का उत्तर भरा है। जमा करने के लिए तैयार।", 14, c[2] > 0 ? UI.dk(0xFF7E2612) : UI.CORRECT_INK, UI.REG), 1.3f);
        note.setBackground(UI.rr(this, c[2] > 0 ? UI.WRONG_BG : UI.CORRECT_BG, 12));
        UI.pad(note, 12, 10, 12, 10);
        UI.add(sh, note, 14);
        if (c[2] > 0) {
            TextView blank = btn("पहले खाली प्रश्न पर जाएँ", 0);
            blank.setLayoutParams(new LinearLayout.LayoutParams(-1, UI.dp(this, 48)));
            blank.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    cur = firstBlank();
                    shownAt = SystemClock.elapsedRealtime();
                    closeSheet();
                }
            });
            UI.add(sh, blank, 14);
        }
        LinearLayout r = UI.row(this);
        TextView back = btn("वापस जाएँ", 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheet();
            }
        });
        r.addView(back, new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1));
        TextView go = btn("जमा करें", 0);
        go.setTextColor(UI.CARD);
        go.setBackground(UI.press(this, UI.rr(this, UI.INK, 12), 12));
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(0, UI.dp(this, 48), 1);
        gl.leftMargin = UI.dp(this, 8);
        r.addView(go, gl);
        UI.add(sh, r, 14);
        Anim.sheetIn(sh);
    }

    private LinearLayout.LayoutParams gapW() {
        LinearLayout.LayoutParams lp = UI.lpW(1);
        lp.leftMargin = UI.dp(this, 8);
        return lp;
    }

    private View tile(int n, String label, int bg, int ink) {
        LinearLayout t = UI.col(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setBackground(UI.rr(this, bg, 12));
        UI.pad(t, 8, 8, 8, 8);
        t.addView(UI.text(this, String.valueOf(n), 22, ink, UI.BOLD));
        t.addView(UI.text(this, label, 12, UI.nt(0xFF4A4640), UI.REG));
        return t;
    }

    private boolean submitted;

    private void submit() {
        if (submitted) return;
        submitted = true;
        handler.removeCallbacks(tick);
        countTime();
        long now = System.currentTimeMillis();
        s.pause(now);
        s.submitted = true;
        s.submittedAt = now;
        progress().recordMock(qs, s, now);
        Store.save(this);
        Intent i = Nav.intent(this, "MockAnalysisActivity");
        i.putExtra("paper", paper);
        Nav.open(this, i);
        finish();
    }
}

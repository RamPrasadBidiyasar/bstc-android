package com.bstcabhyas.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.BankStore;
import com.bstcabhyas.data.Subjects;
import com.bstcabhyas.exam.MockSession;
import com.bstcabhyas.exam.PastPaper;
import com.bstcabhyas.exam.Plan;
import com.bstcabhyas.exam.Scoring;
import com.bstcabhyas.store.Progress;
import com.bstcabhyas.ui.BaseActivity;
import com.bstcabhyas.ui.Guide;
import com.bstcabhyas.ui.Nav;
import com.bstcabhyas.ui.TabBar;
import com.bstcabhyas.ui.UI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mocks (board 6): the next mock with OMR / app choice, the dated plan to the exam, and the marking rules; or, after the
 * switch at the top, the papers of earlier years.
 */
public class MocksActivity extends BaseActivity {
    static final String NOTE_OMR = "असली परीक्षा जैसा: प्रश्न स्क्रीन पर पढ़ें और उत्तर ऐप की OMR शीट में गोले भरकर दें। समय 3 घंटे, विश्लेषण तुरंत।";
    static final String NOTE_APP = "टैप करके उत्तर, सभी प्रश्नों का पैलेट और टाइमर। रोज़ के अभ्यास के लिए आसान, पर परीक्षा से पहले कम-से-कम 3 मॉक OMR पर दें।";

    /** Why a past paper behaves a little differently from a mock. */
    private static final String PAST_NOTE = "जो प्रश्न परीक्षा में निरस्त हुए या जिनका कोई विकल्प सही नहीं था, वे गिने नहीं जाते। पेपर देने के बाद उसके प्रश्न विषय के ‘पुराने पेपर’ मोड में खुलते हैं।";
    private static final int HALF_MARKS = Subjects.EXAM_MARKS / 2;
    /** Intent extra: {@code true} opens the past papers instead of the mocks. */
    static final String EXTRA_PAST = "past";

    private LinearLayout body;
    private int selected;
    private boolean isPastShown;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        isPastShown = getIntent().getBooleanExtra(EXTRA_PAST, false);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.MOCKS, true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        selected = 0;
        render();
    }

    private void render() {
        body.removeAllViews();
        final Progress p = progress();
        Bank bank = BankStore.get(this);
        if (isPastShown) {
            renderPast(bank);
            return;
        }
        Map<Integer, LocalDate> done = p.mockDates();
        Plan examPlan = p.plan();
        LocalDate today = LocalDate.ofEpochDay(p.epochDay(System.currentTimeMillis()));
        List<Integer> papers = bank.mockPapers();
        List<Plan.MockDay> schedule = examPlan.schedule(papers, done, today);
        Plan.MockDay next = examPlan.nextMock(papers, done, today);
        if (selected == 0 && next != null) selected = next.paper;

        UI.add(body, UI.titleRow(this, "मॉक टेस्ट", done.size() + " / " + papers.size() + " पूरे"), 0);
        UI.add(body, sections(), 12);

        // Next mock card
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        if (selected == 0) {
            card.addView(UI.text(this, "सभी " + papers.size() + " मॉक पूरे", 19, UI.INK, UI.BOLD));
            card.addView(UI.lines(UI.text(this, "अब ग़लतियाँ दोहराएँ और रिवीजन करें। किसी मॉक की पंक्ति पर टैप करके उसका विश्लेषण देखें।", 13, UI.INK2, UI.REG), 1.2f));
        } else {
            Plan.MockDay day = dayFor(selected, schedule);
            card.addView(UI.text(this, selected == (next == null ? -1 : next.paper) ? "अगला मॉक" : "चुना गया मॉक", 12, UI.MUTED, UI.BOLD));
            card.addView(UI.text(this, String.format(Locale.US, "मॉक %02d · ", selected) + UI.hindiDate(day.date), 19, UI.INK, UI.BOLD));
            card.addView(UI.text(this, "200 प्रश्न · 600 अंक · 3 घंटे · परीक्षा के समय पर दें", 13, UI.INK2, UI.REG));
            addStart(card, String.format(Locale.US, "मॉक %02d", selected), "मॉक");
        }
        UI.add(body, card, 14);

        // Plan
        LinearLayout plan = UI.card(this, 18);
        UI.pad(plan, 0, 6, 0, 6);
        LinearLayout ph = UI.row(this);
        UI.pad(ph, 14, 6, 14, 6);
        TextView a = UI.text(this, "परीक्षा तक का मॉक प्लान", 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        ph.addView(a, UI.lpW(1));
        TextView b = UI.text(this, "अंक / 600", 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        ph.addView(b);
        plan.addView(ph);
        for (int k = 0; k < schedule.size(); k++) plan.addView(planRow(schedule.get(k), k == schedule.size() - 1, p, bank));
        UI.add(body, plan, 14);

        UI.add(body, rules(), 14);
        Guide.show(this, "mocks",
                Guide.step(card, "अगला मॉक",
                        "हर मॉक असली परीक्षा जैसा है: 200 प्रश्न, 3 घंटे, सही उत्तर पर 3 अंक, ग़लत पर कुछ नहीं कटता। तारीख़ से पहले भी दे सकते हैं।"));
    }

    /**
     * Adds what starts the selected paper: the app / OMR choice, or how far an unfinished attempt has come, and the button.
     *
     * @param card Card of the selected paper
     * @param name Paper as named on the button
     * @param kind What the paper is called in a sentence: "मॉक" or "पेपर"
     */
    private void addStart(final LinearLayout card, final String name, final String kind) {
        Progress p = progress();
        MockSession running = p.mocks.get(selected);
        // A paper that was only opened (nothing bubbled or marked) can still change mode and starts afresh.
        boolean inProgress = running != null && !running.submitted && !running.untouched();
        if (!inProgress) {
            LinearLayout seg = UI.row(this);
            seg.setBackground(UI.rr(this, UI.CHIP_BG, 12));
            UI.pad(seg, 3, 3, 3, 3);
            seg.addView(modeSegment("ऐप में टैप करें", "app"), UI.lpW(1));
            seg.addView(modeSegment("OMR शीट पर", "omr"), UI.lpW(1));
            UI.add(card, seg, 12);
            TextView note = UI.lines(UI.text(this, "omr".equals(p.mockMode) ? NOTE_OMR : NOTE_APP, 13, UI.nt(0xFF3E3A34), UI.REG), 1.3f);
            note.setBackground(UI.rr(this, UI.PAPER, 10));
            UI.pad(note, 10, 8, 10, 8);
            UI.add(card, note, 12);
        } else {
            long left = running.remainingMs(System.currentTimeMillis()) / 60000;
            TextView note = UI.lines(UI.text(this, "यह " + kind + " अधूरा है (" + ("omr".equals(running.mode) ? "OMR" : "ऐप") + " मोड) · लगभग " + left
                    + " मिनट बचे · " + running.answeredCount() + " उत्तर भरे", 13, UI.nt(0xFF3E3A34), UI.REG), 1.3f);
            note.setBackground(UI.rr(this, UI.PAPER, 10));
            UI.pad(note, 10, 8, 10, 8);
            UI.add(card, note, 12);
        }
        TextView go = UI.button(this, name + " " + (inProgress ? "जारी रखें" : "शुरू करें"), UI.INDIGO, UI.CARD);
        go.getLayoutParams().height = UI.dp(this, 50);
        UI.withArrow(go);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MockSession open = progress().mocks.get(selected);
                if (open != null && !open.submitted && open.untouched()) progress().mocks.remove(selected);
                Intent i = Nav.intent(MocksActivity.this, "MockLiveActivity");
                i.putExtra("paper", selected);
                Nav.open(MocksActivity.this, i);
            }
        });
        UI.add(card, go, 12);
    }

    /**
     * Returns the switch between the mocks and the papers of earlier years.
     */
    private View sections() {
        LinearLayout sections = UI.row(this);
        sections.setBackground(UI.rr(this, UI.CHIP_BG, 12));
        UI.pad(sections, 3, 3, 3, 3);
        sections.addView(section("मॉक", false), UI.lpW(1));
        sections.addView(section("पुराने पेपर", true), UI.lpW(1));
        return sections;
    }

    private View section(final String label, final boolean isPast) {
        return segment(label, isPast == isPastShown, new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                isPastShown = isPast;
                selected = 0;
                render();
            }
        });
    }

    /**
     * Shows the papers of earlier years. They have no date: any of them can be chosen and taken at any time.
     */
    private void renderPast(final Bank bank) {
        Progress p = progress();
        List<Integer> papers = new ArrayList<>();
        for (PastPaper paper : PastPaper.values()) {
            if (!bank.mock(paper.number).isEmpty()) {
                papers.add(paper.number);
            }
        }
        if (selected == 0) {
            selected = nextPast(papers, p);
        }
        UI.add(body, UI.titleRow(this, "पुराने पेपर", p.submitted(true).size() + " / " + papers.size() + " पूरे"), 0);
        UI.add(body, sections(), 12);
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        if (selected == 0) {
            card.addView(UI.text(this, "सभी " + papers.size() + " पुराने पेपर पूरे", 19, UI.INK, UI.BOLD));
            card.addView(UI.lines(UI.text(this, "किसी पेपर पर टैप करके उसका विश्लेषण देखें।", 13, UI.INK2, UI.REG), 1.2f));
        } else {
            card.addView(UI.text(this, "चुना गया पेपर", 12, UI.MUTED, UI.BOLD));
            card.addView(UI.text(this, PastPaper.titleOf(selected), 19, UI.INK, UI.BOLD));
            card.addView(UI.lines(UI.text(this, "असली परीक्षा में पूछे गए " + bank.mock(selected).size() + " प्रश्न · 3 घंटे। जब चाहें दें, इनकी कोई तारीख़ नहीं है।", 13, UI.INK2, UI.REG), 1.2f));
            addStart(card, "पेपर", "पेपर");
        }
        UI.add(body, card, 14);
        LinearLayout list = UI.card(this, 18);
        UI.pad(list, 0, 6, 0, 6);
        TextView heading = UI.text(this, "असली पेपर, नए से पुराने", 12, UI.MUTED, UI.BOLD);
        heading.setLetterSpacing(.04f);
        UI.pad(heading, 14, 6, 14, 6);
        list.addView(heading);
        for (int paper : papers) {
            list.addView(pastRow(PastPaper.of(paper), p));
        }
        UI.add(body, list, 14);
        UI.add(body, UI.lines(UI.text(this, PAST_NOTE, 13, UI.INK2, UI.REG), 1.3f), 14);
        UI.add(body, rules(), 14);
    }

    /**
     * Returns the paper to offer first: one already begun, else the first one not taken, or 0 when all are done.
     */
    private static int nextPast(final List<Integer> papers, final Progress p) {
        int next = 0;
        for (int paper : papers) {
            MockSession session = p.mocks.get(paper);
            if (session != null && !session.submitted && !session.untouched()) {
                return paper;
            }
            if (next == 0 && (session == null || !session.submitted)) {
                next = paper;
            }
        }
        return next;
    }

    private View pastRow(final PastPaper paper, final Progress p) {
        final MockSession session = p.mocks.get(paper.number);
        final boolean isDone = session != null && session.submitted;
        boolean isSelected = paper.number == selected;
        LinearLayout row = UI.row(this);
        UI.pad(row, 14, 7, 14, 7);
        row.setMinimumHeight(UI.dp(this, 46));
        row.setBackgroundColor(isSelected ? UI.INDIGO_BG : UI.CARD);
        View dot = new View(this);
        dot.setBackground(isDone ? UI.rr(this, UI.CORRECT, 5) : isSelected ? UI.rr(this, UI.INDIGO, 5)
                : UI.outline(this, UI.CARD, 5, UI.nt(0xFFB9B1A3), 1.5f));
        row.addView(dot, new LinearLayout.LayoutParams(UI.dp(this, 10), UI.dp(this, 10)));
        LinearLayout names = UI.col(this);
        names.addView(UI.text(this, paper.title, 15, UI.INK, isSelected ? UI.BOLD : UI.SEMI));
        names.addView(UI.text(this, paper.key, 12, UI.MUTED, UI.REG));
        LinearLayout.LayoutParams nameLayout = UI.lpW(1);
        nameLayout.leftMargin = UI.dp(this, 10);
        row.addView(names, nameLayout);
        if (isDone) {
            Scoring.Result result = Scoring.score(BankStore.get(this).mock(paper.number), session.answers);
            row.addView(UI.text(this, String.valueOf(result.marks()), 14, marksColor(result.marks()), UI.BOLD));
            row.addView(UI.text(this, " /" + result.questions() * Scoring.RIGHT_MARKS, 12, UI.MUTED, UI.REG));
        } else {
            row.addView(UI.text(this, session != null && !session.untouched() ? "अधूरा" : "—", 14, UI.MUTED, UI.BOLD));
        }
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                if (isDone) {
                    Intent intent = Nav.intent(MocksActivity.this, "MockAnalysisActivity");
                    intent.putExtra("paper", paper.number);
                    Nav.open(MocksActivity.this, intent);
                } else {
                    selected = paper.number;
                    render();
                    scroll.smoothScrollTo(0, 0);
                }
            }
        });
        row.setForeground(UI.press(this, UI.rr(this, 0, 0), 0));
        LinearLayout column = UI.col(this);
        column.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
        column.addView(row);
        return column;
    }

    /** Scores from half marks up are shown in green. This is a study aid, not an official cut-off. */
    private static int marksColor(final int marks) {
        return marks < HALF_MARKS ? UI.SAFFRON_INK : UI.CORRECT;
    }

    private Plan.MockDay dayFor(int paper, List<Plan.MockDay> schedule) {
        for (Plan.MockDay d : schedule) if (d.paper == paper) return d;
        return schedule.get(0);
    }

    private View modeSegment(final String label, final String mode) {
        return segment(label, mode.equals(progress().mockMode), new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                progress().mockMode = mode;
                render();
            }
        });
    }

    private TextView segment(final String label, final boolean isOn, final View.OnClickListener onClick) {
        TextView t = UI.text(this, label, 14, isOn ? UI.INK : UI.INK2, UI.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(UI.dp(this, 40));
        t.setBackground(isOn ? UI.rr(this, UI.CARD, 9) : null);
        if (isOn) {
            t.setElevation(UI.dp(this, 1));
        }
        t.setOnClickListener(onClick);
        return t;
    }

    private View planRow(final Plan.MockDay d, boolean isExam, Progress p, Bank bank) {
        int dot, bg, ink, ring = 0;
        boolean bold = false;
        String right;
        boolean scored = false;
        final MockSession s = d.paper > 0 ? p.mocks.get(d.paper) : null;
        if (isExam) {
            dot = UI.INK; bg = UI.br(0xFFE9E9FB); ink = UI.dark ? UI.INDIGO : UI.NAVY; bold = true; right = "";
        } else if (d.paper == 0) {
            dot = UI.SAFFRON; bg = UI.dk(0xFFFFF8EE); ink = UI.dk(0xFF8A4A06); right = "";
        } else if (s != null && s.submitted) {
            int marks = Scoring.score(bank.mock(d.paper), s.answers).marks();
            dot = UI.CORRECT; bg = UI.CARD;
            ink = marksColor(marks);
            right = String.valueOf(marks);
            scored = true;
        } else if (d.paper == selected) {
            dot = UI.INDIGO; bg = UI.INDIGO_BG; ink = UI.INDIGO; bold = true;
            right = s != null && !s.untouched() ? "जारी" : "अगला";
        } else {
            dot = UI.CARD; bg = UI.CARD; ink = UI.MUTED; ring = UI.nt(0xFFB9B1A3);
            right = s != null && !s.untouched() ? "अधूरा" : "—";
        }
        LinearLayout col = UI.col(this);
        col.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 7, 14, 7);
        r.setMinimumHeight(UI.dp(this, 42));
        r.setBackgroundColor(bg);
        View dv = new View(this);
        dv.setBackground(ring != 0 ? UI.outline(this, dot, 5, ring, 1.5f) : UI.rr(this, dot, 5));
        r.addView(dv, new LinearLayout.LayoutParams(UI.dp(this, 10), UI.dp(this, 10)));
        TextView date = UI.text(this, d.dateLabel, 13, isExam ? (UI.dark ? UI.INDIGO : UI.NAVY) : UI.INK2, UI.REG);
        date.setSingleLine(true);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(UI.sp(this, 74), ViewGroup.LayoutParams.WRAP_CONTENT);
        dl.leftMargin = UI.dp(this, 10);
        r.addView(date, dl);
        TextView name = UI.lines(UI.text(this, d.label, 15, isExam ? (UI.dark ? UI.INDIGO : UI.NAVY) : UI.INK, bold ? UI.BOLD : UI.SEMI), 1.1f);
        LinearLayout.LayoutParams nl = UI.lpW(1);
        nl.leftMargin = UI.dp(this, 10);
        r.addView(name, nl);
        if (!right.isEmpty()) r.addView(UI.text(this, right, 14, ink, UI.BOLD));
        if (scored) r.addView(UI.text(this, " /600", 12, UI.MUTED, UI.REG));
        if (d.paper > 0) {
            r.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (s != null && s.submitted) {
                        Intent i = Nav.intent(MocksActivity.this, "MockAnalysisActivity");
                        i.putExtra("paper", d.paper);
                        Nav.open(MocksActivity.this, i);
                    } else {
                        selected = d.paper;
                        render();
                        if (scroll != null) scroll.smoothScrollTo(0, 0);
                    }
                }
            });
            r.setForeground(UI.press(this, UI.rr(this, 0, 0), 0));
        }
        col.addView(r);
        return col;
    }

    private View rules() {
        LinearLayout box = UI.card(this, 16);
        UI.pad(box, 14, 12, 14, 12);
        box.addView(UI.text(this, "अंकन नियम", 15, UI.INK, UI.BOLD));
        String[][] cells = {{"+3", " सही उत्तर", "17603C"}, {"0", " ग़लत या खाली", "1C1B19"}};
        LinearLayout row = UI.row(this);
        for (String[] cell : cells) {
            android.text.SpannableStringBuilder rule = new android.text.SpannableStringBuilder(cell[0]);
            rule.setSpan(new android.text.style.ForegroundColorSpan(UI.dk(0xFF000000 | Integer.parseInt(cell[2], 16))), 0, rule.length(), 0);
            rule.setSpan(UI.boldSpan(), 0, rule.length(), 0);
            rule.append(cell[1]);
            row.addView(UI.text(this, rule, 13, UI.INK, UI.REG), UI.lpW(1));
        }
        UI.add(box, row, 8);
        TextView tip = UI.lines(UI.text(this, "नेगेटिव अंकन नहीं है: आख़िरी 5 मिनट में बचे हुए सभी गोले भर दें।", 13, UI.CORRECT_INK, UI.REG), 1.2f);
        tip.setBackground(UI.rr(this, UI.CORRECT_BG, 8));
        UI.pad(tip, 8, 6, 8, 6);
        UI.add(box, tip, 8);
        return box;
    }
}

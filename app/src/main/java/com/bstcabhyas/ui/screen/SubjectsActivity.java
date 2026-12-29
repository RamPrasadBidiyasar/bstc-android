package com.bstcabhyas.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.bstcabhyas.R;
import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.BankStore;
import com.bstcabhyas.data.Subjects;
import com.bstcabhyas.exam.PracticeSet;
import com.bstcabhyas.exam.Stats;
import com.bstcabhyas.ui.BaseActivity;
import com.bstcabhyas.ui.Guide;
import com.bstcabhyas.ui.Nav;
import com.bstcabhyas.ui.TabBar;
import com.bstcabhyas.ui.UI;
import com.bstcabhyas.ui.widget.BarView;
import java.text.Normalizer;
import java.util.Locale;

/** Subjects (board 2): topic search, quick mixed set, and every subject with its mastery bar. */
public class SubjectsActivity extends BaseActivity {
    private String query = "";
    private LinearLayout list;
    private View quickCard;
    private Bank bank;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        bank = BankStore.get(this);
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.SUBJECTS, true);

        String total = String.format(Locale.US, "%,d", bank.all().size());
        UI.add(body, UI.titleRow(this, "विषय", total + " प्रश्न · " + Subjects.ORDER.size() + " भाग"), 0);

        LinearLayout search = UI.row(this);
        search.setBackground(UI.outline(this, UI.CARD, 12, UI.LINE, 1));
        UI.pad(search, 12, 0, 12, 0);
        search.addView(UI.icon(this, R.drawable.ic_search, UI.MUTED, 18));
        EditText input = new EditText(this);
        input.setHint("टॉपिक खोजें — जैसे ‘संधि’, ‘रक्त संबंध’");
        input.setHintTextColor(UI.nt(0xFF9A948A));
        input.setTextColor(UI.INK);
        input.setTypeface(UI.REG);
        input.setTextSize(15);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setContentDescription("टॉपिक खोजें");
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        il.leftMargin = UI.dp(this, 8);
        search.addView(input, il);
        search.setLayoutParams(new LinearLayout.LayoutParams(-1, UI.dp(this, 44)));
        UI.add(body, search, 14);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override
            public void afterTextChanged(Editable e) {
                query = e.toString().trim();
                render();
            }
        });

        LinearLayout quick = UI.row(this);
        quick.setBackground(UI.press(this, UI.rr(this, UI.INDIGO_SOFT, 16), 16));
        UI.pad(quick, 14, 12, 14, 12);
        FrameLayout tile = new FrameLayout(this);
        tile.setBackground(UI.rr(this, UI.INDIGO, 12));
        tile.addView(UI.icon(this, R.drawable.ic_shuffle, UI.CARD, 20), new FrameLayout.LayoutParams(UI.dp(this, 20), UI.dp(this, 20), Gravity.CENTER));
        quick.addView(tile, new LinearLayout.LayoutParams(UI.dp(this, 40), UI.dp(this, 40)));
        LinearLayout qt = UI.col(this);
        qt.addView(UI.text(this, "क्विक 10 — मिला-जुला", 16, UI.INK, UI.BOLD));
        qt.addView(UI.text(this, "सभी विषयों से, आपके कमज़ोर टॉपिक ज़्यादा", 13, UI.nt(0xFF4A4640), UI.REG));
        LinearLayout.LayoutParams ql = UI.lpW(1);
        ql.leftMargin = ql.rightMargin = UI.dp(this, 12);
        quick.addView(qt, ql);
        quick.addView(UI.icon(this, R.drawable.ic_chevron, UI.INDIGO, 20));
        quick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.practice(SubjectsActivity.this, null, null, PracticeSet.Mode.QUICK.name(), null, "क्विक 10");
            }
        });
        UI.add(body, quick, 14);
        quickCard = quick;

        list = UI.col(this);
        UI.add(body, list, 14);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        list.removeAllViews();
        if (!query.isEmpty()) {
            renderSearch();
            return;
        }
        long delay = 0;
        for (String[] g : Subjects.GROUPS) {
            LinearLayout card = UI.card(this, 16);
            UI.pad(card, 0, 6, 0, 6);
            TextView h = UI.text(this, g[0], 12, UI.MUTED, UI.BOLD);
            h.setLetterSpacing(.04f);
            UI.pad(h, 14, 6, 14, 2);
            card.addView(h);
            for (String code : g[1].split(",")) {
                card.addView(subjectRow(code, delay));
                delay += 40;
            }
            UI.add(list, card, 14);
        }
        Guide.show(this, "subjects",
                Guide.step(quickCard, "क्विक 10",
                        "समय कम हो तो यह करें: सभी विषयों से 10 प्रश्न, जिनमें आपके कमज़ोर टॉपिक के प्रश्न ज़्यादा होते हैं।"));
    }

    private View subjectRow(final String code, long delay) {
        LinearLayout row = UI.col(this);
        UI.pad(row, 14, 8, 14, 8);
        row.setMinimumHeight(UI.dp(this, 44));
        row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
        float m = PracticeSet.mastery(bank.bySubject(code), progress());
        int pct = Math.round(m * 100);
        LinearLayout top = UI.row(this);
        top.addView(UI.text(this, Subjects.name(code), 15, UI.INK, UI.SEMI), UI.lpW(1));
        top.addView(UI.text(this, Stats.percentOrDash(pct, Stats.attempts(bank.bySubject(code), progress())[1]), 15, UI.INK, UI.BOLD));
        row.addView(top);
        LinearLayout bottom = UI.row(this);
        BarView bar = new BarView(this, UI.LINE_SOFT, pct < 40 ? UI.WEAK : UI.INDIGO);
        bar.set(m, pct < 40 ? UI.WEAK : UI.INDIGO);
        bottom.addView(bar, new LinearLayout.LayoutParams(0, UI.dp(this, 6), 1));
        TextView count = UI.text(this, bank.bySubject(code).size() + " प्रश्न", 12, UI.MUTED, UI.REG);
        count.setGravity(Gravity.END);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(UI.sp(this, 64), ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.leftMargin = UI.dp(this, 8);
        bottom.addView(count, cl);
        LinearLayout.LayoutParams bl = UI.matchWrap();
        bl.topMargin = UI.dp(this, 4);
        row.addView(bottom, bl);
        bar.grow(0, delay, 900);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = Nav.intent(SubjectsActivity.this, "TopicActivity");
                i.putExtra("subject", code);
                Nav.open(SubjectsActivity.this, i);
            }
        });
        return row;
    }

    private static String norm(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    private void renderSearch() {
        String q = norm(query);
        LinearLayout card = UI.card(this, 16);
        UI.pad(card, 0, 6, 0, 6);
        int found = 0;
        for (final String code : Subjects.ORDER) {
            for (final String topic : bank.topics(code)) {
                if (!norm(topic).contains(q)) continue;
                LinearLayout row = UI.col(this);
                UI.pad(row, 14, 8, 14, 8);
                row.setMinimumHeight(UI.dp(this, 44));
                row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
                row.addView(UI.text(this, topic, 15, UI.INK, UI.SEMI));
                row.addView(UI.text(this, Subjects.label(code) + " · " + bank.byTopic(code, topic).size() + " प्रश्न", 12, UI.MUTED, UI.REG));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Nav.practice(SubjectsActivity.this, code, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                    }
                });
                card.addView(row);
                found++;
            }
        }
        if (found == 0) {
            TextView none = UI.text(this, "“" + query + "” से कोई टॉपिक नहीं मिला", 15, UI.INK2, UI.REG);
            UI.pad(none, 14, 10, 14, 10);
            card.addView(none);
        }
        UI.add(list, card, 0);
    }
}

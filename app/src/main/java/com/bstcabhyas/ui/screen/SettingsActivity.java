package com.bstcabhyas.ui.screen;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.DatePicker;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import com.bstcabhyas.R;
import com.bstcabhyas.alarm.Reminder;
import com.bstcabhyas.exam.Plan;
import com.bstcabhyas.store.Progress;
import com.bstcabhyas.store.Store;
import com.bstcabhyas.ui.BaseActivity;
import com.bstcabhyas.ui.Guide;
import com.bstcabhyas.ui.ThemeChoice;
import com.bstcabhyas.ui.UI;
import java.time.LocalDate;

/** Settings, reached from the Progress header: exam date, daily goal, light or dark look, reminder, and resetting progress. */
public class SettingsActivity extends BaseActivity {
    private LinearLayout body;
    private TextView blocked;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 16, 20, 24);
        setScreen(body, -1, true);
        render();
    }

    private void render() {
        body.removeAllViews();
        final Progress p = progress();
        int bankTotal = com.bstcabhyas.data.BankStore.get(this).all().size();
        Plan.syncAutoGoal(p, bankTotal);
        body.addView(UI.backLink(this, "प्रगति"));
        UI.add(body, UI.text(this, "सेटिंग्स", 26, UI.INK, UI.BOLD), 6);

        UI.add(body, examCard(p), 16);

        // Daily goal
        LinearLayout goal = card("रोज़ का लक्ष्य", "हर दिन इतने प्रश्न पूरे करने पर स्ट्रीक बढ़ती है।");
        LinearLayout stepper = UI.row(this);
        stepper.setGravity(Gravity.CENTER_VERTICAL);
        final TextView value = UI.text(this, Plan.clampGoal(p.goal) + " प्रश्न", 22, UI.INK, UI.BOLD);
        value.setGravity(Gravity.CENTER);
        final TextView goalHint = UI.lines(UI.text(this, goalHintText(Plan.clampGoal(p.goal), p), 12, UI.MUTED, UI.REG), 1.3f);
        stepper.addView(step("−", -10, value, goalHint), new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 48)));
        stepper.addView(value, UI.lpW(1));
        stepper.addView(step("+", 10, value, goalHint), new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 48)));
        UI.add(goal, stepper, 12);
        UI.add(goal, goalHint, 8);
        UI.add(body, goal, 16);

        // Look
        LinearLayout look = card("रूप और रंग", "गहरा रूप रात में आँखों पर कम ज़ोर डालता है। रंग बदलने पर पूरा ऐप उसी रंग में ढल जाता है।");
        LinearLayout modes = ThemeChoice.modes(this, new Runnable() {
            @Override
            public void run() {
                render();
            }
        });
        UI.add(look, modes, 12);
        UI.add(look, UI.text(this, "रंग", 14, UI.INK2, UI.SEMI), 16);
        UI.add(look, ThemeChoice.swatches(this), 8);
        UI.add(body, look, 16);

        // Reminder
        LinearLayout rem = card("रोज़ याद दिलाएँ", "दिन में 4 बार तक। लक्ष्य पूरा हो चुका हो तो बाकी सूचनाएँ नहीं आतीं।");
        LinearLayout row = UI.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UI.text(this, "सूचना चालू", 15, UI.INK, UI.SEMI), UI.lpW(1));
        final Switch sw = new Switch(this);
        sw.setChecked(p.remind);
        sw.setContentDescription("रोज़ की सूचना");
        row.addView(sw);
        UI.add(rem, row, 12);
        final LinearLayout times = UI.col(this);
        paintTimes(times, p);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                p.remind = on;
                changed();
                paintBlocked();
                paintTimes(times, p);
            }
        });
        UI.add(rem, times, 4);
        blocked = UI.lines(UI.text(this, "", 13, UI.WRONG_INK, UI.SEMI), 1.3f);
        blocked.setBackground(UI.press(this, UI.rr(this, UI.WRONG_BG, 10), 10));
        UI.pad(blocked, 12, 8, 12, 8);
        blocked.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                try {
                    startActivity(i);
                } catch (android.content.ActivityNotFoundException e) {
                    // no settings screen to open
                }
            }
        });
        UI.add(rem, blocked, 10);
        UI.add(body, rem, 12);

        // Report
        LinearLayout report = card("प्रगति रिपोर्ट भेजें", "पूरी प्रगति की एक फ़ाइल बनती है: रोज़ का काम, विषय और टॉपिक वार सटीकता, मॉक, ग़लत प्रश्न। इसे WhatsApp या ईमेल से भेज सकते हैं।");
        TextView share = UI.outlineButton(this, "रिपोर्ट बनाकर भेजें", UI.INDIGO);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareReport();
            }
        });
        UI.add(report, share, 12);
        UI.add(body, report, 12);

        // Guides
        LinearLayout tips = card("गाइड", "हर स्क्रीन पहली बार खुलने पर उसके मुख्य बटन दिखाकर बताती है कि वे क्या करते हैं।");
        TextView again = UI.outlineButton(this, "सभी गाइड फिर दिखाएँ", UI.INDIGO);
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Guide.showAllAgain(SettingsActivity.this);
                android.widget.Toast.makeText(SettingsActivity.this, "हर स्क्रीन पर गाइड फिर दिखेगी", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        UI.add(tips, again, 12);
        UI.add(body, tips, 12);

        // Reset
        LinearLayout reset = card("प्रगति रीसेट", "सभी उत्तर, रिवीजन, मॉक और स्ट्रीक मिट जाएँगे। परीक्षा की तारीख़, लक्ष्य और सूचना की सेटिंग बनी रहेगी।");
        TextView btn = UI.outlineButton(this, "प्रगति रीसेट करें", UI.WRONG_INK);
        btn.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, UI.dk(0xFFE3B3A4), 1.5f), 14));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmReset();
            }
        });
        UI.add(reset, btn, 12);
        UI.add(body, reset, 12);
        paintBlocked();
    }

    /** The exam date, which the countdown, phases and mock plan are worked out from. */
    private View examCard(final Progress p) {
        LinearLayout card = card("परीक्षा की तारीख़", p.examDateSet
                ? "उलटी गिनती, चरण और मॉक की तारीख़ें इसी से बनती हैं।"
                : "यह संभावित तारीख़ है (2026 की परीक्षा 20 मई को थी)। आधिकारिक सूचना आने पर यहाँ बदलें, पूरा प्लान अपने-आप बदल जाएगा।");
        TextView date = UI.outlineButton(this, UI.fullDate(p.examDate) + (p.examDateSet ? "" : " · संभावित"), UI.INDIGO);
        date.setContentDescription("परीक्षा की तारीख़ बदलें");
        date.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                pickExamDate(p);
            }
        });
        UI.add(card, date, 12);
        return card;
    }

    private void pickExamDate(final Progress p) {
        DatePickerDialog dialog = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(final DatePicker view, final int year, final int month, final int day) {
                p.examDate = LocalDate.of(year, month + 1, day);
                p.examDateSet = true;
                Store.save(SettingsActivity.this);
                render();
            }
        }, p.examDate.getYear(), p.examDate.getMonthValue() - 1, p.examDate.getDayOfMonth());
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private LinearLayout card(String title, String note) {
        LinearLayout c = UI.card(this, 18);
        UI.pad(c, 16, 14, 16, 14);
        c.addView(UI.text(this, title, 17, UI.INK, UI.BOLD));
        c.addView(UI.lines(UI.text(this, note, 13, UI.MUTED, UI.REG), 1.3f));
        return c;
    }

    private String goalHintText(int goal, Progress p) {
        int days = Math.max(1, p.plan().daysLeft(LocalDate.now(p.zone)));
        int total = goal * days;
        String pace = !p.goalCustom
                ? "अपने-आप तय: बचे हुए सभी प्रश्न परीक्षा से 10 दिन पहले तक पूरे हो जाएँ।"
                : days + " दिन × " + goal + " = " + String.format(java.util.Locale.US, "%,d", total) + " प्रश्न।";
        return pace + " रिवीजन कार्ड भी इसी लक्ष्य में गिने जाते हैं।";
    }

    private TextView step(String label, final int delta, final TextView value, final TextView goalHint) {
        TextView b = UI.text(this, label, 22, UI.INK, UI.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
        b.setContentDescription(delta > 0 ? "लक्ष्य बढ़ाएँ" : "लक्ष्य घटाएँ");
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Progress p = progress();
                p.goalCustom = true;
                p.goal = Plan.clampGoal(Plan.clampGoal(p.goal) + delta);
                value.setText(p.goal + " प्रश्न");
                goalHint.setText(goalHintText(p.goal, p));
                Store.save(SettingsActivity.this);
            }
        });
        return b;
    }

    /** One row per reminder time (tap to change, × to remove), then "+ समय जोड़ें" while fewer than four. */
    private void paintTimes(final LinearLayout box, final Progress p) {
        box.removeAllViews();
        for (int k = 0; k < p.remindAt.length; k++) {
            final int index = k;
            LinearLayout row = UI.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView time = UI.text(this, Reminder.label(p.remindAt[k]), 15, UI.INDIGO, UI.BOLD);
            time.setGravity(Gravity.CENTER_VERTICAL);
            time.setMinHeight(UI.dp(this, 44));
            time.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
            UI.pad(time, 14, 0, 14, 0);
            time.setContentDescription("सूचना का समय " + Reminder.label(p.remindAt[k]) + ", बदलने के लिए टैप करें");
            time.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickTime(box, p, index, p.remindAt[index]);
                }
            });
            row.addView(time, UI.lpW(1));
            if (p.remindAt.length > 1) {
                ImageView remove = new ImageView(this);
                remove.setImageResource(R.drawable.ic_close);
                remove.setColorFilter(UI.MUTED);
                remove.setScaleType(ImageView.ScaleType.CENTER);
                remove.setContentDescription(Reminder.label(p.remindAt[k]) + " की सूचना हटाएँ");
                remove.setBackground(UI.press(this, null, 12));
                remove.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int[] left = new int[p.remindAt.length - 1];
                        for (int i = 0, j = 0; i < p.remindAt.length; i++) if (i != index) left[j++] = p.remindAt[i];
                        p.remindAt = Progress.cleanTimes(left);
                        changed();
                        paintTimes(box, p);
                    }
                });
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44));
                rl.leftMargin = UI.dp(this, 6);
                row.addView(remove, rl);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = UI.dp(this, 8);
            box.addView(row, lp);
        }
        if (p.remindAt.length < Progress.MAX_REMINDERS) {
            TextView add = UI.text(this, "+ समय जोड़ें", 15, UI.INDIGO, UI.SEMI);
            add.setGravity(Gravity.CENTER_VERTICAL);
            add.setMinHeight(UI.dp(this, 44));
            UI.pad(add, 14, 0, 14, 0);
            add.setBackground(UI.press(this, null, 12));
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickTime(box, p, -1, 12 * 60);
                }
            });
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
            al.topMargin = UI.dp(this, 4);
            box.addView(add, al);
        }
        box.setAlpha(p.remind ? 1f : .45f);
        setEnabledDeep(box, p.remind);
    }

    /** Changes reminder time {@code index}, or adds one when index is -1. */
    private void pickTime(final LinearLayout box, final Progress p, final int index, int start) {
        new TimePickerDialog(SettingsActivity.this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int h, int m) {
                int[] next = index < 0 ? java.util.Arrays.copyOf(p.remindAt, p.remindAt.length + 1) : p.remindAt.clone();
                next[index < 0 ? next.length - 1 : index] = h * 60 + m;
                p.remindAt = Progress.cleanTimes(next);
                changed();
                paintTimes(box, p);
            }
        }, start / 60, start % 60, false).show();
    }

    private static void setEnabledDeep(View v, boolean on) {
        v.setEnabled(on);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) setEnabledDeep(g.getChildAt(i), on);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        paintBlocked();
    }

    /** Shows the warning while the reminder is on but the phone blocks this app's notifications. */
    private void paintBlocked() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        String note = Reminder.blockedNote(progress().remind, nm == null || nm.areNotificationsEnabled());
        blocked.setText(note == null ? "" : note);
        blocked.setVisibility(note == null ? View.GONE : View.VISIBLE);
    }

    private void changed() {
        Store.save(this);
        Reminder.schedule(this);
        Progress p = progress();
        if (!p.remind) {
            Toast.makeText(this, "रोज़ की यादें बंद की गईं", Toast.LENGTH_SHORT).show();
            return;
        }
        long now = System.currentTimeMillis();
        long next = Reminder.nextTrigger(p.remindAt, now, p.zone);
        java.time.ZonedDateTime t = java.time.Instant.ofEpochMilli(next).atZone(p.zone);
        boolean today = t.toLocalDate().equals(LocalDate.now(p.zone));
        String when = (today ? "आज " : "कल ") + Reminder.label(t.getHour() * 60 + t.getMinute());
        Toast.makeText(this, "अगली याद: " + when, Toast.LENGTH_SHORT).show();
    }

    /** Builds the report off the main thread, then opens the share sheet with the file. */
    private void shareReport() {
        final android.content.Context app = getApplicationContext();
        final Progress p = progress();
        final String data = com.bstcabhyas.store.ProgressCodec.encode(p);
        Toast.makeText(this, "रिपोर्ट बन रही है…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Work on a copy so practice going on meanwhile cannot change it mid-report.
                    Progress copy = com.bstcabhyas.store.ProgressCodec.decode(data);
                    copy.zone = p.zone;
                    com.bstcabhyas.data.Bank bank = com.bstcabhyas.data.BankStore.get(app);
                    long now = System.currentTimeMillis();
                    String text = com.bstcabhyas.exam.Report.build(bank, copy, com.bstcabhyas.data.NotesIndex.get(app), now);
                    final String brief = com.bstcabhyas.exam.Report.brief(bank, copy, now);
                    final String name = com.bstcabhyas.exam.Report.fileName(copy, now);
                    final android.net.Uri uri = com.bstcabhyas.store.ReportProvider.write(app, name, text);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Intent send = new Intent(Intent.ACTION_SEND);
                            send.setType("text/plain");
                            send.putExtra(Intent.EXTRA_STREAM, uri);
                            send.putExtra(Intent.EXTRA_SUBJECT, name);
                            send.putExtra(Intent.EXTRA_TEXT, brief);
                            send.setClipData(android.content.ClipData.newRawUri(name, uri));
                            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(send, "रिपोर्ट भेजें"));
                        }
                    });
                } catch (final Exception e) {
                    android.util.Log.w("BstcReport", "report failed", e);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(SettingsActivity.this, "रिपोर्ट नहीं बन पाई", Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void confirmReset() {
        AlertDialog dialog = new AlertDialog.Builder(this, UI.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("सारी प्रगति मिटाएँ?")
                .setMessage("यह वापस नहीं होगा। सभी उत्तर, रिवीजन कार्ड, मॉक और स्ट्रीक हट जाएँगे।")
                .setNegativeButton("रहने दें", null)
                .setPositiveButton("हाँ, मिटाएँ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Store.reset(SettingsActivity.this);
                        Reminder.schedule(SettingsActivity.this);
                        Toast.makeText(SettingsActivity.this, "प्रगति रीसेट हो गई", Toast.LENGTH_SHORT).show();
                        render();
                    }
                })
                .show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(UI.WRONG);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(UI.INDIGO);
    }
}

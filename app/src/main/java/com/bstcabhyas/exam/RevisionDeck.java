package com.bstcabhyas.exam;

import com.bstcabhyas.data.Bank;
import com.bstcabhyas.data.Format;
import com.bstcabhyas.data.Question;
import com.bstcabhyas.sched.Ladder;
import com.bstcabhyas.store.Progress;
import java.util.ArrayList;
import java.util.List;

/**
 * Today's Revision board deck: the flashcards that are due, then new ones up to {@link #DAILY_NEW} a day (about
 * 1,450 cards at 15 a day are all seen in some 100 days).
 */
public final class RevisionDeck {
    private RevisionDeck() {}

    public static final int DAILY_NEW = 15;

    public static List<Question> today(Bank bank, Progress p, long now) {
        List<Question> out = new ArrayList<>();
        for (String id : p.dueRevision(now)) {
            Question q = bank.byId(id);
            if (q != null && q.format == Format.SHORT_ANSWER) out.add(q);
        }
        int allowance = Math.max(0, DAILY_NEW - p.today(now).newCards);
        for (Question q : bank.cards()) {
            if (allowance == 0) break;
            if (p.revision.containsKey(q.id)) continue;
            out.add(q);
            allowance--;
        }
        return out;
    }

    /** Up to {@code count} unseen flashcards for learners who want extra cards after today's deck. */
    public static List<Question> extraNew(Bank bank, Progress p, int count) {
        List<Question> out = new ArrayList<>();
        for (Question q : bank.cards()) {
            if (out.size() >= count) break;
            if (!p.revision.containsKey(q.id)) out.add(q);
        }
        return out;
    }

    /** Wrong-answered MCQs whose ladder step is due today; they are practised in Practice's WRONG_ONLY mode. */
    public static int wrongMcqsDue(Bank bank, Progress p, long now) {
        long today = p.epochDay(now);
        int n = 0;
        for (java.util.Map.Entry<String, Ladder.Card> e : p.revision.entrySet()) {
            Question q = bank.byId(e.getKey());
            if (q != null && q.hasOptions() && e.getValue().isDue(today)) n++;
        }
        return n;
    }
}

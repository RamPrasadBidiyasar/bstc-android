package com.bstcabhyas.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reads bank.tsv as written by tools/pack_bank.py, which lists the fields of a line in order.
 */
public final class BankParser {
    private BankParser() {}

    private static final char US = '\u001f', RS = '\u001e';
    private static final int FIELDS = 17;

    public static List<Question> parse(Reader in) throws IOException {
        BufferedReader r = new BufferedReader(in, 1 << 16);
        List<Question> out = new ArrayList<>(9000);
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty()) continue;
            String[] fields = line.split("\t", -1);
            if (fields.length == FIELDS) {
                out.add(question(fields));
            }
        }
        return out;
    }

    private static Question question(final String[] f) {
        return new Question.Builder(f[0], f[1], f[4], text(f[5]))
                .paper(toInt(f[2]), toInt(f[3]))
                .format(Format.of(f[6]))
                .asks(text(f[7]), f[8])
                .statements(list(f[9]))
                .table(table(f[10]))
                .options(list(f[11]), list(f[12]), toInt(f[13]))
                .answerText(text(f[14]))
                .explanation(text(f[15]))
                .pyq("1".equals(f[16]))
                .build();
    }

    private static int toInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static String text(String s) {
        return s.replace("\\n", "\n").replace('\u001d', '\t');
    }

    private static List<String> split(String s, char sep) {
        if (s.isEmpty()) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= s.length(); i++) {
            if (i == s.length() || s.charAt(i) == sep) {
                out.add(s.substring(start, i));
                start = i + 1;
            }
        }
        return out;
    }

    private static List<String> list(String s) {
        List<String> parts = split(s, US);
        List<String> out = new ArrayList<>(parts.size());
        for (String p : parts) out.add(text(p));
        return Collections.unmodifiableList(out);
    }

    private static List<List<String>> table(String s) {
        List<List<String>> rows = new ArrayList<>();
        for (String row : split(s, RS)) rows.add(list(row));
        return Collections.unmodifiableList(rows);
    }
}

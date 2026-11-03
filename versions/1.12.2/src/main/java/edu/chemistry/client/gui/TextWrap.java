package edu.chemistry.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.FontRenderer;

/**
 * Splits text into lines at line breaks and wherever a line gets too wide (at the last space, or mid-word when a word
 * is wider than a line). The chalkboard's editor and the chalkboard itself use the same rule, so the writing breaks in
 * the same places in both.
 */
public final class TextWrap {
    /** one line of the text: [start, end) in the whole text */
    public static final class Line {
        public final int start;
        public final int end;

        Line(int start, int end) {
            this.start = start;
            this.end = end;
        }
    }

    public static List<Line> lines(FontRenderer font, String text, int width) {
        List<Line> out = new ArrayList<>();
        int start = 0;
        while (true) {
            int nl = text.indexOf('\n', start);
            int paraEnd = nl < 0 ? text.length() : nl;
            int s = start;
            if (s == paraEnd) out.add(new Line(s, s));
            while (s < paraEnd) {
                int e = s;
                int lastSpace = -1;
                while (e < paraEnd && font.getStringWidth(text.substring(s, e + 1)) <= width) {
                    if (text.charAt(e) == ' ') lastSpace = e;
                    e++;
                }
                if (e < paraEnd && lastSpace > s) e = lastSpace + 1;
                if (e == s) e = s + 1;
                out.add(new Line(s, e));
                s = e;
            }
            if (nl < 0) break;
            start = nl + 1;
        }
        return out;
    }

    public static List<String> strings(FontRenderer font, String text, int width) {
        List<String> out = new ArrayList<>();
        for (Line l : lines(font, text, width)) out.add(text.substring(l.start, l.end).replaceAll(" +$", ""));
        return out;
    }

    private TextWrap() {
    }
}

package edu.chemistry.client.gui;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;

/** A multi-line text box with its own text colour, shadow and background (Minecraft 1.12 only has single-line ones). */
public class MultiLineTextBox {
    private final FontRenderer font;
    public int x;
    public int y;
    public final int width;
    public final int height;
    private final int textColor;
    private final boolean shadow;
    private final boolean background;
    private String placeholder = "";
    private String text = "";
    private int cursor;
    private int maxLength = 1000;
    private boolean focused;
    private int ticks;
    /** a new text is only taken if this says it may be (the chalkboard keeps to its lines) */
    private Predicate<String> accept = s -> true;
    private int scroll;

    public MultiLineTextBox(FontRenderer font, int x, int y, int width, int height, int textColor, boolean shadow, boolean background) {
        this.font = font;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.textColor = textColor;
        this.shadow = shadow;
        this.background = background;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public void setMaxLength(int max) {
        this.maxLength = max;
    }

    public void setAccept(Predicate<String> accept) {
        this.accept = accept;
    }

    public String getText() {
        return this.text;
    }

    public void setText(String text) {
        this.text = text;
        this.cursor = text.length();
    }

    public boolean isFocused() {
        return this.focused;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    private int inner() {
        return this.width - 8;
    }

    private List<TextWrap.Line> lines() {
        return TextWrap.lines(this.font, this.text, this.inner());
    }

    public void tick() {
        this.ticks++;
    }

    private void insert(String s) {
        String filtered = ChatAllowedCharacters.filterAllowedCharacters(s.replace("\r", "")).replace("\t", " ");
        if (s.contains("\n")) {
            StringBuilder sb = new StringBuilder();
            for (String part : s.replace("\r", "").split("\n", -1)) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(ChatAllowedCharacters.filterAllowedCharacters(part));
            }
            filtered = sb.toString();
        }
        String next = this.text.substring(0, this.cursor) + filtered + this.text.substring(this.cursor);
        if (next.length() > this.maxLength || !this.accept.test(next)) return;
        this.text = next;
        this.cursor += filtered.length();
    }

    private int lineOf(List<TextWrap.Line> lines, int pos) {
        for (int i = 0; i < lines.size(); i++) {
            TextWrap.Line l = lines.get(i);
            boolean last = i == lines.size() - 1;
            if (pos >= l.start && (pos < l.end || last || pos == l.end && (l.end >= this.text.length() || this.text.charAt(l.end) == '\n'))) return i;
        }
        return Math.max(0, lines.size() - 1);
    }

    private int posAt(TextWrap.Line line, int px) {
        int best = line.start;
        for (int i = line.start; i <= line.end; i++) {
            if (this.font.getStringWidth(this.text.substring(line.start, i)) <= px) best = i;
        }
        return best;
    }

    /** @return true if the key was used */
    public boolean keyTyped(char c, int key) {
        if (!this.focused) return false;
        if (GuiScreen.isKeyComboCtrlV(key)) {
            this.insert(GuiScreen.getClipboardString());
            return true;
        }
        if (GuiScreen.isKeyComboCtrlA(key)) {
            this.cursor = this.text.length();
            return true;
        }
        List<TextWrap.Line> lines = this.lines();
        switch (key) {
            case Keyboard.KEY_BACK:
                if (this.cursor > 0) {
                    String next = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
                    if (this.accept.test(next)) {
                        this.text = next;
                        this.cursor--;
                    }
                }
                return true;
            case Keyboard.KEY_DELETE:
                if (this.cursor < this.text.length()) {
                    String next = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
                    if (this.accept.test(next)) this.text = next;
                }
                return true;
            case Keyboard.KEY_LEFT:
                this.cursor = Math.max(0, this.cursor - 1);
                return true;
            case Keyboard.KEY_RIGHT:
                this.cursor = Math.min(this.text.length(), this.cursor + 1);
                return true;
            case Keyboard.KEY_UP:
            case Keyboard.KEY_DOWN: {
                int li = this.lineOf(lines, this.cursor);
                int target = li + (key == Keyboard.KEY_UP ? -1 : 1);
                if (target >= 0 && target < lines.size()) {
                    TextWrap.Line cur = lines.get(li);
                    int px = this.font.getStringWidth(this.text.substring(cur.start, this.cursor));
                    this.cursor = this.posAt(lines.get(target), px);
                }
                return true;
            }
            case Keyboard.KEY_HOME:
                this.cursor = lines.isEmpty() ? 0 : lines.get(this.lineOf(lines, this.cursor)).start;
                return true;
            case Keyboard.KEY_END:
                if (!lines.isEmpty()) {
                    TextWrap.Line l = lines.get(this.lineOf(lines, this.cursor));
                    this.cursor = l.end > l.start && l.end <= this.text.length() && l.end > 0 && l.end < this.text.length()
                        && this.text.charAt(l.end - 1) == ' ' ? l.end - 1 : l.end;
                }
                return true;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER:
                this.insert("\n");
                return true;
            default:
                if (ChatAllowedCharacters.isAllowedCharacter(c)) {
                    this.insert(Character.toString(c));
                    return true;
                }
                return false;
        }
    }

    public boolean mouseClicked(int mx, int my, int button) {
        boolean inside = GuiUtil.in(mx, my, this.x, this.y, this.width, this.height);
        this.focused = inside;
        if (inside && button == 0) {
            List<TextWrap.Line> lines = this.lines();
            int li = (my - this.y - 4) / this.font.FONT_HEIGHT + this.scroll;
            if (!lines.isEmpty()) {
                li = Math.max(0, Math.min(lines.size() - 1, li));
                this.cursor = this.posAt(lines.get(li), mx - this.x - 4);
            }
        }
        return inside;
    }

    public void draw() {
        if (this.background) {
            GuiUtil.fill(this.x, this.y, this.x + this.width, this.y + this.height, this.focused ? 0xFFFFFFFF : 0xFFA0A0A0);
            GuiUtil.fill(this.x + 1, this.y + 1, this.x + this.width - 1, this.y + this.height - 1, 0xFF000000);
        }
        int left = this.x + 4;
        int top = this.y + 4;
        int lh = this.font.FONT_HEIGHT;
        int visible = Math.max(1, (this.height - 8) / lh);
        if (this.text.isEmpty() && !this.focused) {
            int py = top;
            for (String s : this.font.listFormattedStringToWidth(this.placeholder, this.inner())) {
                this.font.drawString(s, left, py, this.background ? 0xCCE0E0E0 : (((this.textColor >>> 24) / 2) << 24) | (this.textColor & 0xFFFFFF));
                py += lh;
            }
            return;
        }
        List<TextWrap.Line> lines = this.lines();
        int cl = this.lineOf(lines, this.cursor);
        if (cl < this.scroll) this.scroll = cl;
        if (cl >= this.scroll + visible) this.scroll = cl - visible + 1;
        boolean blink = this.focused && this.ticks / 6 % 2 == 0;
        for (int i = this.scroll; i < lines.size() && i < this.scroll + visible; i++) {
            TextWrap.Line l = lines.get(i);
            int ly = top + (i - this.scroll) * lh;
            this.font.drawString(this.text.substring(l.start, l.end), left, ly, this.textColor, this.shadow);
            if (blink && i == cl) {
                int cx = left + this.font.getStringWidth(this.text.substring(l.start, Math.min(this.cursor, l.end)));
                if (this.cursor >= this.text.length()) this.font.drawString("_", cx, ly, this.textColor, this.shadow);
                else GuiUtil.fill(cx, ly - 1, cx + 1, ly + lh, this.textColor | 0xFF000000);
            }
        }
    }

    /** how many lines this text takes, wrapped the way the box wraps it */
    public int lineCount(String s) {
        return TextWrap.lines(this.font, s, this.inner()).size();
    }
}

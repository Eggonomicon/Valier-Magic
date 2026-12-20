package com.valier.magic.fae.client.nei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import com.valier.magic.client.UiTheme;

import codechicken.lib.gui.GuiDraw;

/**
 * A fairy page's text, laid out once when its row is made (never per frame): paragraphs word-wrapped to the page, short
 * "label value" cells packed side by side where they fit, centred lines where the page wants them. Colours are roles
 * read when drawn, so a theme switch shows at once. What doesn't fit the lines it has is cut with "..." and shown whole
 * as a tooltip over the text ({@link FaeNeiPage#handleTooltip}).
 */
final class FaeText {

    /** Colour roles; a role of 0 or more is a species colour, drawn as {@link UiTheme#ink}. */
    static final int TEXT = -1, DIM = -2, VALUE = -3;
    /** Pixels between two cells on a line. */
    static final int GAP = 8;
    /** The tooltip's width when the text was cut. */
    static final int TIP_WIDTH = 240;

    static final class Piece {

        String s;
        int x;
        final int line, role;

        Piece(String s, int x, int line, int role) {
            this.s = s;
            this.x = x;
            this.line = line;
            this.role = role;
        }
    }

    final int x0, y0, width, lineH, maxLines, indent;
    final boolean center;
    final List<Piece> pieces = new ArrayList<>();
    /** Each paragraph and cell whole, for the tooltip. */
    private final List<String> whole = new ArrayList<>();
    /** The tooltip (the whole text, wrapped), when the text was cut; else empty. */
    List<String> tip = Collections.emptyList();
    boolean clipped;
    private final int space;
    private int line = -1, x, lineX;
    private StringBuilder run;
    private int runX, runLine, runRole;

    /**
     * Text from (x0, y0), {@code width} wide, {@code maxLines} lines of {@code lineH}; a wrapped paragraph's later
     * lines start {@code indent} in.
     */
    FaeText(int x0, int y0, int width, int lineH, int maxLines, int indent, boolean center) {
        this.x0 = x0;
        this.y0 = y0;
        this.width = width;
        this.lineH = lineH;
        this.maxLines = maxLines;
        this.indent = indent;
        this.center = center;
        this.space = w(" ");
    }

    static int w(String s) {
        return GuiDraw.getStringWidth(s);
    }

    private void newLine(int startX) {
        flush();
        line++;
        lineX = x = startX;
    }

    /** A paragraph on a new line: its label (dim; may be empty), then its value in {@code role}, word-wrapped. */
    FaeText para(String label, String value, int role) {
        newLine(x0);
        whole.add(label.isEmpty() ? value : label + " " + value);
        if (!label.isEmpty()) for (String wd : label.split(" ")) word(wd, DIM);
        for (String wd : value.split(" ")) word(wd, role);
        flush();
        return this;
    }

    /**
     * Cells {label, value}, packed first-fit: each line takes the next cell left, then any later one that still fits
     * beside it. A cell wider than the page wraps as a paragraph.
     */
    FaeText cells(List<String[]> cells) {
        int n = cells.size();
        int[] cw = new int[n];
        for (int i = 0; i < n; i++) cw[i] = w(cells.get(i)[0]) + space + w(cells.get(i)[1]);
        boolean[] used = new boolean[n];
        for (int i = 0; i < n; i++) {
            if (used[i]) continue;
            used[i] = true;
            String[] c = cells.get(i);
            if (cw[i] > width) {
                para(c[0], c[1], TEXT);
                continue;
            }
            newLine(x0);
            cell(c, x0);
            int cx = x0 + cw[i];
            for (int j = i + 1; j < n; j++) {
                if (used[j] || cx + GAP + cw[j] > x0 + width) continue;
                used[j] = true;
                cell(cells.get(j), cx + GAP);
                cx += GAP + cw[j];
            }
        }
        return this;
    }

    private void cell(String[] c, int at) {
        flush();
        whole.add(c[0] + " " + c[1]);
        int lw = w(c[0]);
        pieces.add(new Piece(c[0], at, line, DIM));
        pieces.add(new Piece(c[1], at + lw + space, line, TEXT));
        x = at + lw + space + w(c[1]);
    }

    private void word(String wd, int role) {
        if (wd.isEmpty()) return;
        int ww = w(wd);
        boolean start = x == lineX;
        int sp = start ? 0 : space;
        if (!start && x + sp + ww > x0 + width) {
            newLine(x0 + indent);
            sp = 0;
        }
        if (run != null && runRole == role && runLine == line) {
            if (sp > 0) run.append(' ');
            run.append(wd);
        } else {
            flush();
            run = new StringBuilder(wd);
            runX = x + sp;
            runRole = role;
            runLine = line;
        }
        x += sp + ww;
    }

    private void flush() {
        if (run == null) return;
        pieces.add(new Piece(run.toString(), runX, runLine, runRole));
        run = null;
    }

    /** Ends the layout: cuts what doesn't fit (with "..."), centres the lines if asked, makes the tooltip. */
    FaeText done() {
        flush();
        int last = maxLines - 1;
        boolean cut = false;
        for (Iterator<Piece> it = pieces.iterator(); it.hasNext();) if (it.next().line > last) {
            it.remove();
            cut = true;
        }
        if (cut) {
            clipped = true;
            ellipsis(last);
            List<String> t = new ArrayList<>();
            for (String s : whole)
                for (Object o : GuiDraw.fontRenderer.listFormattedStringToWidth(s, TIP_WIDTH)) t.add(String.valueOf(o));
            tip = Collections.unmodifiableList(t);
        }
        if (center) for (int l = 0; l <= Math.min(line, last); l++) centre(l);
        return this;
    }

    private void ellipsis(int last) {
        String dots = "...";
        Piece end = null;
        for (Piece p : pieces) if (p.line == last && (end == null || p.x > end.x)) end = p;
        if (end == null) {
            pieces.add(new Piece(dots, x0, last, DIM));
            return;
        }
        String s = end.s;
        while (s.length() > 1 && end.x + w(s + dots) > x0 + width) s = s.substring(0, s.length() - 1);
        end.s = s + dots;
    }

    private void centre(int l) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (Piece p : pieces) if (p.line == l) {
            min = Math.min(min, p.x);
            max = Math.max(max, p.x + w(p.s));
        }
        if (min > max) return;
        int shift = x0 + (width - (max - min)) / 2 - min;
        for (Piece p : pieces) if (p.line == l) p.x += shift;
    }

    /** Whether (mx, my), relative to the recipe, is over the text. */
    boolean contains(int mx, int my) {
        return mx >= x0 && mx < x0 + width && my >= y0 && my < y0 + maxLines * lineH;
    }

    void draw() {
        for (Piece p : pieces) GuiDraw.drawString(p.s, p.x, y0 + p.line * lineH, colour(p.role), false);
    }

    static int colour(int role) {
        return switch (role) {
            case TEXT -> UiTheme.text;
            case DIM -> UiTheme.dim;
            case VALUE -> UiTheme.value;
            default -> UiTheme.ink(role);
        };
    }
}

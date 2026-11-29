package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.util.StatCollector;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;

/**
 * Links in the codex's text, like the hyperlinked words of an old grimoire:
 * <ul>
 * <li>{@code [[research.id]]} (shown as its title) or {@code [[research.id|the words]]} anywhere in a lang text;</li>
 * <li>and on their own: another research's title named in the text (a leading "The " may be left out), the first time
 * in each entry. Titles shorter than five letters are left alone.</li>
 * </ul>
 */
final class Links {

    private Links() {}

    /** A run of text and the research it links to (null for plain text). */
    static final class Segment {

        final String text;
        final Research link;

        Segment(String text, Research link) {
            this.text = text;
            this.link = link;
        }
    }

    private static final Pattern EXPLICIT = Pattern.compile("\\[\\[([a-z0-9_.]+)(?:\\|([^\\]]+))?\\]\\]");

    /** Phrases to link, longest first (built once per language, as titles are translated). */
    private static List<Map.Entry<String, Research>> phrases;
    private static String phrasesLang;
    private static int phrasesCount;

    static List<Map.Entry<String, Research>> phrases() {
        String lang = net.minecraft.client.Minecraft.getMinecraft()
            .getLanguageManager()
            .getCurrentLanguage()
            .getLanguageCode();
        java.util.Collection<Research> all = Codex.all();
        if (phrases != null && lang.equals(phrasesLang) && all.size() == phrasesCount) return phrases;
        Map<String, Research> map = new LinkedHashMap<>();
        for (Research r : all) {
            String t = StatCollector.translateToLocal(r.titleKey)
                .trim();
            if (t.isEmpty() || t.equals(r.titleKey)) continue;
            add(map, t, r);
            if (t.startsWith("The ")) add(map, t.substring(4), r);
        }
        List<Map.Entry<String, Research>> list = new ArrayList<>(map.entrySet());
        list.sort(
            Comparator.comparingInt(
                (Map.Entry<String, Research> e) -> e.getKey()
                    .length())
                .reversed());
        phrases = list;
        phrasesLang = lang;
        phrasesCount = all.size();
        return list;
    }

    private static void add(Map<String, Research> map, String phrase, Research r) {
        if (phrase.length() < 5 || map.containsKey(phrase)) return;
        map.put(phrase, r);
    }

    /**
     * A paragraph as segments: explicit links first, then titles named in the rest. {@code linked} holds research
     * already linked in this entry (and the entry itself); it grows as titles are linked.
     */
    static List<Segment> segments(String para, Set<String> linked) {
        List<Segment> out = new ArrayList<>();
        Matcher m = EXPLICIT.matcher(para);
        int at = 0;
        while (m.find()) {
            if (m.start() > at) auto(para.substring(at, m.start()), linked, out);
            Research r = Codex.get(m.group(1));
            String words = m.group(2) != null ? m.group(2)
                : r != null ? StatCollector.translateToLocal(r.titleKey) : m.group(1);
            out.add(new Segment(words, r));
            if (r != null) linked.add(r.id);
            at = m.end();
        }
        if (at < para.length()) auto(para.substring(at), linked, out);
        return out;
    }

    /** Links the first title named in {@code text} that this entry hasn't linked yet, then the rest after it. */
    private static void auto(String text, Set<String> linked, List<Segment> out) {
        while (!text.isEmpty()) {
            int best = -1;
            Map.Entry<String, Research> hit = null;
            for (Map.Entry<String, Research> e : phrases()) {
                if (linked.contains(e.getValue().id)) continue;
                int i = find(text, e.getKey());
                if (i >= 0 && (best < 0 || i < best)) {
                    best = i;
                    hit = e;
                }
            }
            if (hit == null) {
                out.add(new Segment(text, null));
                return;
            }
            if (best > 0) out.add(new Segment(text.substring(0, best), null));
            out.add(
                new Segment(
                    text.substring(
                        best,
                        best + hit.getKey()
                            .length()),
                    hit.getValue()));
            linked.add(hit.getValue().id);
            text = text.substring(
                best + hit.getKey()
                    .length());
        }
    }

    /** Where {@code phrase} first stands as whole words in {@code text}, or -1. */
    private static int find(String text, String phrase) {
        int from = 0;
        while (true) {
            int i = text.indexOf(phrase, from);
            if (i < 0) return -1;
            int end = i + phrase.length();
            boolean before = i == 0 || !Character.isLetterOrDigit(text.charAt(i - 1));
            boolean after = end >= text.length() || !Character.isLetterOrDigit(text.charAt(end));
            if (before && after) return i;
            from = i + 1;
        }
    }
}

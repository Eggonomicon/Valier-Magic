package com.valier.magic.codex;

/** Practical notes appended after school registration. No new research, gates or saved data. */
public final class ValierFieldNotes {

    private ValierFieldNotes() {}

    public static void append() {
        add("fairy.bower");
        add("forge.forged_armour");
        add("confluence.athanor");
        add("forge.grand_forge");
        add("forge.late_plates");
    }

    private static void add(String id) {
        Research entry = Codex.get(id);
        if (entry == null) return;
        String key = "valiermagic.research.fieldnotes." + id;
        for (Page page : entry.pages()) {
            if (key.equals(page.key)) return;
        }
        entry.pages(Page.text(key));
    }
}

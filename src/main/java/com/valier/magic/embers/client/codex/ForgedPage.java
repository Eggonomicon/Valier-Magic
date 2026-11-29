package com.valier.magic.embers.client.codex;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.codex.Page;
import com.valier.magic.codex.client.CodexPages;
import com.valier.magic.codex.client.PageKit;
import com.valier.magic.embers.codex.EmbersCodexPages;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;

/**
 * The forged tools' Codex pages ({@link EmbersCodexPages#FORGED}), in the book's look: assembling a tool from its three
 * parts at the Dawnstone Anvil; folding a head from 85% to 110% of the GregTech tool; reinforcing a tool I to III and
 * its Eternal step. Lang: {@code valiermagic.embers.codex.forged.*}.
 */
public final class ForgedPage implements CodexPages.PageRenderer {

    private ForgedPage() {}

    public static void register() {
        CodexPages.register(EmbersCodexPages.FORGED, new ForgedPage());
    }

    static String t(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("valiermagic.embers.codex.forged." + key, args);
    }

    // the sample stacks, made once
    private ItemStack head, binding, handle, tool, mesh1, r3, eternal;
    private ItemStack[] folded;

    private void samples() {
        if (head != null) return;
        head = ToolParts.make(ToolParts.HEAD_PICKAXE, "Dawnstone");
        binding = ToolParts.make(ToolParts.BINDING, "Dawnstone");
        handle = ToolParts.make(ToolParts.HANDLE, "Wood");
        if (handle == null) handle = ToolParts.make(ToolParts.HANDLE, "Steel");
        tool = ForgedTools.assemble(head, binding, handle);
        folded = new ItemStack[5];
        for (int g = 0; g <= 4; g++) {
            ItemStack h = head == null ? null : head.copy();
            if (h != null) h.getTagCompound()
                .setInteger(ToolParts.GRADE, g);
            folded[g] = h;
        }
        mesh1 = new ItemStack(ForgedTier.reinforcingMesh, 1, 1);
        ItemStack r = tool;
        for (int l = 1; l <= 3 && r != null; l++) r = ForgedTools.withReinforcement(r, l);
        r3 = r;
        eternal = r3 == null ? null : ForgedTools.withEternal(r3);
    }

    @Override
    public void draw(PageKit kit, Page page, int x, int y, int w, int h) {
        samples();
        String mode = page.data == null ? "assemble" : page.data.getString("Mode");
        int cx = x + w / 2;
        switch (mode) {
            case "fold" -> fold(kit, x, y, w, cx);
            case "reinforce" -> reinforce(kit, x, y, w, cx);
            default -> assemble(kit, x, y, w, cx);
        }
    }

    /** Head, binding and handle on the left, the brass arrow, the tool in its halo. */
    private void assemble(PageKit kit, int x, int y, int w, int cx) {
        y = kit.title(t("assemble.title"), x, y, w) + 2;
        kit.grid(x + 6, y, 1, 3, 18);
        kit.item(head, x + 7, y + 1);
        kit.item(binding, x + 7, y + 19);
        kit.item(handle, x + 7, y + 37);
        kit.arrow(x + 32, y + 22);
        kit.halo(tool, x + w - 26, y + 27);
        y += 58;
        y += kit.text(t("assemble.text"), x, y, w, PageKit.TEXT) + 2;
        kit.text(t("assemble.note"), x, y, w, PageKit.NOTE);
    }

    /** The head folded 0 to 4 times, its share of the GregTech tool under the first, middle and last. */
    private void fold(PageKit kit, int x, int y, int w, int cx) {
        y = kit.title(t("fold.title"), x, y, w) + 2;
        int step = (w - 4) / 5;
        for (int g = 0; g <= 4; g++) kit.item(folded[g], x + 2 + g * step, y);
        String[] pct = { "85%", "100%", "110%" };
        int[] at = { 0, 2, 4 };
        for (int i = 0; i < 3; i++) {
            int ix = x + 2
                + at[i] * step
                + 8
                - kit.font()
                    .getStringWidth(pct[i]) / 2;
            kit.font()
                .drawString(pct[i], ix, y + 18, i == 2 ? PageKit.EMBER : PageKit.FAINT);
        }
        y += 30;
        y += kit.text(t("fold.text"), x, y, w, PageKit.TEXT) + 2;
        kit.text(t("fold.note"), x, y, w, PageKit.NOTE);
    }

    /** Tool + mesh at the anvil, I to III; then Eternal with starlight. */
    private void reinforce(PageKit kit, int x, int y, int w, int cx) {
        y = kit.title(t("reinforce.title"), x, y, w) + 2;
        kit.item(tool, x + 4, y);
        kit.font()
            .drawString("+", x + 23, y + 4, PageKit.FAINT);
        kit.item(mesh1, x + 30, y);
        kit.arrow(x + 50, y + 3);
        kit.item(r3, x + 74, y);
        y += 20;
        y += kit.text(t("reinforce.text"), x, y, w, PageKit.TEXT) + 2;
        kit.flourish(cx, y + 2, true);
        y += 12;
        kit.item(r3, x + 4, y);
        kit.arrow(x + 26, y + 3);
        if (eternal != null) kit.item(eternal, x + 50, y);
        kit.font()
            .drawString(t("reinforce.eternal"), x + 70, y + 4, PageKit.STARLIGHT);
        y += 20;
        kit.text(t("reinforce.eternal_text"), x, y, w, PageKit.NOTE);
    }
}

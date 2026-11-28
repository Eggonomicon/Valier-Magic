package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;

/**
 * {@code vmagic selftest sorcery.constellations}: discovering constellations, Astral's research route. Under the open
 * night sky the Looking Glass finds tonight's constellations one look at a time, then has nothing new; by day or under
 * a roof it finds nothing; a constellation not in tonight's sky stays unknown until its Star Chart is read (which is
 * used up); a discovery made before the Looking Glass research is remembered and lights up when it is learned. Each
 * constellation is a research on the codex map, all 16 around the Looking Glass.
 */
final class ConstellationTest {

    private ConstellationTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 82, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int yy = y - 1; yy < 256; yy++) w.setBlockToAir(x, yy, z);
        long time = w.getWorldTime();
        FakePlayer p = player(w, "5e1f7e57-0000-4000-8000-00000000057a", "vsorcery_stargazer", x, y, z);
        FakePlayer q = player(w, "5e1f7e57-0000-4000-8000-00000000057b", "vsorcery_stargazer2", x, y, z);
        try {
            int onMap = 0;
            for (Constellation c : Constellations.ALL) if (Codex.get(Discovery.id(c)) != null) onMap++;
            check(onMap == 16, "all 16 constellations are research on the codex map (" + onMap + ")");

            SkyTest.clearWeather(w);
            w.setWorldTime((time / 24000L) * 24000L + 18000); // midnight of this day
            Codex.force(p, "sorcery.looking_glass");
            List<Constellation> tonight = Discovery.tonight(w);
            check(Discovery.seesStars(p), "the player stands under the open night sky");
            int found = 0;
            for (int i = 0; i < 20; i++) {
                Discovery.Result r = i == 0 ? look(p) : Discovery.observe(p);
                if (r != Discovery.Result.FOUND) break;
                found++;
            }
            check(
                found == tonight.size(),
                "the Looking Glass found tonight's " + tonight.size() + " constellations, one a look (" + found + ")");
            boolean all = true;
            for (Constellation c : tonight) all &= Codex.knows(p, Discovery.id(c));
            check(all, "each is now done research");
            check(Discovery.observe(p) == Discovery.Result.NOTHING_NEW, "then it has nothing new tonight");

            Constellation away = null;
            for (Constellation c : Constellations.ALL) if (!tonight.contains(c)) away = c;
            if (away != null) {
                check(!Codex.knows(p, Discovery.id(away)), away.name + " (not in tonight's sky) is still unknown");
                ItemStack chart = ItemConstellationPaper.of(away);
                chart.stackSize = 2;
                SorceryItems.constellationPaper.onItemRightClick(chart, w, p);
                check(
                    Codex.knows(p, Discovery.id(away)) && chart.stackSize == 1,
                    "reading its Star Chart teaches it, and uses one chart up");
            }

            w.setBlock(x, y + 4, z, Blocks.stone);
            check(Discovery.observe(q) == Discovery.Result.NO_SKY, "under a roof the glass shows nothing");
            w.setBlockToAir(x, y + 4, z);
            w.setWorldTime((time / 24000L) * 24000L + 6000);
            check(Discovery.observe(q) == Discovery.Result.NO_SKY, "nor by day");

            w.setWorldTime((time / 24000L) * 24000L + 18000);
            Codex.login(q);
            check(
                Discovery.observe(q) == Discovery.Result.FOUND,
                "a player who hasn't learned the Looking Glass still sees a figure");
            Constellation first = Discovery.tonight(w)
                .get(0);
            check(
                Codex.unlocked(q, Discovery.id(first)) && !Codex.knows(q, Discovery.id(first)),
                "but it waits on the map until the Looking Glass research is learned");
            Codex.force(q, "sorcery.looking_glass");
            check(Codex.knows(q, Discovery.id(first)), "learning it lights " + first.name + " at once");
        } finally {
            w.setBlockToAir(x, y + 4, z);
            w.setWorldTime(time);
            clear(p);
            clear(q);
        }
    }

    /** One look through a real Looking Glass, held to the end. */
    static Discovery.Result look(EntityPlayer p) {
        int before = 0;
        for (Constellation c : Constellations.ALL) if (Discovery.knows(p, c)) before++;
        SorceryItems.lookingGlass.onEaten(new ItemStack(SorceryItems.lookingGlass), p.worldObj, p);
        int after = 0;
        for (Constellation c : Constellations.ALL) if (Discovery.knows(p, c)) after++;
        return after > before ? Discovery.Result.FOUND : Discovery.Result.NOTHING_NEW;
    }

    static FakePlayer player(WorldServer w, String uuid, String name, int x, int y, int z) {
        FakePlayer p = FakePlayerFactory.get(w, new GameProfile(UUID.fromString(uuid), name));
        clear(p);
        p.setPosition(x + 0.5, y, z + 0.5);
        return p;
    }

    static void clear(EntityPlayer p) {
        p.getEntityData()
            .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
}

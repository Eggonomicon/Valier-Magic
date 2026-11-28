package com.valier.magic.sorcery.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.perk.PlayerAttunement;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;

/**
 * The Astral Sigil (ZPM): right-click under the open night sky to attune yourself to a great constellation in tonight's
 * sky that you have discovered (again for the next one); sneak-right-click to see your attunement and level.
 */
public class ItemAstralSigil extends Item {

    public ItemAstralSigil() {
        setMaxStackSize(1);
        setUnlocalizedName("valiersorcery.astral_sigil");
        setTextureName("valiermagic:sorcery/astral_sigil");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        Constellation now = PlayerAttunement.of(player);
        if (player.isSneaking()) {
            player.addChatMessage(
                now == null ? new ChatComponentTranslation("valiersorcery.attune.none")
                    : new ChatComponentTranslation(
                        "valiersorcery.attune.status",
                        new ChatComponentTranslation("valiersorcery.constellation." + now.name),
                        PlayerAttunement.level(player),
                        PlayerAttunement.points(player)));
            return stack;
        }
        if (!Discovery.seesStars(player)) {
            player.addChatMessage(new ChatComponentTranslation("valiersorcery.glass.no_sky"));
            return stack;
        }
        Constellation next = next(player, now);
        if (next == null) {
            player.addChatMessage(new ChatComponentTranslation("valiersorcery.attune.no_major"));
            return stack;
        }
        PlayerAttunement.attune(player, next);
        player.addChatMessage(
            new ChatComponentTranslation(
                "valiersorcery.attune.done",
                new ChatComponentTranslation("valiersorcery.constellation." + next.name)));
        return stack;
    }

    /** The next great constellation in tonight's sky that {@code p} knows, after {@code now}. */
    static Constellation next(EntityPlayer p, Constellation now) {
        List<Constellation> tonight = Discovery.tonight(p.worldObj);
        int start = now == null ? -1 : now.index;
        for (int k = 1; k <= Constellations.ALL.size(); k++) {
            Constellation c = Constellations.ALL.get(Math.floorMod(start + k, Constellations.ALL.size()));
            if (c.kind == Constellation.Kind.MAJOR && tonight.contains(c) && Discovery.knows(p, c)) return c;
        }
        return null;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("valiersorcery.attune.hint1"));
        lines.add(StatCollector.translateToLocal("valiersorcery.attune.hint2"));
    }
}

package com.valier.magic.embers.uev;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;

import com.valier.magic.socket.ISocketHost;

/**
 * The Confluence Crown (UEV, the Embers half): a helmet that is a socket host of the highest tier (10), so with every
 * socket raised it holds as many as a host can (the config's limit, 8); its sockets take augments, runes and Sorcery's
 * gems alike. Worn while the other armour carries {@code crownSets} hybrid sets (sets of both arts, counted across the
 * chest, legs and boots), it wakes ({@link UevCrown}): blows taken are lighter and melee blows harder, both capped, for
 * {@code crownEmber} ember a second from carried jars. It sleeps again when a set breaks or the jars run dry.
 */
public class ItemConfluenceCrown extends ItemArmor implements ISocketHost {

    /** Durability factor 66 (diamond 33); protection 4 on the head (the other slots unused: a crown only). */
    public static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("VALIERMAGIC_CONFLUENCE_CROWN", 66, new int[] { 4, 9, 7, 4 }, 25);
    /** Host tier: the highest. */
    public static final int HOST_TIER = 10;

    public ItemConfluenceCrown() {
        super(MATERIAL, 0, 0);
        setUnlocalizedName("valiermagic.confluence_crown");
        setTextureName("valiermagic:embers/radiant_crown");
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "valiermagic:textures/models/armor/embers/confluence_crown_layer_1.png";
    }

    @Override
    public int hostTier(ItemStack stack) {
        return HOST_TIER;
    }

    /** Once a second (server side), on the wearer: wakes or sleeps the crown. */
    @Override
    public void onArmorTick(World w, EntityPlayer p, ItemStack stack) {
        if (w.isRemote || (p.ticksExisted + p.getEntityId()) % 20 != 0) return;
        UevCrown.update(p, stack);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.uev.crown.tip",
                UevConfig.crownSets,
                Math.round(UevConfig.crownCut * 100),
                Math.round(UevConfig.crownBoost * 100),
                Math.round(UevConfig.crownEmber)));
        lines.add(
            StatCollector.translateToLocal(
                UevCrown.isAwakeTag(s) ? "valiermagic.embers.uev.crown.awake" : "valiermagic.embers.uev.crown.asleep"));
    }
}

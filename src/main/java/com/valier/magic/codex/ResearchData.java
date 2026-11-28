package com.valier.magic.codex;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

/**
 * One player's research: what is done, and what was unlocked before its requirements were (it lights up once they
 * are). Kept in the player's persisted NBT under {@value #KEY}, so it survives death and dimension changes.
 */
public final class ResearchData {

    public static final String KEY = "ValierMagic.Research";
    public final Set<String> done = new LinkedHashSet<>();
    public final Set<String> pending = new LinkedHashSet<>();
    /** Conversions of older data already run (by id, see {@link Codex#migration}). */
    public final Set<String> migrated = new LinkedHashSet<>();

    public static ResearchData of(EntityPlayer player) {
        ResearchData d = new ResearchData();
        d.read(persisted(player).getCompoundTag(KEY));
        return d;
    }

    public void save(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        write(tag);
        persisted(player).setTag(KEY, tag);
    }

    static NBTTagCompound persisted(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10))
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    public void write(NBTTagCompound tag) {
        tag.setTag("Done", list(done));
        tag.setTag("Pending", list(pending));
        tag.setTag("Migrated", list(migrated));
    }

    public void read(NBTTagCompound tag) {
        done.clear();
        pending.clear();
        migrated.clear();
        read(tag.getTagList("Done", 8), done);
        read(tag.getTagList("Pending", 8), pending);
        read(tag.getTagList("Migrated", 8), migrated);
    }

    private static NBTTagList list(Set<String> ids) {
        NBTTagList l = new NBTTagList();
        for (String id : ids) l.appendTag(new NBTTagString(id));
        return l;
    }

    private static void read(NBTTagList l, Set<String> into) {
        for (int i = 0; i < l.tagCount(); i++) into.add(l.getStringTagAt(i));
    }
}

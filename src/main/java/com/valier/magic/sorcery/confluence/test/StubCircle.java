package com.valier.magic.sorcery.confluence.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.worldgen.Claims;
import com.valier.magic.worldgen.WorldUtil;

/**
 * Self-tests only: a Confluence Circle without the stone, for testing Sorcery's rites before Embers' framework is in
 * the jar (and to steer them exactly). Costs are always paid; results and Codex events are recorded.
 */
final class StubCircle implements ICircle {

    final WorldServer w;
    final int x, y, z;
    int ring = 5, heartTier = 13, starInlays = 8, openStarInlays = 8;
    String team = "team:none";
    UUID owner = UUID.fromString("00000000-0000-4000-8000-0000000000aa");
    ItemStack centre;
    final List<ItemStack> foci = new ArrayList<>();
    NBTTagCompound data = new NBTTagCompound();
    final List<ItemStack> outputs = new ArrayList<>();
    final List<String> events = new ArrayList<>();
    double ember, starlight;
    int quint;

    StubCircle(WorldServer w, int x, int y, int z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public World world() {
        return w;
    }

    @Override
    public int x() {
        return x;
    }

    @Override
    public int y() {
        return y;
    }

    @Override
    public int z() {
        return z;
    }

    @Override
    public int ring() {
        return ring;
    }

    @Override
    public int heartTier() {
        return heartTier;
    }

    @Override
    public double power(int riteTier) {
        return Math.max(1, Math.pow(1.6, heartTier - riteTier));
    }

    @Override
    public int reach(int base, int riteTier) {
        return (int) Math.min(64, base * power(riteTier));
    }

    @Override
    public int reach(int riteTier) {
        return reach(16 + 8 * (Math.min(ring, 5) - 1), riteTier);
    }

    @Override
    public String ownerTeam() {
        return team;
    }

    @Override
    public UUID owner() {
        return owner;
    }

    @Override
    public String ownerName() {
        return "stub";
    }

    @Override
    public int coven() {
        return 0;
    }

    @Override
    public boolean inRing(EntityPlayer p) {
        return false;
    }

    @Override
    public ItemStack centre() {
        return centre == null ? null : centre.copy();
    }

    @Override
    public List<ItemStack> foci() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : foci) out.add(s == null ? null : s.copy());
        return out;
    }

    @Override
    public List<ChunkCoordinates> plinths() {
        List<ChunkCoordinates> out = new ArrayList<>();
        for (int i = 0; i < foci.size(); i++) out.add(new ChunkCoordinates(x + 3, y, z + i));
        return out;
    }

    @Override
    public boolean skyAbove() {
        return w.canBlockSeeTheSky(x, y + 1, z);
    }

    @Override
    public int starInlays() {
        return starInlays;
    }

    @Override
    public int openStarInlays() {
        return openStarInlays;
    }

    @Override
    public NBTTagCompound riteData() {
        return data;
    }

    @Override
    public boolean drain(double ember, double starlight, int quintMb, boolean simulate) {
        if (!simulate) {
            this.ember += ember;
            this.starlight += starlight;
            this.quint += quintMb;
        }
        return true;
    }

    @Override
    public boolean canChange(int bx, int by, int bz) {
        return WorldUtil.loaded(w, bx >> 4, bz >> 4) && Claims.allowedFor(w, bx >> 4, bz >> 4, bx >> 4, bz >> 4, team);
    }

    @Override
    public EntityPlayer asOwner() {
        return FakePlayerFactory.getMinecraft(w);
    }

    @Override
    public boolean output(ItemStack result) {
        outputs.add(result.copy());
        return true;
    }

    @Override
    public Random random() {
        return w.rand;
    }

    @Override
    public void codex(String event) {
        events.add(event);
    }
}

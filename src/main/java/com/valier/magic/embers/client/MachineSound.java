package com.valier.magic.embers.client;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import com.valier.magic.embers.EmbersModule;

/**
 * A machine's looping sound (Embers Rekindled's bore, melter and mixer loops), played on the client while the machine
 * runs. It starts when the machine's state arrives saying it runs and stops itself as soon as it doesn't (or the block
 * is gone, unloaded or in another world). One loop per machine.
 */
public final class MachineSound extends MovingSound {

    private static final Map<TileEntity, MachineSound> PLAYING = new WeakHashMap<>();

    private final TileEntity te;
    private final BooleanSupplier on;

    private MachineSound(TileEntity te, String event, float volume, BooleanSupplier on) {
        super(new ResourceLocation(EmbersModule.SOUND + event));
        this.te = te;
        this.on = on;
        this.repeat = true;
        this.field_147665_h = 0; // no pause between repeats
        this.volume = volume;
        this.xPosF = te.xCoord + 0.5F;
        this.yPosF = te.yCoord + 0.5F;
        this.zPosF = te.zCoord + 0.5F;
    }

    @Override
    public void update() {
        boolean keep;
        try {
            keep = !te.isInvalid() && te.getWorldObj() == Minecraft.getMinecraft().theWorld && on.getAsBoolean();
        } catch (RuntimeException e) {
            keep = false;
        }
        if (!keep) {
            donePlaying = true;
            synchronized (PLAYING) {
                if (PLAYING.get(te) == this) PLAYING.remove(te);
            }
        }
    }

    /** Starts the machine's loop unless one already plays for it. Client thread. */
    public static void start(TileEntity te, String event, float volume, BooleanSupplier on) {
        if (te.getWorldObj() == null || !te.getWorldObj().isRemote || !on.getAsBoolean()) return;
        MachineSound s;
        synchronized (PLAYING) {
            s = PLAYING.get(te);
            if (s != null && !s.donePlaying) return;
            s = new MachineSound(te, event, volume, on);
            PLAYING.put(te, s);
        }
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(s);
    }
}

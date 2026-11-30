package com.valier.magic.confluence.automata;

import java.util.List;
import java.util.UUID;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Automaton parts (1.4): the bodies, one for each age from EV, and the folded automaton they become at the Automaton
 * Bench with a kindled automaton anima.
 * <ul>
 * <li><b>Bodies:</b> Sunsteel (EV), Astralite (IV), Dawnforged (LuV), Nova (ZPM), Eventide (UV, never breaks) and
 * Transcendent Sunsteel (UIV, never breaks). The body sets the automaton's age: health, speed, sockets and how big a
 * workplace it can keep (17 at EV and IV, 33 at LuV and ZPM, 65 from UV).</li>
 * <li><b>The anima:</b> its kind (a star aspect, set at Sorcery's Attunement Altar) is the automaton's purpose; the
 * ember salt it was kindled with shapes the body: Iron sturdier, Copper quicker, Lead steadier (no knockback), Silver
 * longer reach, Dawnstone works faster.</li>
 * <li><b>The folded automaton</b> is a socket host (one socket at EV and IV, two at LuV and ZPM, three at UV, four at
 * UIV). Escorts' sockets work for their owner while they are out; a worker works 10% faster for each filled socket.
 * Use it on a Workplace Marker to set a worker down, anywhere else to call an escort. The first player to set it down
 * owns it.</li>
 * </ul>
 */
public final class AutomatonParts {

    private AutomatonParts() {}

    /** A body: its name, alloy, circuit, age, health, walking speed and whether it never breaks. */
    public static final class Body {

        public final String name, alloy, circuit;
        public final int age;
        public final float health;
        public final double speed;
        public final boolean eternal;

        Body(String name, String alloy, String circuit, int age, float health, double speed, boolean eternal) {
            this.name = name;
            this.alloy = alloy;
            this.circuit = circuit;
            this.age = age;
            this.health = health;
            this.speed = speed;
            this.eternal = eternal;
        }
    }

    public static final Body[] BODIES = { new Body("sunsteel", "Sunsteel", "circuitData", 4, 40, 0.25, false),
        new Body("astralite", "Astralite", "circuitElite", 5, 60, 0.27, false),
        new Body("dawnforged", "DawnforgedSteel", "circuitMaster", 6, 80, 0.29, false),
        new Body("nova", "NovaAlloy", "circuitUltimate", 7, 100, 0.31, false),
        new Body("eventide", "Eventide", "circuitSuperconductor", 8, 140, 0.33, true),
        new Body("transcendent", "TranscendentSunsteel", "circuitOptical", 11, 200, 0.36, true) };

    public static final String BODY = "Body", KIND = "Kind", EMBER = "Ember", OWNER = "Owner", HEALTH = "Health",
        BUF_EMBER = "BufEmber", BUF_STAR = "BufStar";

    public static Item body, automaton;

    public static Body body(int i) {
        return BODIES[Math.max(0, Math.min(BODIES.length - 1, i))];
    }

    /** The largest workplace half-width a body of this age keeps: 8 (17 blocks), 16 (33) from LuV, 32 (65) from UV. */
    public static int workplaceRadius(int age) {
        return age >= 8 ? 32 : age >= 6 ? 16 : 8;
    }

    /** Socket host tier: one socket at EV and IV, two at LuV and ZPM, three at UV, four from UIV. */
    public static int hostTier(int age) {
        return age >= 10 ? 3 : age >= 8 ? 2 : age >= 6 ? 1 : 0;
    }

    /** A folded automaton of this body, kind (star aspect id) and form (ember aspect id), not yet owned. */
    public static ItemStack fold(int bodyIndex, String kind, String ember) {
        ItemStack s = new ItemStack(automaton);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(BODY, bodyIndex);
        t.setString(KIND, kind);
        t.setString(EMBER, ember == null ? "" : ember);
        s.setTagCompound(t);
        return s;
    }

    static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    public static int bodyIndex(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getInteger(BODY) : 0;
    }

    public static String kind(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getString(KIND) : "";
    }

    public static String ember(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getString(EMBER) : "";
    }

    public static UUID owner(ItemStack s) {
        if (s == null || !s.hasTagCompound()
            || !s.getTagCompound()
                .hasKey(OWNER))
            return null;
        try {
            return UUID.fromString(
                s.getTagCompound()
                    .getString(OWNER));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** The kind's lang name, or its star aspect's name for a kind with no name of its own. */
    public static String kindName(String kind) {
        String k = "valiermagic.automaton.kind." + kind;
        return StatCollector.canTranslate(k) ? StatCollector.translateToLocal(k)
            : StatCollector.translateToLocal("valiermagic.aspect." + kind);
    }

    /** The bodies, meta = index. */
    public static final class ItemAutomatonBody extends Item {

        private IIcon[] icons;

        ItemAutomatonBody(String name) {
            setUnlocalizedName("valiermagic." + name);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            return super.getUnlocalizedName() + "." + body(s.getItemDamage()).name;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            icons = new IIcon[BODIES.length];
            for (int i = 0; i < BODIES.length; i++)
                icons[i] = reg.registerIcon("valiermagic:confluence/automaton_body_" + BODIES[i].name);
            itemIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int meta) {
            return icons[Math.max(0, Math.min(icons.length - 1, meta))];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < BODIES.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            Body b = body(s.getItemDamage());
            lines.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.automaton.body.tip",
                    com.valier.magic.socket.SocketPower.tierName(b.age),
                    (int) b.health,
                    2 * workplaceRadius(b.age) + 1));
            if (b.eternal) lines.add(StatCollector.translateToLocal("valiermagic.automaton.eternal"));
        }
    }

    /** The folded automaton. */
    public static final class ItemAutomaton extends Item implements ISocketHost {

        private IIcon[] icons;

        ItemAutomaton(String name) {
            setUnlocalizedName("valiermagic." + name);
            setMaxStackSize(1);
        }

        @Override
        public int hostTier(ItemStack s) {
            return AutomatonParts.hostTier(body(bodyIndex(s)).age);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            icons = new IIcon[BODIES.length];
            for (int i = 0; i < BODIES.length; i++)
                icons[i] = reg.registerIcon("valiermagic:confluence/automaton_" + BODIES[i].name);
            itemIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconIndex(ItemStack s) {
            return icons[Math.max(0, Math.min(icons.length - 1, bodyIndex(s)))];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(ItemStack s, int pass) {
            return getIconIndex(s);
        }

        @Override
        public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
            float hy, float hz) {
            if (w.isRemote) return true;
            String why = Roster.deploy(s, p, w, x, y, z);
            if (why != null) p.addChatMessage(new ChatComponentTranslation(why));
            else if (--s.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            return true;
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
            if (w.isRemote) return s;
            String why = Roster.deploy(s, p, w, 0, -1, 0);
            if (why != null) {
                p.addChatMessage(new ChatComponentTranslation(why));
                return s;
            }
            s.stackSize--;
            return s.stackSize <= 0 ? null : s;
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            Body b = body(bodyIndex(s));
            String form = ember(s);
            lines.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.automaton.tip",
                    kindName(kind(s)),
                    StatCollector.translateToLocal("item.valiermagic.automaton_body." + b.name + ".name"),
                    form.isEmpty() ? "-" : StatCollector.translateToLocal("valiermagic.automaton.form." + form)));
            Aspect k = Aspect.byId(kind(s));
            IAutomatonKind kind = k == null ? null : Automata.kind(k);
            if (kind != null) lines.add(
                StatCollector.translateToLocal(
                    kind.escort() && kind.worker() ? "valiermagic.automaton.both"
                        : kind.escort() ? "valiermagic.automaton.escort" : "valiermagic.automaton.worker"));
            UUID o = owner(s);
            if (o == null) lines.add(StatCollector.translateToLocal("valiermagic.automaton.unowned"));
        }
    }
}

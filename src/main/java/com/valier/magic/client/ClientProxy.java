package com.valier.magic.client;

import com.valier.magic.CommonProxy;

/** Player's computer. Schools register their own renderers; the core only provides {@code client.model}. */
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(cpw.mods.fml.common.event.FMLPreInitializationEvent event) {
        if (com.valier.magic.client.dev.DevClient.ENABLED) com.valier.magic.client.dev.DevClient.register();
    }

    @Override
    public boolean isClient() {
        return true;
    }
}

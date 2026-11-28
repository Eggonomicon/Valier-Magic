package com.valier.magic.client;

import com.valier.magic.CommonProxy;

/** Player's computer. Schools register their own renderers; the core only provides {@code client.model}. */
public class ClientProxy extends CommonProxy {

    @Override
    public boolean isClient() {
        return true;
    }
}

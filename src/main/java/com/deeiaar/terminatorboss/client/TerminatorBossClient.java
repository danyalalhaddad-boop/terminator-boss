package com.deeiaar.terminatorboss.client;

import com.deeiaar.terminatorboss.TerminatorBoss;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class TerminatorBossClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(TerminatorBoss.TERMINATOR, TerminatorRenderer::new);
    }
}

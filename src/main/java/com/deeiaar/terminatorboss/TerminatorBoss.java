package com.deeiaar.terminatorboss;

import com.deeiaar.terminatorboss.command.TerminatorCommand;
import com.deeiaar.terminatorboss.entity.TerminatorEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class TerminatorBoss implements ModInitializer {

    public static final String MOD_ID = "terminatorboss";

    public static final ResourceKey<EntityType<?>> TERMINATOR_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "terminator"));

    public static final EntityType<TerminatorEntity> TERMINATOR = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            TERMINATOR_KEY,
            EntityType.Builder.of(TerminatorEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .fireImmune()
                    .build(TERMINATOR_KEY));

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(TERMINATOR, TerminatorEntity.createAttributes());
        CommandRegistrationCallback.EVENT.register(TerminatorCommand::register);
    }
}

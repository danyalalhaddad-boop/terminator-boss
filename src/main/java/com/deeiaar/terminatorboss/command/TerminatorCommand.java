package com.deeiaar.terminatorboss.command;

import com.deeiaar.terminatorboss.TerminatorBoss;
import com.deeiaar.terminatorboss.entity.TerminatorEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** /terminator summon : spawns the boss about 10 blocks away from the command source. Ops only. */
public final class TerminatorCommand {

    private TerminatorCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                CommandBuildContext registryAccess,
                                Commands.CommandSelection environment) {
        dispatcher.register(
                Commands.literal("terminator")
                        .requires(source -> Commands.LEVEL_GAMEMASTERS.check(source.permissions()))
                        .then(Commands.literal("summon").executes(TerminatorCommand::summon)));
    }

    private static int summon(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();

        TerminatorEntity boss = new TerminatorEntity(TerminatorBoss.TERMINATOR, level);
        boss.snapTo(pos.x + 10.0D, pos.y + 4.0D, pos.z, 0.0F, 0.0F);
        level.addFreshEntity(boss);

        source.sendSuccess(() -> Component.literal("The Terminator has been deployed."), true);
        return 1;
    }
}

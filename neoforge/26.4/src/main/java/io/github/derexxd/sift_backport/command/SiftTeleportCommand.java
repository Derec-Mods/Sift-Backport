package io.github.derexxd.sift_backport.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;

public class SiftTeleportCommand {

    public static final ResourceKey<Level> SIFT_DIMENSION_KEY = ResourceKey.create(
            Registries.DIMENSION,
            Identifier.parse("sift:sift")
    );

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("siftteleport")
                .executes(context -> teleportPlayers(context.getSource(), Collections.singleton(context.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players())
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(context -> teleportPlayers(context.getSource(), EntityArgument.getPlayers(context, "targets")))
                )
        );
        dispatcher.register(
            Commands.literal("sifttp")
                .executes(context -> teleportPlayers(context.getSource(), Collections.singleton(context.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players())
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(context -> teleportPlayers(context.getSource(), EntityArgument.getPlayers(context, "targets")))
                )
        );
    }

    private static int teleportPlayers(CommandSourceStack source, Collection<ServerPlayer> targets) {
        ServerLevel siftLevel = source.getServer().getLevel(SIFT_DIMENSION_KEY);
        if (siftLevel == null) {
            source.sendFailure(Component.literal("Sift dimension ('sift:sift') could not be found!"));
            return 0;
        }

        for (ServerPlayer player : targets) {
            player.sendSystemMessage(
                Component.literal("This is a band aid for now as we debug and work on this, barely anything is officially announced yet")
                    .withStyle(ChatFormatting.YELLOW)
            );

            ServerLevel targetLevel = (player.level().dimension().equals(SIFT_DIMENSION_KEY))
                    ? source.getServer().getLevel(Level.OVERWORLD)
                    : siftLevel;

            if (targetLevel == null) {
                targetLevel = siftLevel;
            }

            int bx = (int) Math.floor(player.getX());
            int bz = (int) Math.floor(player.getZ());
            int minY = targetLevel.getMinY();
            int y = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
            if (y <= minY) {
                outer:
                for (int r = 16; r <= 128; r += 16) {
                    for (int dx = -r; dx <= r; dx += 16) {
                        for (int dz = -r; dz <= r; dz += 16) {
                            if (Math.abs(dx) != r && Math.abs(dz) != r) {
                                continue;
                            }
                            int hy = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, bx + dx, bz + dz);
                            if (hy > minY) {
                                bx += dx;
                                bz += dz;
                                y = hy;
                                break outer;
                            }
                        }
                    }
                }
            }
            if (y <= minY) {
                y = 256;
            }

            Set<Relative> relatives = Collections.emptySet();
            player.teleportTo(targetLevel, bx + 0.5, y, bz + 0.5, relatives, player.getYRot(), 0.0F, true);
        }

        return targets.size();
    }
}

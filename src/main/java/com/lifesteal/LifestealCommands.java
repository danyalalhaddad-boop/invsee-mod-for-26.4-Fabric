package com.lifesteal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

public final class LifestealCommands {
	// Ops (level 2+) can use /lifesteal set by default. A permissions mod can change this node.
	private static final Identifier SET_HEARTS_PERMISSION =
			Identifier.fromNamespaceAndPath(LifestealMod.MOD_ID, "set_hearts");

	private LifestealCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(lifestealCommand()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> lifestealCommand() {
		return Commands.literal("lifesteal")
				// /lifesteal hearts            -> your own hearts
				// /lifesteal hearts <player>   -> someone else's hearts
				.then(Commands.literal("hearts")
						.executes(ctx -> showHearts(ctx.getSource(), ctx.getSource().getPlayerOrException()))
						.then(Commands.argument("player", EntityArgument.player())
								.executes(ctx -> showHearts(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
				// /lifesteal set <player> <hearts>   -> ops only, and can go past the natural max
				.then(Commands.literal("set")
						.requires(PermissionPredicates.require(SET_HEARTS_PERMISSION, PermissionLevel.GAMEMASTERS))
						.then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("hearts",
												new IntegerArgument(MinMaxBounds.Bounds.between(Hearts.MIN_HEARTS, Hearts.ABSOLUTE_MAX_HEARTS)).toBrigadier())
										.executes(ctx -> setHearts(
												ctx.getSource(),
												EntityArgument.getPlayer(ctx, "player"),
												ctx.getArgument("hearts", Integer.class))))));
	}

	private static int showHearts(CommandSourceStack source, ServerPlayer target) {
		int hearts = Hearts.getHearts(target);
		source.sendSuccess(() -> Component.literal(target.getPlainTextName() + " has " + hearts + " hearts."), false);
		return hearts;
	}

	private static int setHearts(CommandSourceStack source, ServerPlayer target, int hearts) {
		Hearts.setHearts(target, hearts);
		int now = Hearts.getHearts(target);
		source.sendSuccess(() -> Component.literal("Set " + target.getPlainTextName() + " to " + now + " hearts."), true);
		target.sendSystemMessage(Component.literal("An admin set your hearts to " + now + "."));
		return now;
	}
}

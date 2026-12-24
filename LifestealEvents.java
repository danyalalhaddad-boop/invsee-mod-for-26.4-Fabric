package com.lifesteal;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

public final class LifestealEvents {
	private LifestealEvents() {
	}

	public static void register() {
		// Runs after any living entity dies. Hearts only change when a player dies.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> Hearts.onDeath(entity, damageSource));

		// Respawning creates a new player object, so the heart count is copied over.
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> Hearts.copyOnRespawn(oldPlayer, newPlayer));

		// Right-clicking a heart item absorbs it.
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(ModItems.HEART)) {
				return InteractionResult.PASS;
			}
			if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
				// The client only plays the swing animation. The server does the real work.
				return InteractionResult.SUCCESS;
			}
			return Hearts.absorbHeart(serverPlayer, stack);
		});
	}
}

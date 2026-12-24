package com.lifesteal;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * All the heart rules live here.
 *
 * One heart is one heart icon, which is 2 health points. A player's hearts are stored in their
 * max health attribute, so they are saved with the player's data and survive restarts.
 */
public final class Hearts {
	/** Nobody can be pushed below this many hearts. */
	public static final int MIN_HEARTS = 1;

	/** The most hearts a player can earn by killing or absorbing. Ops can go past this with /lifesteal set. */
	public static final int NATURAL_MAX_HEARTS = 20;

	/** Ceiling for /lifesteal set. Vanilla caps max health at 1024 HP, which is 512 hearts. */
	public static final int ABSOLUTE_MAX_HEARTS = 512;

	private static final double HP_PER_HEART = 2.0;

	private Hearts() {
	}

	public static int getHearts(ServerPlayer player) {
		return (int) Math.round(player.getAttributeBaseValue(Attributes.MAX_HEALTH) / HP_PER_HEART);
	}

	/** Sets a player's hearts. The value is kept between MIN_HEARTS and ABSOLUTE_MAX_HEARTS. */
	public static void setHearts(ServerPlayer player, int hearts) {
		int clamped = Math.max(MIN_HEARTS, Math.min(ABSOLUTE_MAX_HEARTS, hearts));
		setMaxHealth(player, clamped * HP_PER_HEART);
	}

	/**
	 * Runs after any living entity dies. Only player deaths change hearts.
	 *
	 * Killed by another player: the killer takes one heart.
	 * Anything else (mobs, falls, lava, ...): the heart drops as an item anyone can pick up.
	 */
	public static void onDeath(LivingEntity entity, DamageSource source) {
		if (!(entity instanceof ServerPlayer victim)) {
			return;
		}
		if (getHearts(victim) <= MIN_HEARTS) {
			return; // Already at the floor, so there is nothing to take.
		}
		setHearts(victim, getHearts(victim) - 1);

		ServerPlayer killer = playerKiller(victim, source);
		if (killer != null && getHearts(killer) < NATURAL_MAX_HEARTS) {
			setHearts(killer, getHearts(killer) + 1);
			broadcast(victim, killer.getPlainTextName() + " stole a heart from " + victim.getPlainTextName()
					+ "! (" + getHearts(killer) + " hearts)");
		} else if (killer != null) {
			// The killer is already at the natural max, so the heart drops instead of being wasted.
			dropHeart(victim);
			broadcast(victim, killer.getPlainTextName() + " took a heart from " + victim.getPlainTextName()
					+ ", but is already at " + NATURAL_MAX_HEARTS + " hearts. The heart dropped.");
		} else {
			dropHeart(victim);
			broadcast(victim, victim.getPlainTextName() + " lost a heart. The dropped heart can be picked up.");
		}
	}

	/** Respawning creates a new player object, so the heart count has to be copied over. */
	public static void copyOnRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
		setMaxHealth(newPlayer, oldPlayer.getAttributeBaseValue(Attributes.MAX_HEALTH));
	}

	/** Called when a player right-clicks a heart item. */
	public static InteractionResult absorbHeart(ServerPlayer player, ItemStack heartStack) {
		if (getHearts(player) >= NATURAL_MAX_HEARTS) {
			player.sendSystemMessage(Component.literal("You already have " + NATURAL_MAX_HEARTS
					+ " hearts, the most you can get naturally."));
			return InteractionResult.FAIL;
		}
		setHearts(player, getHearts(player) + 1);
		heartStack.shrink(1);
		player.sendSystemMessage(Component.literal("You absorbed a heart. You now have " + getHearts(player) + " hearts."));
		return InteractionResult.SUCCESS;
	}

	private static ServerPlayer playerKiller(ServerPlayer victim, DamageSource source) {
		Entity cause = source.getEntity();
		if (cause instanceof ServerPlayer killer && killer != victim) {
			return killer;
		}
		return null;
	}

	private static void dropHeart(ServerPlayer victim) {
		// randomly=true tosses it like normal death loot. thrownFromHand=false means no owner, so anyone can grab it.
		ItemEntity drop = victim.createItemStackToDrop(new ItemStack(ModItems.HEART), true, false);
		if (drop != null) {
			victim.level().addFreshEntity(drop);
		}
	}

	private static void setMaxHealth(ServerPlayer player, double maxHealth) {
		AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
		if (attribute == null) {
			return;
		}
		attribute.setBaseValue(maxHealth);
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	private static void broadcast(ServerPlayer source, String text) {
		MinecraftServer server = source.level().getServer();
		if (server == null) {
			return;
		}
		Component message = Component.literal(text);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			player.sendSystemMessage(message);
		}
	}
}

package com.lifesteal;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class ModItems {
	public static final ResourceKey<Item> HEART_KEY = ResourceKey.create(
			Registries.ITEM,
			Identifier.fromNamespaceAndPath(LifestealMod.MOD_ID, "heart")
	);

	// The heart that drops when a player dies to something other than another player.
	// Right-click it to absorb it and gain one heart. It looks like a ghast tear (see the item model).
	public static final Item HEART = Registry.register(
			BuiltInRegistries.ITEM,
			HEART_KEY,
			new Item(new Item.Properties().stacksTo(16).setId(HEART_KEY))
	);

	private ModItems() {
	}

	/** Call once during mod init. Loading this class registers the items. */
	public static void register() {
	}
}

package com.lifesteal;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/**
 * Hearts are plain Ghast Tears with a custom name and a hidden marker.
 *
 * No new item type is registered, so vanilla clients can join the server without installing this mod.
 * Only the server needs the mod, because it decides which Ghast Tears count as hearts.
 */
public final class ModItems {
	private static final String HEART_KEY = "lifesteal_heart";

	private ModItems() {
	}

	public static ItemStack createHeart(int count) {
		ItemStack stack = new ItemStack(Items.GHAST_TEAR, count);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Heart"));
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(heartMarker()));
		return stack;
	}

	public static boolean isHeart(ItemStack stack) {
		if (!stack.is(Items.GHAST_TEAR)) {
			return false;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.matchedBy(heartMarker());
	}

	private static CompoundTag heartMarker() {
		CompoundTag marker = new CompoundTag();
		marker.putInt(HEART_KEY, 1);
		return marker;
	}
}

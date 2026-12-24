package com.lifesteal;

import net.fabricmc.api.ModInitializer;

public class LifestealMod implements ModInitializer {
	public static final String MOD_ID = "lifesteal";

	@Override
	public void onInitialize() {
		ModItems.register();
		LifestealEvents.register();
		LifestealCommands.register();
	}
}

package com.rejamus.kitpreview;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class RejamusKitPreview implements ClientModInitializer {
	public static final String MOD_ID = "rejamus_kit_preview";

	private static KeyMapping openMenuKey;

	@Override
	public void onInitializeClient() {
		KitStore.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key." + MOD_ID + ".open_menu",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_K,
			category
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					client.setScreen(new KitMenuScreen());
				}
			}
		});

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof AbstractContainerScreen<?> containerScreen) {
				ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, tickDelta) ->
					KitOverlay.render(containerScreen, graphics));
			}
		});
	}
}

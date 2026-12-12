package com.reaperui;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

public class RuMod implements ClientModInitializer {
	public static KeyMapping menuKey;
	public static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		RuConfig.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("reaperui", "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(
				new KeyMapping("key.reaperui.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_0, category));
		zoomKey = KeyBindingHelper.registerKeyBinding(
				new KeyMapping("key.reaperui.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("reaperui", "hud"), RuHud::render);

		// Crosshair module: replace the vanilla crosshair while it is on
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, previous -> (graphics, tracker) -> {
			if (RuConfig.on("crosshair")) {
				RuHud.crosshair(graphics);
			} else {
				previous.render(graphics, tracker);
			}
		});

		WorldRenderEvents.BEFORE_TRANSLUCENT.register(RuWorld::render);

		// A player you hit becomes your target, and combat lasts 10 seconds after the last hit.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			Minecraft mc = Minecraft.getInstance();
			if (player == mc.player && entity instanceof LivingEntity living) {
				RuHud.onAttack(living);
				RuEffects.onAttack(mc, living);
			}
			return InteractionResult.PASS;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					client.setScreen(new RuScreen());
				}
			}
			RuEffects.tick(client);
			RuWorld.tick(client);
			RuDiscord.tick(client);
		});
	}
}

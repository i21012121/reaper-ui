package com.reaperui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The modules that run every tick or when you hit something. */
final class RuEffects {
	private static boolean zooming, addedNightVision;
	private static int savedFov;

	private RuEffects() {}

	static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null) {
			zooming = false;
			addedNightVision = false;
			return;
		}

		// Fullbright: a client-side night vision effect
		if (RuConfig.on("fullbright")) {
			if (!p.hasEffect(MobEffects.NIGHT_VISION)) {
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1000, 0, false, false, false));
				addedNightVision = true;
			}
		} else if (addedNightVision) {
			p.removeEffect(MobEffects.NIGHT_VISION);
			addedNightVision = false;
		}

		// Zoom: hold the zoom key (C by default)
		boolean want = RuConfig.on("zoom") && RuMod.zoomKey.isDown() && mc.screen == null;
		if (want && !zooming) {
			savedFov = mc.options.fov().get();
			zooming = true;
		}
		if (want) {
			mc.options.fov().set(30);
		} else if (zooming) {
			mc.options.fov().set(savedFov);
			zooming = false;
		}

		// AutoSprint: sprint whenever you walk forward
		if (RuConfig.on("autosprint") && mc.screen == null && mc.options.keyUp.isDown() && !p.isShiftKeyDown()) {
			mc.options.keySprint.setDown(true);
		}

		// AutoRespawn
		if (RuConfig.on("autorespawn") && mc.screen instanceof DeathScreen) {
			p.respawn();
		}

		// Snow: snowflakes around you
		if (RuConfig.on("snow") && mc.level != null) {
			for (int i = 0; i < 4; i++) {
				double x = p.getX() + (Math.random() - 0.5) * 16;
				double y = p.getY() + Math.random() * 6;
				double z = p.getZ() + (Math.random() - 0.5) * 16;
				mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0, -0.03, 0);
			}
		}
	}

	static void onAttack(Minecraft mc, LivingEntity e) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) return;
		if (RuConfig.on("hitsound")) {
			p.level().playSound(p, p.getX(), p.getY(), p.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
		}
		if (RuConfig.on("hitbubbles")) {
			for (int i = 0; i < 8; i++) {
				mc.level.addParticle(ParticleTypes.BUBBLE_POP,
						e.getX() + (Math.random() - 0.5) * 0.8, e.getY() + Math.random() * e.getBbHeight(), e.getZ() + (Math.random() - 0.5) * 0.8,
						0, 0.05, 0);
			}
		}
		if (RuConfig.on("damageparticles")) {
			for (int i = 0; i < 3; i++) {
				mc.level.addParticle(ParticleTypes.DAMAGE_INDICATOR,
						e.getX() + (Math.random() - 0.5) * 0.6, e.getY() + e.getBbHeight() * 0.6, e.getZ() + (Math.random() - 0.5) * 0.6,
						0, 0.1, 0);
			}
		}
	}
}

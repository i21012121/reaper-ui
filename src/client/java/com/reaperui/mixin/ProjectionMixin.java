package com.reaperui.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.Window;
import com.reaperui.RuConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/** AspectRatio: stretches the picture to the aspect ratio you choose. */
@Mixin(GameRenderer.class)
public class ProjectionMixin {
	@WrapMethod(method = "getProjectionMatrix")
	private Matrix4f ru$aspect(float fov, Operation<Matrix4f> original) {
		Matrix4f m = original.call(fov);
		if (!RuConfig.on("aspectratio")) return m;
		Window win = Minecraft.getInstance().getWindow();
		float actual = (float) win.getWidth() / Math.max(1, win.getHeight());
		float target = Math.max(0.3f, RuConfig.val("aspect_ratio"));
		return new Matrix4f(m).m00(m.m00() * actual / target);
	}
}

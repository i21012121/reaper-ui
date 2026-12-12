package com.reaperui.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reaperui.RuConfig;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;

/** ItemPhysic: dropped items lie flat on the ground instead of spinning and bobbing. */
@Mixin(ItemEntityRenderer.class)
public class ItemPhysicMixin {
	@WrapMethod(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V")
	private void ru$physic(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera, Operation<Void> original) {
		if (!RuConfig.on("itemphysic")) {
			original.call(state, poseStack, collector, camera);
			return;
		}
		// Vanilla lifts the item by a bobbing amount and spins it. We lay it flat and cancel that out.
		float lift = (float) Math.sin(state.ageInTicks / 10f + state.bobOffset) * 0.1f + 0.1f + 0.25f;
		float spin = state.ageInTicks / 20f + state.bobOffset;
		poseStack.pushPose();
		poseStack.translate(0f, 0.04f, 0f);
		poseStack.mulPose(Axis.YP.rotation(state.bobOffset));
		poseStack.mulPose(Axis.XP.rotationDegrees(-90f));
		poseStack.translate(0f, -lift, 0f);
		poseStack.mulPose(Axis.YP.rotation(-spin));
		original.call(state, poseStack, collector, camera);
		poseStack.popPose();
	}
}

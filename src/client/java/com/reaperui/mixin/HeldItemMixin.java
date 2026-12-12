package com.reaperui.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reaperui.RuConfig;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** ViewModel (move, scale, tilt the held item) and SwingAnimation (swing size, no equip animation). */
@Mixin(ItemInHandRenderer.class)
public class HeldItemMixin {
	@WrapMethod(method = "renderArmWithItem")
	private void ru$hand(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
			ItemStack stack, float equip, PoseStack poseStack, SubmitNodeCollector collector, int light, Operation<Void> original) {
		boolean vm = RuConfig.on("viewmodel");
		boolean sw = RuConfig.on("swinganimation");
		if (!vm && !sw) {
			original.call(player, partialTick, pitch, hand, swing, stack, equip, poseStack, collector, light);
			return;
		}
		if (sw) {
			swing = swing * RuConfig.val("swing_scale");
			if (RuConfig.val("swing_noequip") > 0.5f) equip = 0f;
		}
		poseStack.pushPose();
		if (vm) {
			float side = hand == InteractionHand.MAIN_HAND ? 1f : -1f;
			poseStack.translate(RuConfig.val("vm_x") * side, RuConfig.val("vm_y"), RuConfig.val("vm_z"));
			float s = RuConfig.val("vm_scale");
			poseStack.scale(s, s, s);
			poseStack.mulPose(Axis.ZP.rotationDegrees(RuConfig.val("vm_rot") * side));
		}
		original.call(player, partialTick, pitch, hand, swing, stack, equip, poseStack, collector, light);
		poseStack.popPose();
	}
}

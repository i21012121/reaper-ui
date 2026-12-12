package com.reaperui;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

/** 3D drawing in the world: ChinaHat, TargetEsp, JumpCircle and Trails. */
final class RuWorld {
	private static final long RING_MS = 700L;

	private static final class Ring {
		final double x, y, z;
		final long t;

		Ring(double x, double y, double z, long t) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.t = t;
		}
	}

	private static final List<Ring> rings = new ArrayList<>();
	private static final List<Vec3> trail = new ArrayList<>();
	private static boolean wasGround = true;

	private RuWorld() {}

	static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null) {
			rings.clear();
			trail.clear();
			return;
		}
		long now = System.currentTimeMillis();
		boolean ground = p.onGround();
		if (RuConfig.on("jumpcircle") && wasGround && !ground && p.getDeltaMovement().y > 0) {
			rings.add(new Ring(p.getX(), p.getY(), p.getZ(), now));
		}
		wasGround = ground;
		rings.removeIf(r -> now - r.t > RING_MS);
		if (RuConfig.on("trails")) {
			trail.add(new Vec3(p.getX(), p.getY() + 0.1, p.getZ()));
			while (trail.size() > 40) trail.remove(0);
		} else {
			trail.clear();
		}
	}

	static void render(WorldRenderContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) return;

		boolean hat = RuConfig.on("chinahat") && !mc.options.getCameraType().isFirstPerson();
		LivingEntity target = RuConfig.on("targetesp") ? RuHud.liveTarget() : null;
		if (!hat && target == null && rings.isEmpty() && trail.isEmpty()) return;

		Vec3 cam = ctx.worldState().cameraRenderState.pos;
		PoseStack ps = ctx.matrices();
		ps.pushPose();
		ps.translate(-cam.x, -cam.y, -cam.z);
		VertexConsumer vc = ctx.consumers().getBuffer(RenderTypes.debugFilledBox());
		Matrix4f m = ps.last().pose();
		int acc = RuConfig.accent();

		if (hat) {
			float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			Vec3 pos = p.getPosition(pt);
			hat(vc, m, pos.x, pos.y + p.getBbHeight(), pos.z, RuConfig.tint(acc, 0xB0));
		}
		if (target != null) {
			box(vc, m, target.getBoundingBox().inflate(0.05), RuConfig.tint(acc, 0x55));
		}
		long now = System.currentTimeMillis();
		for (Ring r : rings) {
			float k = (now - r.t) / (float) RING_MS;
			ring(vc, m, r.x, r.y + 0.02, r.z, 0.3 + 1.4 * k, RuConfig.tint(acc, (int) (0xB0 * (1 - k))));
		}
		for (int i = 0; i < trail.size(); i++) {
			Vec3 v = trail.get(i);
			float k = (i + 1f) / trail.size();
			double s = 0.04 + 0.07 * k;
			box(vc, m, new AABB(v.x - s, v.y - s, v.z - s, v.x + s, v.y + s, v.z + s), RuConfig.tint(acc, (int) (0xA0 * k)));
		}
		ps.popPose();
	}

	private static void vert(VertexConsumer vc, Matrix4f m, double x, double y, double z, int c) {
		vc.addVertex(m, (float) x, (float) y, (float) z).setColor(c);
	}

	/** A flat cone sitting on the head. Drawn from both sides so it shows either way. */
	private static void hat(VertexConsumer vc, Matrix4f m, double x, double y, double z, int c) {
		int n = 24;
		double r = 0.65, h = 0.28, by = y + 0.05, ay = by + h;
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
			double x0 = x + Math.cos(a0) * r, z0 = z + Math.sin(a0) * r;
			double x1 = x + Math.cos(a1) * r, z1 = z + Math.sin(a1) * r;
			vert(vc, m, x, ay, z, c);
			vert(vc, m, x0, by, z0, c);
			vert(vc, m, x1, by, z1, c);
			vert(vc, m, x1, by, z1, c);
			vert(vc, m, x, ay, z, c);
			vert(vc, m, x1, by, z1, c);
			vert(vc, m, x0, by, z0, c);
			vert(vc, m, x0, by, z0, c);
		}
	}

	private static void ring(VertexConsumer vc, Matrix4f m, double x, double y, double z, double r, int c) {
		int n = 32;
		double ri = Math.max(0, r - 0.1);
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
			double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
			vert(vc, m, x + c0 * ri, y, z + s0 * ri, c);
			vert(vc, m, x + c0 * r, y, z + s0 * r, c);
			vert(vc, m, x + c1 * r, y, z + s1 * r, c);
			vert(vc, m, x + c1 * ri, y, z + s1 * ri, c);
			vert(vc, m, x + c1 * ri, y, z + s1 * ri, c);
			vert(vc, m, x + c1 * r, y, z + s1 * r, c);
			vert(vc, m, x + c0 * r, y, z + s0 * r, c);
			vert(vc, m, x + c0 * ri, y, z + s0 * ri, c);
		}
	}

	private static void box(VertexConsumer vc, Matrix4f m, AABB b, int c) {
		// same face order as Fabric API's own test code
		vert(vc, m, b.minX, b.minY, b.minZ, c); vert(vc, m, b.maxX, b.minY, b.minZ, c); vert(vc, m, b.maxX, b.maxY, b.minZ, c); vert(vc, m, b.minX, b.maxY, b.minZ, c);
		vert(vc, m, b.maxX, b.minY, b.maxZ, c); vert(vc, m, b.minX, b.minY, b.maxZ, c); vert(vc, m, b.minX, b.maxY, b.maxZ, c); vert(vc, m, b.maxX, b.maxY, b.maxZ, c);
		vert(vc, m, b.minX, b.minY, b.maxZ, c); vert(vc, m, b.minX, b.minY, b.minZ, c); vert(vc, m, b.minX, b.maxY, b.minZ, c); vert(vc, m, b.minX, b.maxY, b.maxZ, c);
		vert(vc, m, b.maxX, b.minY, b.minZ, c); vert(vc, m, b.maxX, b.minY, b.maxZ, c); vert(vc, m, b.maxX, b.maxY, b.maxZ, c); vert(vc, m, b.maxX, b.maxY, b.minZ, c);
		vert(vc, m, b.minX, b.maxY, b.minZ, c); vert(vc, m, b.maxX, b.maxY, b.minZ, c); vert(vc, m, b.maxX, b.maxY, b.maxZ, c); vert(vc, m, b.minX, b.maxY, b.maxZ, c);
		vert(vc, m, b.minX, b.minY, b.maxZ, c); vert(vc, m, b.maxX, b.minY, b.maxZ, c); vert(vc, m, b.maxX, b.minY, b.minZ, c); vert(vc, m, b.minX, b.minY, b.minZ, c);
	}
}

package com.reaperui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws every Reaper UI piece. The same code is used in-game and in the menu. */
public final class RuHud {
	static final int BG = 0xCC0E0C14, TEXT = 0xFFEFEAF5, DIM = 0xFF9A93A8, TRACK = 0xFF2B2735;

	/** One movable piece of the HUD. */
	static final class El {
		final String id;
		int x, y, w, h;

		El(String id) {
			this.id = id;
		}

		boolean hit(int mx, int my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	static final El STATS = new El("stats");
	static final El TARGET = new El("target");
	static final El ARMOR = new El("armor");
	static final El TOTEM = new El("totem");
	static final El POT = new El("pot");
	static final El[] ALL = {STATS, TARGET, ARMOR, TOTEM, POT};

	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final long COMBAT_MS = 10_000L;

	private static LivingEntity target;
	private static long lastHit;
	private static long lastNs = System.nanoTime();
	private static int frames, fps;

	private RuHud() {}

	/** The player you hit in the last 10 seconds, or null. */
	static LivingEntity liveTarget() {
		return target != null && !target.isRemoved() && System.currentTimeMillis() - lastHit < COMBAT_MS ? target : null;
	}

	/** Custom crosshair, used instead of the vanilla one when the Crosshair module is on. */
	static void crosshair(GuiGraphics g) {
		int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, a = RuConfig.accent();
		g.fill(cx - 1, cy - 9, cx + 1, cy - 3, a);
		g.fill(cx - 1, cy + 3, cx + 1, cy + 9, a);
		g.fill(cx - 9, cy - 1, cx - 3, cy + 1, a);
		g.fill(cx + 3, cy - 1, cx + 9, cy + 1, a);
	}

	static void onAttack(LivingEntity e) {
		target = e;
		lastHit = System.currentTimeMillis();
	}

	static void render(GuiGraphics g, DeltaTracker tracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.screen instanceof RuScreen) return;
		draw(g, mc, false);
	}

	/** preview = true while the menu is open: every piece is shown so it can be moved. */
	static void draw(GuiGraphics g, Minecraft mc, boolean preview) {
		Player player = mc.player;
		if (player == null) return;
		Font font = mc.font;
		int w = g.guiWidth(), h = g.guiHeight();
		int acc = RuConfig.accent();

		frames++;
		long now = System.nanoTime();
		if (now - lastNs >= 1_000_000_000L) {
			fps = frames;
			frames = 0;
			lastNs = now;
		}

		// potion rows: {name, time}
		List<String[]> pots = new ArrayList<>();
		for (MobEffectInstance ei : player.getActiveEffects()) {
			if (RuConfig.on("fullbright") && ei.getEffect().equals(MobEffects.NIGHT_VISION)) continue;
			String name = ei.getEffect().value().getDisplayName().getString();
			int amp = ei.getAmplifier() + 1;
			if (amp > 1) name = name + " " + roman(amp);
			String time = "--";
			if (ei.getDuration() >= 0) {
				int secs = ei.getDuration() / 20;
				time = (secs / 60) + ":" + (secs % 60 < 10 ? "0" : "") + (secs % 60);
			}
			pots.add(new String[] {name, time});
		}
		if (pots.isEmpty() && preview) {
			pots.add(new String[] {"Strength III", "0:15"});
			pots.add(new String[] {"Speed III", "2:40"});
			pots.add(new String[] {"Fire Resistance", "6:12"});
		}

		String stat = fps + " fps   " + ping(mc) + " ms";
		int logoW = font.width("RU") + 12;
		STATS.w = logoW + font.width(stat) + 12;
		STATS.h = 16;
		TARGET.w = 150;
		TARGET.h = 36;
		ARMOR.w = 92;
		ARMOR.h = 4 * 18 + 4;
		TOTEM.w = 28;
		TOTEM.h = 36;
		POT.w = 140;
		POT.h = 18 + Math.max(1, pots.size()) * 11;
		for (El e : ALL) place(e, w, h);

		if (RuConfig.on("customfog")) fog(g, w, h);

		if (RuConfig.on("watermark") || preview) {
			g.fill(STATS.x, STATS.y, STATS.x + logoW, STATS.y + STATS.h, acc);
			g.drawString(font, "RU", STATS.x + 6, STATS.y + 4, 0xFFFFFFFF);
			g.fill(STATS.x + logoW, STATS.y, STATS.x + STATS.w, STATS.y + STATS.h, BG);
			g.drawString(font, stat, STATS.x + logoW + 6, STATS.y + 4, TEXT);
			if (RuConfig.on("outline")) border(g, STATS.x, STATS.y, STATS.w, STATS.h, acc);
		}

		boolean live = target != null && !target.isRemoved() && System.currentTimeMillis() - lastHit < COMBAT_MS;
		if ((RuConfig.on("targethud") && live) || preview) {
			String name;
			float hp, max, dist;
			if (live) {
				name = target.getName().getString();
				hp = target.getHealth();
				max = Math.max(1f, target.getMaxHealth());
				dist = player.distanceTo(target);
			} else {
				name = "nenik234";
				hp = 14f;
				max = 20f;
				dist = 4.2f;
			}
			box(g, TARGET);
			g.drawString(font, name, TARGET.x + 8, TARGET.y + 5, TEXT);
			String d = String.format("%.1f m", dist);
			g.drawString(font, d, TARGET.x + TARGET.w - font.width(d) - 6, TARGET.y + 5, DIM);
			int bx = TARGET.x + 8, by = TARGET.y + 17, bw = TARGET.w - 16;
			g.fill(bx, by, bx + bw, by + 6, TRACK);
			g.fill(bx, by, bx + (int) (bw * Math.min(1f, hp / max)), by + 6, acc);
			g.drawString(font, String.format("%.1f hp", hp), bx, by + 9, DIM);
		}

		if (RuConfig.on("armorhud") || preview) {
			box(g, ARMOR);
			for (int i = 0; i < 4; i++) {
				ItemStack s = player.getItemBySlot(SLOTS[i]);
				if (s.isEmpty()) {
					if (!preview) continue;
					s = new ItemStack(sample(i));
				}
				int ry = ARMOR.y + 2 + i * 18;
				g.renderItem(s, ARMOR.x + 5, ry);
				int pct = 100;
				if (s.isDamageableItem() && s.getMaxDamage() > 0) {
					pct = Math.round((s.getMaxDamage() - s.getDamageValue()) * 100f / s.getMaxDamage());
				}
				int bx = ARMOR.x + 25;
				g.fill(bx, ry + 12, bx + 36, ry + 15, TRACK);
				g.fill(bx, ry + 12, bx + (int) (36 * pct / 100f), ry + 15, pct > 25 ? acc : 0xFFD2182D);
				g.drawString(font, pct + "%", bx + 40, ry + 4, DIM);
			}
		}

		if (RuConfig.on("totemcounter") || preview) {
			int n = countTotems(player);
			box(g, TOTEM);
			g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), TOTEM.x + 6, TOTEM.y + 4);
			String t = "x" + n;
			g.drawString(font, t, TOTEM.x + (TOTEM.w - font.width(t)) / 2, TOTEM.y + 24, n > 0 ? TEXT : DIM);
		}

		if ((RuConfig.on("potions") && !pots.isEmpty()) || preview) {
			box(g, POT);
			g.drawString(font, "Potions", POT.x + 8, POT.y + 4, acc);
			for (int i = 0; i < pots.size(); i++) {
				int ry = POT.y + 16 + i * 11;
				g.drawString(font, pots.get(i)[0], POT.x + 8, ry, TEXT);
				g.drawString(font, pots.get(i)[1], POT.x + POT.w - font.width(pots.get(i)[1]) - 6, ry, DIM);
			}
		}
	}

	private static String roman(int n) {
		switch (n) {
			case 2: return "II";
			case 3: return "III";
			case 4: return "IV";
			case 5: return "V";
			default: return String.valueOf(n);
		}
	}

	private static Item sample(int i) {
		switch (i) {
			case 0: return Items.NETHERITE_HELMET;
			case 1: return Items.NETHERITE_CHESTPLATE;
			case 2: return Items.NETHERITE_LEGGINGS;
			default: return Items.NETHERITE_BOOTS;
		}
	}

	static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
		g.fill(x, y, x + w, y + 1, c);
		g.fill(x, y + h - 1, x + w, y + h, c);
		g.fill(x, y, x + 1, y + h, c);
		g.fill(x + w - 1, y, x + w, y + h, c);
	}

	private static void box(GuiGraphics g, El e) {
		int acc = RuConfig.accent();
		g.fill(e.x, e.y, e.x + e.w, e.y + e.h, BG);
		g.fill(e.x, e.y, e.x + 2, e.y + e.h, acc);
		if (RuConfig.on("outline")) border(g, e.x, e.y, e.w, e.h, acc);
	}

	private static void place(El e, int w, int h) {
		int[] p = RuConfig.pos.get(e.id);
		int x, y;
		if (p != null) {
			x = p[0];
			y = p[1];
		} else if (e == STATS) {
			x = 6;
			y = 6;
		} else if (e == TARGET) {
			x = (w - e.w) / 2;
			y = 6;
		} else if (e == POT) {
			x = 6;
			y = 30;
		} else if (e == ARMOR) {
			x = w - e.w - 6;
			y = h - e.h - 48;
		} else {
			x = w - ARMOR.w - e.w - 12;
			y = h - e.h - 48;
		}
		e.x = Math.max(0, Math.min(x, Math.max(0, w - e.w)));
		e.y = Math.max(0, Math.min(y, Math.max(0, h - e.h)));
	}

	private static int countTotems(Player player) {
		Inventory inv = player.getInventory();
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
		}
		return n;
	}

	private static int ping(Minecraft mc) {
		ClientPacketListener conn = mc.getConnection();
		if (conn == null || mc.player == null) return 0;
		PlayerInfo info = conn.getPlayerInfo(mc.player.getUUID());
		return info == null ? 0 : info.getLatency();
	}

	/** A screen haze, not real world fog. */
	private static void fog(GuiGraphics g, int w, int h) {
		g.fill(0, 0, w, h, 0x30D9D2E0);
		for (int i = 0; i < 12; i++) {
			int c = (((12 - i) * 5) << 24) | 0x00D9D2E0;
			int t = i * 4;
			g.fill(0, t, w, t + 4, c);
			g.fill(0, h - t - 4, w, h - t, c);
			g.fill(t, 0, t + 4, h, c);
			g.fill(w - t - 4, 0, w - t, h, c);
		}
	}
}

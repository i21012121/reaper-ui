package com.reaperui;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws every Reaper UI piece. The same code is used in-game and in the layout menu. */
public final class RuHud {
	static final int RED = 0xFFD2182D, BG = 0xCC0C0809, TEXT = 0xFFEFE7E0, DIM = 0xFF94888F, TRACK = 0xFF2B2024;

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
	static final El[] ALL = {STATS, TARGET, ARMOR, TOTEM};

	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final long COMBAT_MS = 10_000L;

	private static LivingEntity target;
	private static long lastHit;
	private static long lastNs = System.nanoTime();
	private static int frames, fps;

	private RuHud() {}

	static void onAttack(LivingEntity e) {
		target = e;
		lastHit = System.currentTimeMillis();
	}

	static void render(GuiGraphics g, DeltaTracker tracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.screen instanceof RuScreen) return;
		draw(g, mc, false);
	}

	/** preview = true while the layout menu is open: every piece is shown so it can be moved. */
	static void draw(GuiGraphics g, Minecraft mc, boolean preview) {
		Player player = mc.player;
		if (player == null) return;
		Font font = mc.font;
		int w = g.guiWidth(), h = g.guiHeight();

		frames++;
		long now = System.nanoTime();
		if (now - lastNs >= 1_000_000_000L) {
			fps = frames;
			frames = 0;
			lastNs = now;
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
		for (El e : ALL) place(e, w, h);

		if (RuConfig.fog) fog(g, w, h);

		if (RuConfig.stats || preview) {
			g.fill(STATS.x, STATS.y, STATS.x + logoW, STATS.y + STATS.h, RED);
			g.drawString(font, "RU", STATS.x + 6, STATS.y + 4, 0xFFFFFFFF);
			g.fill(STATS.x + logoW, STATS.y, STATS.x + STATS.w, STATS.y + STATS.h, BG);
			g.drawString(font, stat, STATS.x + logoW + 6, STATS.y + 4, TEXT);
		}

		boolean live = target != null && !target.isRemoved() && System.currentTimeMillis() - lastHit < COMBAT_MS;
		if ((RuConfig.target && live) || preview) {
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
			g.fill(bx, by, bx + (int) (bw * Math.min(1f, hp / max)), by + 6, RED);
			g.drawString(font, String.format("%.1f hp", hp), bx, by + 9, DIM);
		}

		if (RuConfig.armor || preview) {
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
				g.fill(bx, ry + 12, bx + (int) (36 * pct / 100f), ry + 15, pct > 25 ? TEXT : RED);
				g.drawString(font, pct + "%", bx + 40, ry + 4, DIM);
			}
		}

		if (RuConfig.totems || preview) {
			int n = countTotems(player);
			box(g, TOTEM);
			g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), TOTEM.x + 6, TOTEM.y + 4);
			String t = "x" + n;
			g.drawString(font, t, TOTEM.x + (TOTEM.w - font.width(t)) / 2, TOTEM.y + 24, n > 0 ? TEXT : DIM);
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

	private static void box(GuiGraphics g, El e) {
		g.fill(e.x, e.y, e.x + e.w, e.y + e.h, BG);
		g.fill(e.x, e.y, e.x + 2, e.y + e.h, RED);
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

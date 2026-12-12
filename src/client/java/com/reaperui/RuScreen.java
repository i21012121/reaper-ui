package com.reaperui;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The 0 menu: tabs Render, Utility and Theme. Right-click a module with settings to adjust it. */
public class RuScreen extends Screen {
	private static final String[] TABS = {"Render", "Utility", "Theme"};

	private int tab = 0;
	private String settings; // id of the module whose settings are open
	private RuHud.El dragging;
	private int dx, dy;
	private boolean wasDown = true;
	private boolean wasRight = true;
	private boolean wasZero = true;

	public RuScreen() {
		super(Component.literal("Reaper UI"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// keep the game visible behind the menu
	}

	@Override
	public void onClose() {
		RuConfig.save();
		super.onClose();
	}

	private static boolean in(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static void toggle(GuiGraphics g, int x, int y, boolean on, int acc) {
		g.fill(x, y, x + 22, y + 10, on ? acc : 0xFF3A3445);
		int kx = on ? x + 13 : x + 1;
		g.fill(kx, y + 1, kx + 8, y + 9, 0xFFFFFFFF);
	}

	private static String nameOf(String id) {
		for (String[] m : RuModules.RENDER) if (m[0].equals(id)) return m[1];
		for (String[] m : RuModules.UTILITY) if (m[0].equals(id)) return m[1];
		return id;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Minecraft mc = this.minecraft;
		if (mc == null) return;

		// pressing 0 again closes the menu
		boolean zero = GLFW.glfwGetKey(mc.getWindow().handle(), GLFW.GLFW_KEY_0) == GLFW.GLFW_PRESS;
		if (zero && !wasZero) {
			onClose();
			return;
		}
		wasZero = zero;

		RuHud.draw(g, mc, true);

		boolean down = mc.mouseHandler.isLeftPressed();
		boolean press = down && !wasDown;
		wasDown = down;
		boolean rdown = mc.mouseHandler.isRightPressed();
		boolean rpress = rdown && !wasRight;
		wasRight = rdown;

		int acc = RuConfig.accent();
		int pw = 420, ph = 236;
		int px = (this.width - pw) / 2, py = (this.height - ph) / 2 + 12;
		g.fill(px, py, px + pw, py + ph, 0xF0121018);
		RuHud.border(g, px, py, pw, ph, RuConfig.tint(acc, 0x90));
		g.drawString(mc.font, "Drag the HUD pieces to move them. Right-click a module with a hint for settings. 0 or Esc closes.", px - 40, py - 12, RuHud.DIM);

		// header: logo and tabs
		g.fill(px + 8, py + 6, px + 40, py + 22, acc);
		g.drawString(mc.font, "RU", px + 8 + (32 - mc.font.width("RU")) / 2, py + 10, 0xFFFFFFFF);
		int tx = px + 52;
		for (int i = 0; i < TABS.length; i++) {
			int tw = mc.font.width(TABS[i]) + 16;
			boolean sel = tab == i;
			boolean hov = in(mouseX, mouseY, tx, py + 6, tw, 16);
			if (sel) g.fill(tx, py + 6, tx + tw, py + 22, RuConfig.tint(acc, 0x66));
			else if (hov) g.fill(tx, py + 6, tx + tw, py + 22, 0x30FFFFFF);
			g.drawString(mc.font, TABS[i], tx + 8, py + 10, sel ? 0xFFFFFFFF : RuHud.DIM);
			if (press && hov) {
				tab = i;
				settings = null;
			}
			tx += tw + 4;
		}
		g.fill(px + 8, py + 26, px + pw - 8, py + 27, 0x30FFFFFF);

		int cy = py + 34;
		int cw = (pw - 36) / 3;
		if (settings != null) {
			renderSettings(g, mc, px, cy, pw, mouseX, mouseY, press, acc);
		} else if (tab == 2) {
			for (int i = 0; i < RuConfig.THEME_NAMES.length; i++) {
				int cx = px + 10 + (i % 3) * (cw + 8);
				int ry = cy + (i / 3) * 32;
				boolean hov = in(mouseX, mouseY, cx, ry, cw, 26);
				g.fill(cx, ry, cx + cw, ry + 26, hov ? 0xFF241F31 : 0xFF1A1724);
				g.drawString(mc.font, RuConfig.THEME_NAMES[i], cx + 8, ry + 9, RuHud.TEXT);
				g.fill(cx + cw - 22, ry + 7, cx + cw - 8, ry + 19, RuConfig.swatch(i));
				if (RuConfig.theme == i) RuHud.border(g, cx, ry, cw, 26, 0xFFFFFFFF);
				if (press && hov) {
					RuConfig.theme = i;
					RuConfig.save();
				}
			}
		} else {
			String[][] items = tab == 0 ? RuModules.RENDER : RuModules.UTILITY;
			int count = items.length + (tab == 1 ? 1 : 0); // Utility also has a Reset layout button
			for (int i = 0; i < count; i++) {
				int cx = px + 10 + (i % 3) * (cw + 8);
				int ry = cy + (i / 3) * 32;
				boolean hov = in(mouseX, mouseY, cx, ry, cw, 26);
				g.fill(cx, ry, cx + cw, ry + 26, hov ? 0xFF241F31 : 0xFF1A1724);
				if (i < items.length) {
					String[] m = items[i];
					boolean hint = !m[2].isEmpty();
					g.drawString(mc.font, m[1], cx + 8, ry + (hint ? 4 : 9), RuHud.TEXT);
					if (hint) g.drawString(mc.font, m[2], cx + 8, ry + 15, RuHud.DIM);
					toggle(g, cx + cw - 30, ry + 8, RuConfig.on(m[0]), acc);
					if (press && hov) {
						RuConfig.toggle(m[0]);
						RuConfig.save();
					}
					if (rpress && hov && RuConfig.settingsFor(m[0]) != null) settings = m[0];
				} else {
					g.drawString(mc.font, "Reset layout", cx + 8, ry + 9, RuHud.TEXT);
					if (press && hov) RuConfig.resetLayout();
				}
			}
		}

		// dragging the HUD pieces behind the menu
		if (press && !in(mouseX, mouseY, px, py, pw, ph)) {
			dragging = null;
			for (int k = RuHud.ALL.length - 1; k >= 0; k--) {
				RuHud.El e = RuHud.ALL[k];
				if (e.hit(mouseX, mouseY)) {
					dragging = e;
					dx = mouseX - e.x;
					dy = mouseY - e.y;
					break;
				}
			}
		}
		if (down && dragging != null) {
			RuConfig.pos.put(dragging.id, new int[] {mouseX - dx, mouseY - dy});
		}
		if (!down && dragging != null) {
			dragging = null;
			RuConfig.save();
		}
	}

	private void renderSettings(GuiGraphics g, Minecraft mc, int px, int cy, int pw, int mx, int my, boolean press, int acc) {
		String[] ids = RuConfig.settingsFor(settings);
		if (ids == null) {
			settings = null;
			return;
		}
		g.drawString(mc.font, nameOf(settings) + " settings", px + 12, cy - 2, acc);
		int y = cy + 14;
		for (String id : ids) {
			g.fill(px + 10, y, px + pw - 10, y + 22, 0xFF1A1724);
			g.drawString(mc.font, RuConfig.label(id), px + 18, y + 7, RuHud.TEXT);
			float v = RuConfig.val(id);
			String vs = id.equals("swing_noequip") ? (v > 0.5f ? "ON" : "OFF") : String.format("%.2f", v);
			int minusX = px + pw - 62, plusX = px + pw - 32;
			g.drawString(mc.font, vs, minusX - 8 - mc.font.width(vs), y + 7, RuHud.TEXT);
			boolean hm = in(mx, my, minusX, y + 3, 20, 16), hp = in(mx, my, plusX, y + 3, 20, 16);
			g.fill(minusX, y + 3, minusX + 20, y + 19, hm ? RuConfig.tint(acc, 0x99) : 0xFF2B2735);
			g.fill(plusX, y + 3, plusX + 20, y + 19, hp ? RuConfig.tint(acc, 0x99) : 0xFF2B2735);
			g.drawString(mc.font, "-", minusX + 8, y + 7, 0xFFFFFFFF);
			g.drawString(mc.font, "+", plusX + 8, y + 7, 0xFFFFFFFF);
			if (press && hm) {
				RuConfig.adjust(id, -1);
				RuConfig.save();
			}
			if (press && hp) {
				RuConfig.adjust(id, 1);
				RuConfig.save();
			}
			y += 26;
		}
		boolean hb = in(mx, my, px + 10, y + 4, 60, 18);
		g.fill(px + 10, y + 4, px + 70, y + 22, hb ? 0xFF241F31 : 0xFF1A1724);
		g.drawString(mc.font, "Back", px + 10 + (60 - mc.font.width("Back")) / 2, y + 9, RuHud.TEXT);
		if (press && hb) settings = null;
	}
}

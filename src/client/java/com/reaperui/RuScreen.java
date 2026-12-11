package com.reaperui;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The 0 menu: toggle pieces on or off and drag them where you want them. */
public class RuScreen extends Screen {
	private static final String[] NAMES = {"RU, fps and ping", "Target HUD", "Armour", "Totems", "Fog haze", "Reset layout"};

	private RuHud.El dragging;
	private int dx, dy;
	private boolean wasDown = true;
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

	private static boolean get(int i) {
		switch (i) {
			case 0: return RuConfig.stats;
			case 1: return RuConfig.target;
			case 2: return RuConfig.armor;
			case 3: return RuConfig.totems;
			default: return RuConfig.fog;
		}
	}

	private static void click(int i) {
		switch (i) {
			case 0: RuConfig.stats = !RuConfig.stats; break;
			case 1: RuConfig.target = !RuConfig.target; break;
			case 2: RuConfig.armor = !RuConfig.armor; break;
			case 3: RuConfig.totems = !RuConfig.totems; break;
			case 4: RuConfig.fog = !RuConfig.fog; break;
			default: RuConfig.resetLayout(); return;
		}
		RuConfig.save();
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

		int pw = 176, rowH = 16, ph = 26 + NAMES.length * rowH + 6;
		int px = (this.width - pw) / 2, py = (this.height - ph) / 2 + 24;
		g.fill(px, py, px + pw, py + ph, 0xE60C0809);
		g.fill(px, py, px + 2, py + ph, RuHud.RED);
		g.drawString(mc.font, "Reaper UI", px + 10, py + 6, 0xFFFFFFFF);
		g.drawString(mc.font, "Drag pieces to move. 0 or Esc closes.", px - 40, py - 12, RuHud.DIM);

		for (int i = 0; i < NAMES.length; i++) {
			int ry = py + 22 + i * rowH;
			boolean hover = mouseX >= px && mouseX < px + pw && mouseY >= ry && mouseY < ry + rowH;
			if (hover) g.fill(px + 2, ry, px + pw, ry + rowH, 0x40D2182D);
			g.drawString(mc.font, NAMES[i], px + 10, ry + 4, RuHud.TEXT);
			if (i < 5) {
				boolean on = get(i);
				String s = on ? "ON" : "OFF";
				g.drawString(mc.font, s, px + pw - mc.font.width(s) - 8, ry + 4, on ? RuHud.RED : RuHud.DIM);
			}
		}

		if (press) {
			boolean onPanel = mouseX >= px && mouseX < px + pw && mouseY >= py && mouseY < py + ph;
			if (onPanel) {
				int i = (mouseY - py - 22) / rowH;
				if (mouseY >= py + 22 && i >= 0 && i < NAMES.length) click(i);
			} else {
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
		}
		if (down && dragging != null) {
			RuConfig.pos.put(dragging.id, new int[] {mouseX - dx, mouseY - dy});
		}
		if (!down && dragging != null) {
			dragging = null;
			RuConfig.save();
		}
	}
}

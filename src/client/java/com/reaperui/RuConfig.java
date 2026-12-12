package com.reaperui;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Saved settings: module on/off, colour theme, and where each HUD piece sits. */
public final class RuConfig {
	public static final Map<String, int[]> pos = new HashMap<>();
	private static final Map<String, Boolean> mods = new HashMap<>();
	public static int theme = 1;
	public static String discordId = "";
	private static final Map<String, Float> vals = new HashMap<>();

	// {id, label} and {default, min, max, step} for every adjustable setting
	private static final String[][] VAL_LABELS = {
		{"vm_x", "Left / right"}, {"vm_y", "Up / down"}, {"vm_z", "Forward / back"}, {"vm_scale", "Size"}, {"vm_rot", "Tilt"},
		{"swing_scale", "Swing size"}, {"swing_noequip", "No equip animation"}, {"aspect_ratio", "Aspect ratio"}
	};
	private static final float[][] VAL_DEFS = {
		{0f, -1f, 1f, 0.05f}, {0f, -1f, 1f, 0.05f}, {0f, -1f, 1f, 0.05f}, {1f, 0.3f, 1.5f, 0.05f}, {0f, -45f, 45f, 5f},
		{1f, 0f, 2f, 0.1f}, {0f, 0f, 1f, 1f}, {1.78f, 0.8f, 2.6f, 0.05f}
	};

	public static final String[] THEME_NAMES = {"White", "Purple", "Emerald", "Amethyst", "Orange", "Blue", "Aurora", "Neon", "Lava", "RGB"};
	private static final int[] THEME_COLORS = {
		0xFFC7CBD4, 0xFF8B5CF6, 0xFF10B981, 0xFF9B6BD0, 0xFFF97316, 0xFF3B82F6, 0xFF1FA67A, 0xFFD946A8, 0xFFE0341B, 0xFF22C55E
	};
	private static final String[] IDS = {"stats", "target", "armor", "totem", "pot"};

	private RuConfig() {}

	public static boolean on(String id) {
		Boolean b = mods.get(id);
		return b != null ? b : RuModules.defaultOn(id);
	}

	private static int vi(String id) {
		for (int i = 0; i < VAL_LABELS.length; i++) if (VAL_LABELS[i][0].equals(id)) return i;
		return 0;
	}

	public static float val(String id) {
		Float f = vals.get(id);
		return f != null ? f : VAL_DEFS[vi(id)][0];
	}

	public static String label(String id) {
		return VAL_LABELS[vi(id)][1];
	}

	public static void adjust(String id, int dir) {
		float[] d = VAL_DEFS[vi(id)];
		float v = val(id) + dir * d[3];
		v = Math.round(v / d[3]) * d[3];
		vals.put(id, Math.max(d[1], Math.min(d[2], v)));
	}

	/** The adjustable settings of a module, or null if it has none. */
	public static String[] settingsFor(String module) {
		switch (module) {
			case "viewmodel": return new String[] {"vm_x", "vm_y", "vm_z", "vm_scale", "vm_rot"};
			case "swinganimation": return new String[] {"swing_scale", "swing_noequip"};
			case "aspectratio": return new String[] {"aspect_ratio"};
			default: return null;
		}
	}

	public static void toggle(String id) {
		mods.put(id, !on(id));
	}

	/** Current theme colour. The RGB theme cycles through the rainbow. */
	public static int accent() {
		if (theme == 9) return hsv((System.currentTimeMillis() % 6000L) / 6000f);
		return THEME_COLORS[theme];
	}

	/** Colour shown on the theme's swatch in the menu. */
	public static int swatch(int i) {
		return i == 9 ? hsv((System.currentTimeMillis() % 6000L) / 6000f) : THEME_COLORS[i];
	}

	/** Same colour with a different transparency (alpha 0-255). */
	public static int tint(int rgb, int alpha) {
		return (alpha << 24) | (rgb & 0x00FFFFFF);
	}

	private static int hsv(float h) {
		float s = 0.75f, v = 1f;
		int i = (int) (h * 6);
		float f = h * 6 - i;
		float p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
		float r, g, b;
		switch (i % 6) {
			case 0: r = v; g = t; b = p; break;
			case 1: r = q; g = v; b = p; break;
			case 2: r = p; g = v; b = t; break;
			case 3: r = p; g = q; b = v; break;
			case 4: r = t; g = p; b = v; break;
			default: r = v; g = p; b = q; break;
		}
		return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("reaperui.properties");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) return;
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(f)) {
			p.load(r);
		} catch (IOException e) {
			return;
		}
		for (String id : RuModules.allIds()) {
			String v = p.getProperty("mod." + id);
			if (v != null) mods.put(id, Boolean.parseBoolean(v));
		}
		discordId = p.getProperty("discordClientId", "").trim();
		for (String[] vl : VAL_LABELS) {
			String v = p.getProperty("val." + vl[0]);
			if (v == null) continue;
			try {
				vals.put(vl[0], Float.parseFloat(v.trim()));
			} catch (NumberFormatException ignored) {
			}
		}
		try {
			theme = Math.max(0, Math.min(THEME_COLORS.length - 1, Integer.parseInt(p.getProperty("theme", "1").trim())));
		} catch (NumberFormatException ignored) {
			theme = 1;
		}
		for (String id : IDS) {
			String v = p.getProperty("pos." + id);
			if (v == null) continue;
			String[] s = v.split(",");
			try {
				pos.put(id, new int[] {Integer.parseInt(s[0].trim()), Integer.parseInt(s[1].trim())});
			} catch (RuntimeException ignored) {
			}
		}
	}

	public static void save() {
		Properties p = new Properties();
		for (String id : RuModules.allIds()) p.setProperty("mod." + id, String.valueOf(on(id)));
		p.setProperty("theme", String.valueOf(theme));
		p.setProperty("discordClientId", discordId);
		for (String[] vl : VAL_LABELS) p.setProperty("val." + vl[0], String.valueOf(val(vl[0])));
		for (Map.Entry<String, int[]> e : pos.entrySet()) {
			p.setProperty("pos." + e.getKey(), e.getValue()[0] + "," + e.getValue()[1]);
		}
		try (Writer w = Files.newBufferedWriter(file())) {
			p.store(w, "Reaper UI settings");
		} catch (IOException ignored) {
		}
	}

	public static void resetLayout() {
		pos.clear();
		save();
	}
}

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

/** Saved settings: which HUD pieces are on, and where each one sits. */
public final class RuConfig {
	public static boolean stats = true, target = true, armor = true, totems = true, fog = false;
	public static final Map<String, int[]> pos = new HashMap<>();
	private static final String[] IDS = {"stats", "target", "armor", "totem"};

	private RuConfig() {}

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
		stats = Boolean.parseBoolean(p.getProperty("stats", "true"));
		target = Boolean.parseBoolean(p.getProperty("target", "true"));
		armor = Boolean.parseBoolean(p.getProperty("armor", "true"));
		totems = Boolean.parseBoolean(p.getProperty("totems", "true"));
		fog = Boolean.parseBoolean(p.getProperty("fog", "false"));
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
		p.setProperty("stats", String.valueOf(stats));
		p.setProperty("target", String.valueOf(target));
		p.setProperty("armor", String.valueOf(armor));
		p.setProperty("totems", String.valueOf(totems));
		p.setProperty("fog", String.valueOf(fog));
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

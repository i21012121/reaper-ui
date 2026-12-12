package com.reaperui;

/** The list of modules shown in the menu: {id, label, small hint}. */
final class RuModules {
	static final String[][] RENDER = {
		{"fullbright", "Fullbright", ""},
		{"crosshair", "Crosshair", ""},
		{"targetesp", "TargetEsp", ""},
		{"chinahat", "ChinaHat", "third person"},
		{"jumpcircle", "JumpCircle", ""},
		{"trails", "Trails", ""},
		{"snow", "Snow", ""},
		{"hitbubbles", "HitBubbles", ""},
		{"damageparticles", "DamageParticles", ""},
		{"zoom", "Zoom", "hold C"},
		{"customfog", "CustomFog", "screen haze"},
		{"viewmodel", "ViewModel", "right-click: set"},
		{"swinganimation", "SwingAnimation", "right-click: set"},
		{"aspectratio", "AspectRatio", "right-click: set"},
		{"itemphysic", "ItemPhysic", ""},
		{"outline", "PanelOutline", ""}
	};

	static final String[][] UTILITY = {
		{"watermark", "Watermark", ""},
		{"targethud", "TargetHUD", ""},
		{"armorhud", "ArmorHUD", ""},
		{"totemcounter", "TotemCounter", ""},
		{"potions", "Potions", ""},
		{"autosprint", "AutoSprint", ""},
		{"hitsound", "HitSound", ""},
		{"autorespawn", "AutoRespawn", ""},
		{"discordrpc", "DiscordRPC", "needs app ID"}
	};

	private RuModules() {}

	static boolean defaultOn(String id) {
		switch (id) {
			case "watermark":
			case "targethud":
			case "armorhud":
			case "totemcounter":
			case "potions":
				return true;
			default:
				return false;
		}
	}

	static String[] allIds() {
		String[] out = new String[RENDER.length + UTILITY.length];
		int n = 0;
		for (String[] m : RENDER) out[n++] = m[0];
		for (String[] m : UTILITY) out[n++] = m[0];
		return out;
	}
}

package dev.ray;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class CompassModule extends HudModule {
	private static final String[] DIRS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	public CompassModule(int ox, int oy) {
		super("compass", "Compass", "World", false, TL, ox, oy);
	}

	@Override
	public boolean prepare(MinecraftClient mc, TextRenderer tr, boolean editing) {
		w = opt("width");
		h = 14;
		return true;
	}

	@Override
	public void draw(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
		int accent = accentColor();
		drawBg(ctx, x, y, w, h);
		if (accentBar()) ctx.fill(x + 3, y, x + w - 3, y + 1, accent);
		double heading = (((mc.player.getYaw() + 180.0) % 360.0) + 360.0) % 360.0;
		// small tick every 15 degrees, so you can read how far you are from a direction
		for (int deg = 0; deg < 360; deg += 15) {
			double diff = ((deg - heading + 540.0) % 360.0) - 180.0;
			if (Math.abs(diff) > 66.0 || deg % 45 == 0) continue;
			int px = x + w / 2 + (int) (diff * (w / 2.0) / 70.0);
			float edge = (float) Math.max(0.0, 1.0 - Math.abs(diff) / 66.0);
			ctx.fill(px, y + h - 4, px + 1, y + h - 2, Theme.fade(textColor(), 0.35f * edge));
		}
		for (int i = 0; i < DIRS.length; i++) {
			double diff = ((i * 45.0 - heading + 540.0) % 360.0) - 180.0;
			if (Math.abs(diff) > 70.0) continue;
			int px = x + w / 2 + (int) (diff * (w / 2.0) / 70.0);
			String d = DIRS[i];
			float edge = (float) Math.max(0.0, Math.min(1.0, (70.0 - Math.abs(diff)) / 22.0)); // names fade out toward the ends
			int base = i % 2 == 0 ? textColor() : Theme.fade(textColor(), 0.7f);
			int col = i == 0 ? Theme.mix(base, 0xFFFF6B6B, 0.7f) : base; // north is red
			drawText(ctx, tr, d, px - ClientFont.width(tr, d) / 2, y + 3, Theme.fade(col, edge));
		}
		ctx.fill(x + w / 2 - 1, y + h - 3, x + w / 2 + 2, y + h - 2, accent);
		ctx.fill(x + w / 2, y + h - 2, x + w / 2 + 1, y + h - 1, accent);
	}
}

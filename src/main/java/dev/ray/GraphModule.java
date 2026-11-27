package dev.ray;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.function.Function;

/** A small live bar graph (used for FPS and ping). */
public class GraphModule extends HudModule {
	private final Function<MinecraftClient, Integer> value;
	private final String label;
	private final int floorMax;
	private final int[] hist = new int[40];
	private int idx = 0, current = 0;
	private long last = 0;

	public GraphModule(String id, String name, String category, boolean defaultOn, int anchor, int ox, int oy,
					   String label, int floorMax, Function<MinecraftClient, Integer> value) {
		super(id, name, category, defaultOn, anchor, ox, oy);
		this.label = label;
		this.floorMax = floorMax;
		this.value = value;
	}

	@Override
	public boolean prepare(MinecraftClient mc, TextRenderer tr, boolean editing) {
		long now = System.currentTimeMillis();
		current = value.apply(mc);
		if (now - last >= 250L) {
			last = now;
			hist[idx] = current;
			idx = (idx + 1) % hist.length;
		}
		w = hist.length * 2 + 8;
		h = opt("height");
		return true;
	}

	@Override
	public void draw(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
		int accent = accentColor();
		drawBg(ctx, x, y, w, h);
		drawAccentBar(ctx, x, y, h);
		int max = floorMax;
		for (int v : hist) max = Math.max(max, v);
		int area = Math.max(8, h - 16);
		int base = y + h - 4;
		ctx.fill(x + 4, base, x + w - 4, base + 1, Theme.fade(0xFFFFFFFF, 0.14f)); // baseline
		for (int i = 0; i < hist.length; i++) {
			int v = hist[(idx + i) % hist.length];
			int bar = Math.max(0, Math.min(area, v * area / max));
			if (bar <= 0) continue;
			int bx = x + 4 + i * 2;
			float age = i / (float) (hist.length - 1); // older bars on the left fade out, the newest is brightest
			ctx.fillGradient(bx, base - bar, bx + 1, base, Theme.fade(accent, 0.35f + 0.65f * age), Theme.fade(accent, 0.12f + 0.2f * age));
		}
		drawText(ctx, tr, label + " " + current, x + 6, y + 2, textColor());
	}
}

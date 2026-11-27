package dev.ray;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;

/** Name, distance and health of the mob or player you are looking at. */
public class TargetInfoModule extends HudModule {
	private String line1 = "", line2 = "";
	private float ratio = 1.0f;
	private boolean bar;

	public TargetInfoModule() {
		super("targetinfo", "Target Info", "PvP", false, MR, 4, -100);
	}

	@Override
	public boolean prepare(MinecraftClient mc, TextRenderer tr, boolean editing) {
		bar = opt("bar") == 1;
		boolean dist = opt("dist") == 1;
		String name;
		float hp, max;
		double d;
		if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity le) {
			name = le.getName().getString();
			hp = le.getHealth();
			max = Math.max(1.0f, le.getMaxHealth());
			d = mc.player.distanceTo(le);
		} else {
			if (!editing) return false;
			name = "Target Info";
			hp = 20.0f;
			max = 20.0f;
			d = 3.2;
		}
		line1 = name + (dist ? String.format("  %.1fm", d) : "");
		line2 = String.format("HP %.1f / %.1f", hp, max);
		ratio = Math.max(0.0f, Math.min(1.0f, hp / max));
		w = Math.max(84, Math.max(ClientFont.width(tr, line1), ClientFont.width(tr, line2)) + 14);
		h = 25 + (bar ? 6 : 0);
		return true;
	}

	@Override
	public void draw(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
		drawBg(ctx, x, y, w, h);
		drawAccentBar(ctx, x, y, h);
		int tx = x + (accentBar() ? 7 : 6);
		drawText(ctx, tr, line1, tx, y + 3, textColor());
		drawText(ctx, tr, line2, tx, y + 14, Theme.fade(textColor(), 0.7f));
		if (bar) {
			int bx = tx, bw = w - (tx - x) - 5, by = y + h - 6;
			roundFill(ctx, bx, by, bw, 3, 1, 0x66000000);
			// green when healthy, through amber, to red when low
			int col = ratio > 0.5f ? Theme.mix(0xFFF2B84B, 0xFF4ADE9A, (ratio - 0.5f) * 2f) : Theme.mix(0xFFFF5D6C, 0xFFF2B84B, ratio * 2f);
			roundFill(ctx, bx, by, Math.max(ratio > 0f ? 2 : 0, Math.round(bw * ratio)), 3, 1, col);
		}
	}
}

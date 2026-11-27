package dev.ray;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;
import java.util.function.Function;

public class TextModule extends HudModule {
	private final Function<MinecraftClient, List<String>> source;
	private List<String> lines = List.of();

	public TextModule(String id, String name, String category, boolean defaultOn, int anchor, int ox, int oy,
					  Function<MinecraftClient, List<String>> source) {
		super(id, name, category, defaultOn, anchor, ox, oy);
		this.source = source;
	}

	private long lastUpdate = 0L;
	private boolean lastVisible = true;
	private List<String> lastSource = null;

	/** The text is re-read about ten times a second (plenty for numbers you read), and its width only when it changed. */
	@Override
	public boolean prepare(MinecraftClient mc, TextRenderer tr, boolean editing) {
		long now = System.currentTimeMillis();
		if (editing || now - lastUpdate >= 100L || lastSource == null) {
			lastUpdate = now;
			List<String> l = source.apply(mc);
			boolean visible = l != null && !l.isEmpty();
			if (!visible) {
				lastVisible = false;
				if (!editing) return false;
				l = List.of(name);
			} else {
				lastVisible = true;
			}
			if (!l.equals(lastSource)) {
				lastSource = l;
				lines = l;
				int mw = 0;
				for (String s : l) mw = Math.max(mw, ClientFont.width(tr, s));
				w = mw + 12;
				h = l.size() * 12 + 1;
			}
			return true;
		}
		return lastVisible;
	}

	/** First line of the live value, for the preview on the menu tiles (null if there is nothing to show). */
	@Override
	public String preview(MinecraftClient mc) {
		try {
			List<String> l = source.apply(mc);
			return l == null || l.isEmpty() ? null : l.get(0);
		} catch (Throwable t) {
			return null;
		}
	}

	@Override
	public void draw(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
		// one continuous panel and one accent bar for the whole module (no stripes between its lines)
		drawBg(ctx, x, y, w, h);
		drawAccentBar(ctx, x, y, h);
		int text = textColor();
		int dim = Theme.fade(text, 0.62f);
		int tx = x + (accentBar() ? 7 : 6);
		int yy = y + 2;
		for (int i = 0, n = lines.size(); i < n; i++) {
			String line = lines.get(i);
			int split = line.indexOf(": ");
			if (split > 0 && split < line.length() - 2) {
				// "FPS: 60": the label is quieter than the value, so the number is what you read at a glance
				String label = line.substring(0, split + 1), value = line.substring(split + 2);
				drawText(ctx, tr, label, tx, yy + 1, dim);
				drawText(ctx, tr, value, tx + ClientFont.width(tr, label + " "), yy + 1, text);
			} else {
				drawText(ctx, tr, line, tx, yy + 1, text);
			}
			yy += 12;
		}
	}
}

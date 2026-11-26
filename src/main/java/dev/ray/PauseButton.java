package dev.ray;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The pause (Esc) menu, Ray style.
 *
 * Minecraft's own buttons keep doing their own jobs (so every version and language still works); this class only
 * re-lays them out: Back to Game on top, the vanilla grid in the middle, a Ray Client button (HUD and mods), and the
 * leave button at the bottom, all inside one card with a Ray header. The whole thing is centred and shrinks its
 * spacing to fit small windows / large GUI scales, which the old layout (extra button appended below vanilla's) did not.
 *
 * The card is drawn by {@link MenuButtons} just before the first button of the frame, i.e. after Minecraft has drawn
 * its dim/blur background (drawing it earlier, as before, left it dimmed and blurred under that background).
 */
public final class PauseButton {
	private static final Ui UI = new Ui();

	/** Card rectangle of the pause screen that is open now, and the button that is drawn first (it draws the card). */
	private static int cardX, cardY, cardW, cardH, headerH, firstKey;
	private static boolean cardReady = false;

	private PauseButton() {}

	// ---------- button roles (by translation key, so other languages work; English text is the fallback) ----------

	private static String key(Text t) {
		try {
			if (t.getContent() instanceof TranslatableTextContent tc) return tc.getKey();
		} catch (Throwable ignored) {
			// fall through to the text check
		}
		return "";
	}

	public static boolean isBack(Text t) {
		return "menu.returnToGame".equals(key(t)) || t.getString().equals("Back to Game");
	}

	public static boolean isLeave(Text t) {
		String k = key(t), s = t.getString();
		return "menu.returnToMenu".equals(k) || "menu.disconnect".equals(k)
			|| s.startsWith("Save and Quit") || s.startsWith("Disconnect") || s.startsWith("Quit");
	}

	public static boolean isRay(Text t) {
		return t.getString().equals("Ray Client");
	}

	// ---------- layout ----------

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, sw, sh) -> {
			if (!(screen instanceof GameMenuScreen)) return;
			cardReady = false;
			List<ClickableWidget> all = new ArrayList<>(Screens.getButtons(screen));
			if (all.isEmpty()) return;

			ButtonWidget ray = ButtonWidget.builder(Text.literal("Ray Client"), b -> client.setScreen(new HudEditorScreen()))
				.dimensions(sw / 2 - 100, sh - 24, 200, 20)
				.build();
			Screens.getButtons(screen).add(ray);

			if (!RayConfig.get().styledMenuButtons) {
				// plain mode: leave vanilla's layout alone and put the button under it
				int bottom = 0, left = sw / 2 - 102, right = sw / 2 + 102;
				for (ClickableWidget w : all) {
					bottom = Math.max(bottom, w.getY() + w.getHeight());
					left = Math.min(left, w.getX());
					right = Math.max(right, w.getX() + w.getWidth());
				}
				ray.setX(left);
				ray.setY(Math.min(bottom + 6, sh - 24));
				ray.setWidth(right - left);
				return;
			}

			// buttons in drawing order: the first one draws the card
			List<ClickableWidget> btns = new ArrayList<>();
			firstKey = 0;
			for (ClickableWidget w : all) {
				if (w instanceof PressableWidget) {
					if (firstKey == 0) firstKey = System.identityHashCode(w);
					btns.add(w);
				} else {
					w.setY(-300); // the vanilla "Game Menu" title: the card has its own header
				}
			}
			if (btns.isEmpty()) return;
			if (firstKey == 0) firstKey = System.identityHashCode(ray);

			// rows = buttons that share a y, left to right
			btns.sort(Comparator.comparingInt((ClickableWidget w) -> w.getY()).thenComparingInt(w -> w.getX()));
			List<List<ClickableWidget>> rows = new ArrayList<>();
			int lastY = Integer.MIN_VALUE;
			for (ClickableWidget w : btns) {
				if (rows.isEmpty() || Math.abs(w.getY() - lastY) > 2) {
					rows.add(new ArrayList<>());
					lastY = w.getY();
				}
				rows.get(rows.size() - 1).add(w);
			}

			List<ClickableWidget> back = null, leave = null;
			for (List<ClickableWidget> row : rows) {
				for (ClickableWidget w : row) {
					if (back == null && isBack(w.getMessage())) back = row;
					if (leave == null && isLeave(w.getMessage())) leave = row;
				}
			}
			if (back == null) back = rows.get(0);
			if (leave == null) leave = rows.get(rows.size() - 1);
			List<List<ClickableWidget>> mid = new ArrayList<>(rows);
			mid.remove(back);
			if (leave != back) mid.remove(leave);

			// blocks of rows: back / vanilla grid / Ray / leave
			List<List<List<ClickableWidget>>> blocks = new ArrayList<>();
			List<List<ClickableWidget>> bBack = new ArrayList<>();
			bBack.add(back);
			blocks.add(bBack);
			if (!mid.isEmpty()) blocks.add(mid);
			List<List<ClickableWidget>> bRay = new ArrayList<>();
			List<ClickableWidget> rayRow = new ArrayList<>();
			rayRow.add(ray);
			bRay.add(rayRow);
			blocks.add(bRay);
			if (leave != back) {
				List<List<ClickableWidget>> bLeave = new ArrayList<>();
				bLeave.add(leave);
				blocks.add(bLeave);
			}

			int pad = 12, gap = 4, sg = 8, head = 34;
			int content = measure(blocks, gap, sg);
			int total = pad + head + 10 + content + pad;
			if (total > sh - 8) { // small window or big GUI scale: tighter spacing, no header
				pad = 6;
				gap = 2;
				sg = 4;
				head = 0;
				content = measure(blocks, gap, sg);
				total = pad + content + pad;
			}
			int iw = Math.max(120, Math.min(216, sw - 2 * pad - 8));
			int x0 = (sw - iw) / 2;
			int top = Math.max(4, (sh - total) / 2);
			int y = top + pad + (head > 0 ? head + 10 : 0);
			for (int b = 0; b < blocks.size(); b++) {
				List<List<ClickableWidget>> block = blocks.get(b);
				for (int r = 0; r < block.size(); r++) {
					List<ClickableWidget> row = block.get(r);
					int n = row.size(), rowH = 0;
					int cw = (iw - (n - 1) * 4) / n;
					for (int i = 0; i < n; i++) {
						ClickableWidget w = row.get(i);
						w.setX(x0 + i * (cw + 4));
						w.setY(y);
						w.setWidth(i == n - 1 ? iw - (n - 1) * (cw + 4) : cw);
						rowH = Math.max(rowH, w.getHeight());
					}
					y += rowH + (r < block.size() - 1 ? gap : 0);
				}
				y += sg;
			}
			cardX = x0 - pad;
			cardY = top;
			cardW = iw + 2 * pad;
			cardH = total;
			headerH = head;
			cardReady = true;
		});
	}

	private static int measure(List<List<List<ClickableWidget>>> blocks, int gap, int sg) {
		int h = 0;
		for (int b = 0; b < blocks.size(); b++) {
			List<List<ClickableWidget>> block = blocks.get(b);
			for (int r = 0; r < block.size(); r++) {
				int rowH = 0;
				for (ClickableWidget w : block.get(r)) rowH = Math.max(rowH, w.getHeight());
				h += rowH + (r < block.size() - 1 ? gap : 0);
			}
			if (b < blocks.size() - 1) h += sg;
		}
		return h;
	}

	// ---------- the card ----------

	/** True for the button that should draw the card (the first one drawn each frame). */
	static boolean drawsCard(int key) {
		return cardReady && key == firstKey;
	}

	static void drawCard(DrawContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		UI.begin(ctx, mc.textRenderer, -1, -1);
		UI.surface(cardX, cardY, cardW, cardH, 12);
		if (headerH <= 0) return;
		int pad = 12, lh = 18, hy = cardY + 8;
		Logo.draw(ctx, cardX + pad, hy, lh, 1f);
		UI.trackedHead("RAY CLIENT", cardX + pad + Logo.width(lh) + 8, hy + 5, 0xFFFFFFFF, 2);
		String state = mc.isInSingleplayer() ? "PAUSED" : "MENU"; // on a server the game keeps running
		UI.tracked(state, cardX + cardW - pad - UI.trackedWidth(state, 1, false), hy + 6, Theme.MUTE, 1);
		UI.rect(cardX + 1, cardY + headerH - 2, cardW - 2, 1, Theme.LINE);
		// a short accent underline on the left of the divider ties the header to the accent colour
		UI.rect(cardX + pad, cardY + headerH - 2, 28, 1, Theme.accent());
		UI.beam(cardX + 1, cardY + headerH - 2, cardW - 2, Theme.accent());
	}
}

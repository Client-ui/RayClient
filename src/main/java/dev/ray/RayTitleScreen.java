package dev.ray;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Ray Client's main menu: one centred composition.
 *
 *   backdrop  a fan of slow light rays and a soft glow behind the logo (they drift with the mouse)
 *   hero      the big logo, the RAY CLIENT wordmark, a greeting and a line of status
 *   menu      Singleplayer (accent), Multiplayer, and a row of four tiles: Mods, Profiles, Options, Quit
 *   footer    version and update link on the left, a rotating tip in the middle, the Mojang note on the right
 *
 * It replaces the vanilla title screen (see MinecraftClientMixin) and can be switched off in the Client category.
 */
public class RayTitleScreen extends Screen {
	private static final String MC_VERSION = VersionGuard.detected();
	private static final String[] TIPS = {
		"Press Right Shift in a world to edit your HUD",
		"Drag modules around in the HUD editor, they snap to each other",
		"Profiles save your whole setup so you can swap in one click",
		"Right-click a module in the HUD editor for its settings",
		"Pick an accent colour in the Mods menu to change the whole look"
	};

	private final Ui ui = new Ui();
	private final long born = System.currentTimeMillis();
	private float parX = 0f, parY = 0f;
	private long statAt = 0L;
	private int modsOn = 0;

	public RayTitleScreen() {
		super(Text.literal("Ray Client"));
	}

	@Override
	protected void init() {
		ui.reset();
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	/** A smooth elliptical glow: vertical gradient slabs whose strength follows a bell curve (no visible steps). */
	private void glow(DrawContext ctx, int cx, int cy, int rx, int ry, int color, float alpha) {
		int rgb = color & 0xFFFFFF;
		for (int x = cx - rx; x < cx + rx; x += 5) {
			float dx = (x + 2.5f - cx) / rx;
			float k = (float) Math.exp(-dx * dx * 3.2f);
			int hh = Math.round(ry * (float) Math.sqrt(Math.max(0f, 1f - dx * dx)));
			int c = Theme.fade(0xFF000000 | rgb, alpha * k);
			ctx.fillGradient(x, cy - hh, x + 5, cy, rgb, c);
			ctx.fillGradient(x, cy, x + 5, cy + hh, c, rgb);
		}
	}

	/**
	 * Light rays that fan out from (ox, oy). Each is a long, thin, rotated strip that fades along its length, drawn as
	 * three nested widths so its edges are soft. About 30 fills in all.
	 */
	private void rays(DrawContext ctx, int ox, int oy, int len, float t, float shift, float alpha) {
		final int count = 11;
		for (int i = 0; i < count; i++) {
			float f = i / (float) (count - 1);
			// directions sweep the lower half-plane and a little above the horizon, swaying slowly
			float dir = (float) Math.toRadians(-18 + 216 * f) + 0.05f * (float) Math.sin(t * 0.25f + i * 1.7f) + shift * 0.0015f;
			float pulse = 0.55f + 0.45f * (float) Math.sin(t * 0.45f + i * 2.1f);
			float centre = 1f - Math.abs(f - 0.5f) * 1.2f;
			float a = alpha * (0.05f + 0.10f * pulse) * centre;
			int hw = 3 + (i * 7 % 5) * 2;
			int col = Theme.mix(Theme.accent(), 0xFFFFD9A8, 0.15f + 0.35f * pulse);
			Gfx.push(ctx);
			Gfx.translate(ctx, (float) ox, (float) oy);
			Gfx.rotate(ctx, dir - (float) (Math.PI / 2.0));
			for (int k = 3; k >= 1; k--) {
				int w = hw * k;
				ctx.fillGradient(-w, 0, w, len, Theme.fade(col, a / k), Theme.fade(col, 0f));
			}
			Gfx.pop(ctx);
		}
	}

	/** Dust floating up through the rays: small specks that drift, sway and twinkle. */
	private void motes(DrawContext ctx, int vw, int vh, float t, float px, float py, float alpha) {
		final int count = 30;
		for (int i = 0; i < count; i++) {
			int h = (int) (((i + 1) * 2654435761L >>> 8) & 0xFFFFF); // a fixed pseudo-random number per mote
			float fx = (h % 1000) / 1000f, speed = 5f + (h / 7 % 100) / 100f * 9f, ph = (h / 13 % 1000) / 1000f;
			float cycle = vh + 24f;
			float y = vh + 8f - ((t * speed + ph * cycle) % cycle);
			float x = fx * vw + (float) Math.sin(t * 0.6f + i * 1.3f) * 7f + px * (4f + i % 5 * 3f);
			float tw = 0.45f + 0.55f * (float) Math.sin(t * 1.4f + i * 2.7f);
			float edge = Math.min(1f, Math.min(y / 40f, (vh - y) / 40f));
			float a = alpha * 0.55f * Math.max(0f, tw) * Math.max(0f, edge);
			if (a < 0.02f) continue;
			int size = i % 4 == 0 ? 2 : 1;
			int col = Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.35f + (i % 3) * 0.2f);
			ctx.fill(Math.round(x), Math.round(y + py * (3f + i % 4 * 2f)), Math.round(x) + size, Math.round(y + py * (3f + i % 4 * 2f)) + size, Theme.fade(col, a));
		}
	}

	/** One button of the menu. kind: 0 = accent (main action), 1 = card, 2 = card that turns red on hover. */
	private void button(String id, int x, int y, int w, int h, String label, int kind, int delayMs, Runnable action) {
		float ap = ui.appear(id, delayMs);
		if (ap < 0.02f) return;
		y += Math.round((1f - ap) * 10f);
		boolean hov = ui.over(x, y, w, h);
		float hv = ui.anim(id + "h", hov);
		float pr = ui.anim(id + "p", ui.held(x, y, w, h));
		int yy = y + Math.round(pr);
		int r = 8;
		if (kind == 0) {
			ui.rrect(x, yy, w, h, r, Theme.fade(Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.10f * hv), ap));
			ui.spot(x, yy, w, h, hv * ap * 0.8f, 0xFFFFFFFF);
			ui.rect(x + r, yy, w - 2 * r, 1, Theme.fade(0xFFFFFFFF, 0.35f * ap));
			ui.headCenter(label, x + w / 2, yy + (h - 8) / 2, Theme.fade(Ui.onAccent(), ap));
			ui.chevron(x + w - 16 + Math.round(hv * 3f), yy + h / 2 - 2, Theme.fade(Ui.onAccent(), ap * (0.45f + 0.55f * hv)));
		} else {
			int edge = kind == 2 ? Theme.fade(Theme.BAD, 0.8f) : Theme.accent();
			ui.rrect(x, yy, w, h, r, Theme.fade(Theme.mix(Theme.CARD, kind == 2 ? Theme.fade(Theme.BAD, 0.16f) : Theme.CARD_HOVER, hv), ap));
			ui.spot(x, yy, w, h, hv * ap, kind == 2 ? Theme.BAD : Theme.accent());
			ui.ring(x, yy, w, h, r, Theme.fade(Theme.mix(Theme.LINE, edge, hv), ap));
			ui.center(label, x + w / 2, yy + (h - 8) / 2, Theme.fade(Theme.mix(0xFFE4E4E8, 0xFFFFFFFF, hv), ap));
			ui.chevron(x + w - 16 + Math.round(hv * 3f), yy + h / 2 - 2, Theme.fade(Theme.mix(Theme.MUTE, Theme.accent(), hv), ap));
		}
		ui.hit(id, x, y, w, h, action, null, null);
	}

	/** A small tile with a pixel icon above its label. icon: 0 mods, 1 profiles, 2 options, 3 quit. */
	private void tile(String id, int x, int y, int w, int h, String label, int icon, int delayMs, Runnable action) {
		float ap = ui.appear(id, delayMs);
		if (ap < 0.02f) return;
		y += Math.round((1f - ap) * 10f);
		boolean hov = ui.over(x, y, w, h);
		float hv = ui.anim(id + "h", hov);
		float pr = ui.anim(id + "p", ui.held(x, y, w, h));
		int yy = y + Math.round(pr);
		boolean danger = icon == 3;
		int tint = danger ? Theme.BAD : Theme.accent();
		ui.rrect(x, yy, w, h, 8, Theme.fade(Theme.mix(Theme.CARD, Theme.CARD_HOVER, hv), ap));
		ui.spot(x, yy, w, h, hv * ap, tint);
		ui.ring(x, yy, w, h, 8, Theme.fade(Theme.mix(Theme.LINE, tint, hv), ap));
		int ic = Theme.fade(Theme.mix(Theme.DIM, tint, hv), ap);
		int ix = x + w / 2, iy = yy + 8 - Math.round(hv);
		switch (icon) {
			case 0 -> ui.dotsIcon(ix - 4, iy, ic);
			case 1 -> ui.listIcon(ix - 4, iy + 1, ic);
			case 2 -> ui.gearIcon(ix - 3, iy, ic);
			default -> ui.closeIcon(ix - 3, iy, ic);
		}
		ui.center(ui.fit(label, w - 4), x + w / 2, yy + h - 14, Theme.fade(Theme.mix(Theme.MUTE, 0xFFFFFFFF, hv), ap));
		ui.hit(id, x, y, w, h, action, null, null);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		long now = System.currentTimeMillis();
		RayConfig cfg = RayConfig.get();

		float tx = (mouseX / (float) Math.max(1, width) - 0.5f) * 2f, ty = (mouseY / (float) Math.max(1, height) - 0.5f) * 2f;
		parX += (tx - parX) * 0.08f;
		parY += (ty - parY) * 0.08f;
		float px = cfg.uiAnimations ? parX : 0f, py = cfg.uiAnimations ? parY : 0f;
		Brand.backdrop(ctx, width, height, now, 1.0f, px, py);

		float sc = UiScale.fit(width, height, 560, 315, cfg.menuScale);
		ClientFont.scale = sc;
		int vw = UiScale.view(width, sc), vh = UiScale.view(height, sc);
		Gfx.push(ctx);
		Gfx.scale(ctx, sc, sc);
		ui.begin(ctx, textRenderer, UiScale.mouse(mouseX, sc), UiScale.mouse(mouseY, sc));

		int m = Math.max(14, Math.min(26, vw / 22));
		float t = now / 1000f;
		float intro = Theme.easeOutCubic(Math.min(1f, (now - born) / 900f));
		float heroAp = Theme.easeOutCubic(Math.min(1f, (now - born) / 700f));

		// geometry: everything is centred; the stack is hero + menu, centred vertically (a touch above the middle)
		int cx = vw / 2;
		int lh = Math.max(36, Math.min(54, vh / 6)); // logo height: leaves room for the tip and footer under the menu
		int bw = Math.max(180, Math.min(236, Math.round(vw * 0.46f)));
		int bh = 30, gap = 6, tileH = 34;
		int heroH = lh + 10 + 18 + 12 + 10; // logo, wordmark, greeting line
		int menuH = bh + gap + bh + gap + tileH;
		int top = Math.max(m + 18, (vh - (heroH + 18 + menuH)) / 2 - 4);
		int logoCy = top + lh / 2;

		// backdrop: glow and rays behind the logo, shifting a little with the mouse
		int ox = cx + Math.round(px * 8f), oy = logoCy + Math.round(py * 5f);
		glow(ctx, ox, oy, Math.round(vw * 0.42f), Math.round(vh * 0.40f), Theme.accent(), 0.26f * intro);
		rays(ctx, ox, oy, Math.round(vh * 1.05f), t, px * 40f, intro);
		if (cfg.uiAnimations) motes(ctx, vw, vh, t, px, py, intro);

		// brand mark, top left
		int sl = 14;
		Logo.draw(ctx, m, m - 1, sl, heroAp);
		ui.trackedHead("RAY CLIENT", m + Logo.width(sl) + 7, m + 2, Theme.fade(0xFFFFFFFF, heroAp * 0.85f), 2);

		// hero
		int slide = Math.round((1f - heroAp) * 12f);
		Logo.draw(ctx, cx - Logo.width(lh) / 2, top - slide, lh, heroAp);
		int wy = top + lh + 10;
		// big two-tone wordmark: RAY in white, CLIENT in the accent colour
		float ws = 2f;
		int wRay = Math.round(ui.headWidth("RAY") * ws), wCli = Math.round(ui.headWidth("CLIENT") * ws), wGap = Math.round(5 * ws);
		int wx = cx - (wRay + wGap + wCli) / 2;
		ui.scaledHead("RAY", wx, wy, ws, Theme.fade(0xFFFFFFFF, heroAp));
		ui.scaledHead("CLIENT", wx + wRay + wGap, wy, ws, Theme.fade(Theme.accent(), heroAp));

		if (now - statAt > 1000L) { // counting builds the module list, so do it once a second, not every frame
			statAt = now;
			int on = 0;
			for (Features.Card c : Features.cards()) if (c.on.getAsBoolean()) on++;
			modsOn = on;
		}
		int hour = java.time.LocalTime.now().getHour();
		String part = hour < 5 ? "Good night" : hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
		String user = client.getSession() != null ? client.getSession().getUsername() : "";
		String line = (user.isEmpty() ? part : part + ", " + user) + "   -   " + modsOn + (modsOn == 1 ? " module on" : " modules on");
		ui.center(ui.fit(line, vw - 2 * m), cx, wy + 28, Theme.fade(Theme.DIM, heroAp));

		// menu stack
		int bx = cx - bw / 2;
		int by = top + heroH + 18;
		button("sp", bx, by, bw, bh, "Singleplayer", 0, 250, () -> client.setScreen(new SelectWorldScreen(this)));
		button("mp", bx, by + bh + gap, bw, bh, "Multiplayer", 1, 330, () -> client.setScreen(new MultiplayerScreen(this)));
		int ty0 = by + 2 * (bh + gap), tg = 6, tw = (bw - 3 * tg) / 4;
		tile("tmods", bx, ty0, tw, tileH, "Mods", 0, 410, () -> {
			RayScreen.selectPage("MODS");
			client.setScreen(new RayScreen(this));
		});
		tile("tprof", bx + (tw + tg), ty0, tw, tileH, "Profiles", 1, 470, () -> {
			RayScreen.selectPage("PROFILES");
			client.setScreen(new RayScreen(this));
		});
		tile("topt", bx + 2 * (tw + tg), ty0, tw, tileH, "Options", 2, 530, () -> client.setScreen(new OptionsScreen(this, client.options)));
		tile("tquit", bx + 3 * (tw + tg), ty0, tw, tileH, "Quit", 3, 590, () -> client.scheduleStop());

		// update news: one quiet line at the top right
		Updater.State us = Updater.state;
		if (Updater.hasNews()) {
			float uAp = ui.appear("updbanner", 500);
			if (uAp > 0.02f) {
				String msg = us == Updater.State.AVAILABLE ? "Version " + Updater.latest + " is available"
					: us == Updater.State.DOWNLOADING ? "Downloading " + Updater.latest + "  " + Updater.progress + "%"
					: "Restart to finish updating to " + Updater.latest;
				String btn = us == Updater.State.AVAILABLE ? (Updater.canInstall() ? "Update" : "Open") : us == Updater.State.READY ? "Restart" : null;
				int ubw = ui.w(msg) + 26 + (btn != null ? ui.w(btn) + 24 : 0), ubh = 22;
				int ubx = vw - m - ubw, uy = m - 4 - Math.round((1f - uAp) * 14f);
				ui.rrect(ubx, uy, ubw, ubh, 7, Theme.fade(Theme.CARD, uAp));
				ui.ring(ubx, uy, ubw, ubh, 7, Theme.fade(Theme.accent(), 0.7f * uAp));
				ui.text(msg, ubx + 12, uy + 7, Theme.fade(0xFFFFFFFF, uAp));
				if (btn != null) {
					int bbw = ui.w(btn) + 14, bbx = ubx + ubw - bbw - 3;
					float hv = ui.anim("updbtn", ui.over(bbx, uy + 3, bbw, ubh - 6));
					ui.rrect(bbx, uy + 3, bbw, ubh - 6, 6, Theme.fade(Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.12f * hv), uAp));
					ui.center(btn, bbx + bbw / 2, uy + 7, Theme.fade(Ui.onAccent(), uAp));
					ui.hit("updbtn", bbx, uy + 3, bbw, ubh - 6, UpdateDialog::start, null, null);
				}
			}
		}

		// footer: version + update link (left), tip (centre), Mojang note (right)
		String label;
		Runnable action = null;
		switch (us) {
			case CHECKING -> label = "Checking for updates" + ".".repeat(1 + (int) ((now / 350L) % 3));
			case AVAILABLE -> {
				label = "Update to " + Updater.latest;
				action = UpdateDialog::start;
			}
			case DOWNLOADING -> {
				label = "Downloading " + Updater.progress + "%";
				action = UpdateDialog::start;
			}
			case READY -> {
				label = "Restart to update";
				action = UpdateDialog::start;
			}
			case ERROR -> {
				label = "Update check failed. Try again";
				action = Updater::checkNow;
			}
			default -> {
				label = "Check for updates";
				action = Updater::checkNow;
			}
		}
		String ver = "v" + RayClient.VERSION + "  -  Minecraft " + MC_VERSION;
		int ly = vh - 16;
		ui.text(ver, m, ly, Theme.fade(Theme.MUTE, intro));
		int lx = m + ui.w(ver) + 12;
		int lw = ui.w(label);
		boolean lhov = action != null && ui.over(lx - 2, ly - 3, lw + 4, 14);
		float lh2 = ui.anim("updlink", lhov);
		ui.text(label, lx, ly, Theme.fade(Theme.mix(us == Updater.State.ERROR ? 0xFFFF8A94 : Theme.MUTE, 0xFFFFFFFF, lh2), intro));
		if (lh2 > 0.02f) ui.rect(lx, ly + 9, Math.round(lw * lh2), 1, Theme.fade(0xFFFFFFFF, 0.5f * lh2));
		if (action != null) ui.hit("updlink", lx - 2, ly - 3, lw + 4, 14, action, null, null);

		String note = "Not affiliated with Mojang AB";
		ui.right(note, vw - m, ly, Theme.fade(Theme.MUTE, intro * 0.8f));

		// the tip sits just above the footer, fading in and out every few seconds
		long slot = (now - born) / 6500L;
		float within = ((now - born) % 6500L) / 6500f;
		float tipA = Math.min(1f, Math.min(within / 0.08f, (1f - within) / 0.08f)) * intro;
		String tip = "TIP  " + TIPS[(int) (slot % TIPS.length)];
		ui.center(ui.fit(tip, vw - 2 * m), cx, vh - 36, Theme.fade(Theme.DIM, 0.8f * tipA));

		UpdateDialog.render(ui, vw, vh);
		ui.poll();
		Gfx.pop(ctx);
	}
}

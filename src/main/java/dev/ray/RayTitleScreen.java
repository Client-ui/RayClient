package dev.ray;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Ray Client's main menu.
 *
 *   backdrop  three slow silk ribbons in the accent colours flowing across a deep, starry dark, with a soft glow behind
 *             the logo. Everything drifts a little with the mouse.
 *   left      the logo, a big two-tone "Ray Client" wordmark, a greeting, then the menu: a large accent
 *             Singleplayer button, a glass Multiplayer button, and four tiles (Mods, Profiles, Options, Quit)
 *   right     a glass overview card: how many modules are on, your playtime, and a rotating tip
 *   footer    version and update link on the left, the Mojang note on the right; update news top right
 *
 * It replaces the vanilla title screen (see MinecraftClientMixin) and can be switched off in the Client category.
 */
public class RayTitleScreen extends Screen {
	private static final String MC_VERSION = VersionGuard.detected();
	private static final String[] TIPS = {
		"Press Right Shift in a world to edit your HUD.",
		"Drag modules around in the HUD editor. They snap to each other.",
		"Profiles save your whole setup so you can swap in one click.",
		"Right-click a module in the HUD editor to open its settings.",
		"Pick an accent colour in the Mods menu to change the whole look.",
		"Turn on Lyrics, then play a song in Spotify to see it sung in time.",
		"Sky Lyrics scatters each word across the sky as it is sung."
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

	// ------------------------------------------------------------------ backdrop

	/** A smooth elliptical glow: vertical gradient slabs whose strength follows a bell curve (no visible steps). */
	private void glow(DrawContext ctx, int cx, int cy, int rx, int ry, int color, float alpha) {
		int rgb = color & 0xFFFFFF;
		final int step = 3;
		for (int x = cx - rx; x < cx + rx; x += step) {
			float dx = (x + step / 2f - cx) / rx;
			float k = (float) Math.exp(-dx * dx * 3.2f);
			int hh = Math.round(ry * (float) Math.sqrt(Math.max(0f, 1f - dx * dx)));
			int c = Theme.fade(0xFF000000 | rgb, alpha * k);
			ctx.fillGradient(x, cy - hh, x + step, cy, rgb, c);
			ctx.fillGradient(x, cy, x + step, cy + hh, c, rgb);
		}
	}

	/**
	 * One silk ribbon: a band that rises and falls across the screen like a slow wave, bright in the middle of its
	 * thickness and clear at both edges, fading out toward the left and right of the window.
	 */
	private void ribbon(DrawContext ctx, int vw, int vh, float t, float base, float amp, float freq, float speed, float phase,
						float thick, int color, float alpha, float shift) {
		final int step = Math.max(3, vw / 150);
		for (int x = 0; x < vw; x += step) {
			float u = (x + step / 2f) / vw;
			double wave = Math.sin(u * freq + t * speed + phase) * amp + Math.sin(u * freq * 2.3 + t * speed * 0.6 + phase * 1.7) * amp * 0.35;
			int yi = Math.round(vh * base + (float) wave + shift * (0.4f + u));
			float fall = (float) Math.sin(Math.PI * Math.min(1f, Math.max(0f, u)));
			float a = alpha * (0.15f + 0.85f * fall);
			int th = Math.max(3, Math.round(thick * (0.55f + 0.45f * fall)));
			ctx.fillGradient(x, yi - th, x + step, yi, Theme.fade(color, 0f), Theme.fade(color, a));
			ctx.fillGradient(x, yi, x + step, yi + th, Theme.fade(color, a), Theme.fade(color, 0f));
		}
	}

	/** Dust floating up through the scene: small specks that drift, sway and twinkle. */
	private void motes(DrawContext ctx, int vw, int vh, float t, float px, float py, float alpha) {
		final int count = 26;
		for (int i = 0; i < count; i++) {
			int h = (int) (((i + 1) * 2654435761L >>> 8) & 0xFFFFF);
			float fx = (h % 1000) / 1000f, speed = 4f + (h / 7 % 100) / 100f * 8f, ph = (h / 13 % 1000) / 1000f;
			float cycle = vh + 24f;
			float y = vh + 8f - ((t * speed + ph * cycle) % cycle);
			float x = fx * vw + (float) Math.sin(t * 0.6f + i * 1.3f) * 7f + px * (4f + i % 5 * 3f);
			float tw = 0.45f + 0.55f * (float) Math.sin(t * 1.4f + i * 2.7f);
			float edge = Math.min(1f, Math.min(y / 40f, (vh - y) / 40f));
			float a = alpha * 0.5f * Math.max(0f, tw) * Math.max(0f, edge);
			if (a < 0.02f) continue;
			int size = i % 4 == 0 ? 2 : 1;
			int col = Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.35f + (i % 3) * 0.2f);
			int xi = Math.round(x), yi = Math.round(y + py * (3f + i % 4 * 2f));
			ctx.fill(xi, yi, xi + size, yi + size, Theme.fade(col, a));
		}
	}

	// ------------------------------------------------------------------ controls

	/** The main action: a large accent button with a light top edge and an arrow that slides on hover. */
	private void primary(String id, int x, int y, int w, int h, String label, int delayMs, Runnable action) {
		float ap = ui.appear(id, delayMs);
		if (ap < 0.02f) return;
		y += Math.round((1f - ap) * 12f);
		float hv = ui.anim(id + "h", ui.over(x, y, w, h));
		float pr = ui.anim(id + "p", ui.held(x, y, w, h));
		int yy = y + Math.round(pr);
		int top = Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.14f + 0.08f * hv);
		int bot = Theme.mix(Theme.accent2(), Theme.accent(), 0.25f + 0.25f * hv);
		ui.rrectGrad(x, yy, w, h, 9, Theme.fade(top, ap), Theme.fade(bot, ap));
		ui.rect(x + 9, yy, w - 18, 1, Theme.fade(0xFFFFFFFF, 0.45f * ap));
		ui.spot(x, yy, w, h, hv * ap * 0.9f, 0xFFFFFFFF);
		int on = Ui.onAccent();
		ui.headText(label, x + 16, yy + (h - 8) / 2, Theme.fade(on, ap));
		int cx = x + w - 20, cy = yy + h / 2;
		ui.circle(cx, cy, 9, Theme.fade(0xFF000000, 0.14f * ap));
		ui.chevron(cx - 1 + Math.round(hv * 2f), cy - 2, Theme.fade(on, ap * (0.7f + 0.3f * hv)));
		ui.hit(id, x, y, w, h, action, null, null);
	}

	/** A glass button: dark, with a hairline that turns accent-coloured and a slim bar that grows in on the left when you point at it. */
	private void glass(String id, int x, int y, int w, int h, String label, int delayMs, Runnable action) {
		float ap = ui.appear(id, delayMs);
		if (ap < 0.02f) return;
		y += Math.round((1f - ap) * 12f);
		float hv = ui.anim(id + "h", ui.over(x, y, w, h));
		float pr = ui.anim(id + "p", ui.held(x, y, w, h));
		int yy = y + Math.round(pr);
		ui.rrect(x, yy, w, h, 9, Theme.fade(Theme.mix(0xCC141217, 0xE61B1920, hv), ap));
		ui.spot(x, yy, w, h, hv * ap, Theme.accent());
		ui.ring(x, yy, w, h, 9, Theme.fade(Theme.mix(Theme.LINE, Theme.accent(), hv * 0.85f), ap));
		int bar = Math.round((h - 14) * hv);
		if (bar > 1) ui.rrect(x + 1, yy + (h - bar) / 2, 2, bar, 1, Theme.fade(Theme.accent(), ap));
		ui.headText(label, x + 16, yy + (h - 8) / 2, Theme.fade(Theme.mix(0xFFD9D9DF, 0xFFFFFFFF, hv), ap));
		ui.chevron(x + w - 18 + Math.round(hv * 3f), yy + h / 2 - 2, Theme.fade(Theme.mix(Theme.MUTE, Theme.accent(), hv), ap));
		ui.hit(id, x, y, w, h, action, null, null);
	}

	/** A small square tile with an icon above its label. icon: 0 mods, 1 profiles, 2 options, 3 quit. */
	private void tile(String id, int x, int y, int w, int h, String label, int icon, int delayMs, Runnable action) {
		float ap = ui.appear(id, delayMs);
		if (ap < 0.02f) return;
		y += Math.round((1f - ap) * 12f);
		float hv = ui.anim(id + "h", ui.over(x, y, w, h));
		float pr = ui.anim(id + "p", ui.held(x, y, w, h));
		int yy = y + Math.round(pr);
		boolean danger = icon == 3;
		int tint = danger ? Theme.BAD : Theme.accent();
		ui.rrect(x, yy, w, h, 9, Theme.fade(Theme.mix(0xCC141217, 0xE61B1920, hv), ap));
		ui.spot(x, yy, w, h, hv * ap, tint);
		ui.ring(x, yy, w, h, 9, Theme.fade(Theme.mix(Theme.LINE, tint, hv * 0.85f), ap));
		int ic = Theme.fade(Theme.mix(Theme.DIM, tint, hv), ap);
		int ix = x + w / 2, iy = yy + 9 - Math.round(hv * 1.5f);
		switch (icon) {
			case 0 -> ui.dotsIcon(ix - 4, iy, ic);
			case 1 -> ui.listIcon(ix - 4, iy + 1, ic);
			case 2 -> ui.gearIcon(ix - 3, iy, ic);
			default -> ui.closeIcon(ix - 3, iy, ic);
		}
		ui.center(ui.fit(label, w - 4), x + w / 2, yy + h - 14, Theme.fade(Theme.mix(Theme.DIM, 0xFFFFFFFF, hv), ap));
		ui.hit(id, x, yy, w, h, action, null, null);
	}

	/** The overview card on the right: modules on, playtime, and a rotating tip. */
	private void overview(int x, int y, int w, int h, float ap, long now) {
		int accent = Theme.accent();
		ui.rrect(x, y, w, h, 11, Theme.fade(0xC40F0E13, ap));
		ui.ring(x, y, w, h, 11, Theme.fade(Theme.LINE, ap));
		ui.rect(x + 14, y, w - 28, 1, Theme.fade(accent, 0.55f * ap));

		int px = x + 14;
		ui.tracked("OVERVIEW", px, y + 14, Theme.fade(Theme.MUTE, ap), 1);

		ui.scaledHead(String.valueOf(modsOn), px, y + 28, 3f, Theme.fade(0xFFFFFFFF, ap));
		int numW = Math.round(ui.headWidth(String.valueOf(modsOn)) * 3f);
		ui.text(modsOn == 1 ? "module on" : "modules on", px + numW + 7, y + 44, Theme.fade(Theme.DIM, ap));

		ui.rect(px, y + 64, w - 28, 1, Theme.fade(Theme.LINE, ap));

		long secs = RayConfig.get().totalSeconds;
		String played = secs >= 3600 ? (secs / 3600) + "h " + ((secs % 3600) / 60) + "m" : (secs / 60) + "m";
		ui.text("Playtime", px, y + 74, Theme.fade(Theme.MUTE, ap));
		ui.right(played, x + w - 14, y + 74, Theme.fade(0xFFE4E4E8, ap));
		ui.text("Accent", px, y + 88, Theme.fade(Theme.MUTE, ap));
		ui.rrect(x + w - 14 - 22, y + 89, 22, 6, 3, Theme.fade(accent, ap));
		ui.rrect(x + w - 14 - 22, y + 89, 11, 6, 3, Theme.fade(Theme.accent2(), ap));

		// the tip: wrapped, fading in and out every few seconds
		long slot = (now - born) / 7000L;
		float within = ((now - born) % 7000L) / 7000f;
		float tipA = Math.min(1f, Math.min(within / 0.08f, (1f - within) / 0.08f)) * ap;
		ui.rect(px, y + 106, w - 28, 1, Theme.fade(Theme.LINE, ap));
		ui.tracked("TIP", px, y + 116, Theme.fade(accent, 0.9f * ap), 1);
		List<String> lines = ui.wrap(TIPS[(int) (slot % TIPS.length)], w - 28);
		int ty = y + 129;
		for (int i = 0; i < lines.size() && i < 4; i++) {
			ui.text(lines.get(i), px, ty, Theme.fade(Theme.DIM, tipA));
			ty += 11;
		}
	}

	// ------------------------------------------------------------------ frame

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
		float t = cfg.uiAnimations ? now / 1000f : 4f;
		float intro = Theme.easeOutCubic(Math.min(1f, (now - born) / 900f));
		float heroAp = Theme.easeOutCubic(Math.min(1f, (now - born) / 700f));

		// ---- geometry ----
		boolean roomy = vh >= 330 && vw >= 520;
		int lh = roomy ? 40 : 32;                       // logo height
		float ws = roomy ? 3f : 2f;                     // wordmark scale
		int wordH = Math.round(10 * ws) + 4;
		int bhMain = roomy ? 36 : 32, bhGlass = roomy ? 32 : 28, tileH = roomy ? 44 : 38, gap = 8;
		int colW = Math.max(190, Math.min(260, Math.round(vw * 0.42f)));
		int heroH = lh + 12 + wordH + 8 + 12;
		int menuH = bhMain + gap + bhGlass + gap + tileH;
		boolean card = vw >= 470 && vh >= 290;
		int top = Math.max(m + 16, (vh - (heroH + 20 + menuH)) / 2 - 4);
		int left = card ? Math.max(m, Math.round(vw * 0.09f)) : Math.max(m, (vw - colW) / 2);
		int logoCy = top + lh / 2;

		// ---- backdrop: ribbons, glow and dust ----
		int accent = Theme.accent();
		glow(ctx, left + colW / 3 + Math.round(px * 6f), logoCy + 20 + Math.round(py * 4f), Math.round(vw * 0.46f), Math.round(vh * 0.42f), accent, 0.16f * intro);
		float shift = px * 10f;
		ribbon(ctx, vw, vh, t, 0.66f, vh * 0.07f, 4.2f, 0.22f, 0.0f, vh * 0.16f, Theme.mix(accent, 0xFFFFFFFF, 0.10f), 0.17f * intro, shift);
		ribbon(ctx, vw, vh, t, 0.74f, vh * 0.06f, 3.3f, -0.17f, 2.1f, vh * 0.13f, Theme.accent2(), 0.15f * intro, shift * 1.4f);
		ribbon(ctx, vw, vh, t, 0.58f, vh * 0.05f, 5.1f, 0.14f, 4.0f, vh * 0.09f, Theme.mix(accent, 0xFFFFD9A8, 0.5f), 0.10f * intro, shift * 0.6f);
		if (cfg.uiAnimations) motes(ctx, vw, vh, t, px, py, intro);
		ctx.fillGradient(0, vh - vh / 3, vw, vh, 0x00000000, Theme.fade(0xFF000000, 0.55f * intro)); // grounds the bottom edge

		// ---- brand mark, top left ----
		int sl = 14;
		Logo.draw(ctx, m, m - 1, sl, heroAp);
		ui.trackedHead("RAY CLIENT", m + Logo.width(sl) + 7, m + 2, Theme.fade(0xFFFFFFFF, heroAp * 0.8f), 2);

		// ---- hero (left column) ----
		int slide = Math.round((1f - heroAp) * 14f);
		Logo.draw(ctx, left, top - slide, lh, heroAp);
		int wy = top + lh + 12 - slide / 2;
		int wRay = Math.round(ui.headWidth("Ray") * ws), wGap = Math.round(6 * ws * 0.7f);
		ui.scaledHead("Ray", left, wy, ws, Theme.fade(0xFFFFFFFF, heroAp));
		ui.scaledHead("Client", left + wRay + wGap, wy, ws, Theme.fade(accent, heroAp));

		if (now - statAt > 1000L) { // counting builds the module list, so do it once a second, not every frame
			statAt = now;
			int on = 0;
			for (Features.Card c : Features.cards()) if (c.on.getAsBoolean()) on++;
			modsOn = on;
		}
		int hour = java.time.LocalTime.now().getHour();
		String part = hour < 5 ? "Good night" : hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
		String user = client.getSession() != null ? client.getSession().getUsername() : "";
		String greet = user.isEmpty() ? part : part + ", " + user;
		ui.text(ui.fit(greet, colW), left, wy + wordH + 8, Theme.fade(Theme.DIM, heroAp));

		// ---- menu (left column) ----
		int by = top + heroH + 20;
		primary("sp", left, by, colW, bhMain, "Singleplayer", 250, () -> client.setScreen(new SelectWorldScreen(this)));
		glass("mp", left, by + bhMain + gap, colW, bhGlass, "Multiplayer", 330, () -> client.setScreen(new MultiplayerScreen(this)));
		int ty0 = by + bhMain + gap + bhGlass + gap, tg = 6, tw = (colW - 3 * tg) / 4;
		tile("tmods", left, ty0, tw, tileH, "Mods", 0, 410, () -> {
			RayScreen.selectPage("MODS");
			client.setScreen(new RayScreen(this));
		});
		tile("tprof", left + (tw + tg), ty0, tw, tileH, "Profiles", 1, 470, () -> {
			RayScreen.selectPage("PROFILES");
			client.setScreen(new RayScreen(this));
		});
		tile("topt", left + 2 * (tw + tg), ty0, tw, tileH, "Options", 2, 530, () -> client.setScreen(new OptionsScreen(this, client.options)));
		tile("tquit", left + 3 * (tw + tg), ty0, tw, tileH, "Quit", 3, 590, () -> client.scheduleStop());

		// ---- overview card (right) ----
		if (card) {
			int cw = Math.max(150, Math.min(180, Math.round(vw * 0.27f)));
			int chh = 184;
			int cx0 = Math.min(vw - m - cw, left + colW + Math.max(24, (vw - left - colW - cw) / 2));
			int cy0 = top + (heroH + 20 + menuH - chh) / 2;
			float cap = ui.appear("overview", 380);
			if (cap > 0.02f) overview(cx0, cy0 + Math.round((1f - cap) * 12f), cw, chh, cap * intro, now);
		} else {
			long slot = (now - born) / 7000L;
			float within = ((now - born) % 7000L) / 7000f;
			float tipA = Math.min(1f, Math.min(within / 0.08f, (1f - within) / 0.08f)) * intro;
			ui.center(ui.fit("TIP  " + TIPS[(int) (slot % TIPS.length)], vw - 2 * m), vw / 2, vh - 36, Theme.fade(Theme.DIM, 0.8f * tipA));
		}

		// ---- update news: one quiet line at the top right ----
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
				ui.ring(ubx, uy, ubw, ubh, 7, Theme.fade(accent, 0.7f * uAp));
				ui.text(msg, ubx + 12, uy + 7, Theme.fade(0xFFFFFFFF, uAp));
				if (btn != null) {
					int bbw = ui.w(btn) + 14, bbx = ubx + ubw - bbw - 3;
					float hv = ui.anim("updbtn", ui.over(bbx, uy + 3, bbw, ubh - 6));
					ui.rrect(bbx, uy + 3, bbw, ubh - 6, 6, Theme.fade(Theme.mix(accent, 0xFFFFFFFF, 0.12f * hv), uAp));
					ui.center(btn, bbx + bbw / 2, uy + 7, Theme.fade(Ui.onAccent(), uAp));
					ui.hit("updbtn", bbx, uy + 3, bbw, ubh - 6, UpdateDialog::start, null, null);
				}
			}
		}

		// ---- footer: version + update link (left), Mojang note (right) ----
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

		ui.right("Not affiliated with Mojang AB", vw - m, ly, Theme.fade(Theme.MUTE, intro * 0.8f));

		UpdateDialog.render(ui, vw, vh);
		ui.poll();
		Gfx.pop(ctx);
	}
}

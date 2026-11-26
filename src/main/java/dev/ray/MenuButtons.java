package dev.ray;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws Minecraft's own buttons in the Ray style: frosted glass, accent glow on hover, the client font. It is used on
 * the menus outside a world and on the pause (Esc) menu; every other in-game screen stays vanilla. The "Ray Client"
 * button of the pause menu gets a lit accent look with the logo.
 */
public final class MenuButtons {
	private static final Ui UI = new Ui();
	private static final Map<Integer, String> IDS = new HashMap<>();

	private static final double[] CUR_X = new double[1], CUR_Y = new double[1];

	private MenuButtons() {}

	/** The cursor in GUI coordinates (these buttons are drawn by vanilla, which does not hand us the mouse). */
	private static int cursor(MinecraftClient mc, boolean horizontal) {
		GLFW.glfwGetCursorPos(mc.getWindow().getHandle(), CUR_X, CUR_Y);
		return horizontal
			? (int) (CUR_X[0] * mc.getWindow().getScaledWidth() / Math.max(1, mc.getWindow().getWidth()))
			: (int) (CUR_Y[0] * mc.getWindow().getScaledHeight() / Math.max(1, mc.getWindow().getHeight()));
	}

	/** Returns true when the button was drawn (the vanilla drawing is then skipped). */
	public static boolean draw(DrawContext ctx, int x, int y, int w, int h, Text label, boolean active, boolean hovered, boolean focused, int key) {
		MinecraftClient mc = MinecraftClient.getInstance();
		RayConfig cfg = RayConfig.get();
		boolean pause = mc.currentScreen instanceof GameMenuScreen;
		if ((mc.world != null && !pause) || !cfg.styledMenuButtons || w < 8 || h < 8) return false;
		if (IDS.size() > 256) IDS.clear();
		String id = IDS.computeIfAbsent(key, k -> "mb" + k);
		if (pause && PauseButton.drawsCard(key)) PauseButton.drawCard(ctx); // the pause card goes under the first button
		UI.begin(ctx, mc.textRenderer, cursor(mc, true), cursor(mc, false));
		int accent = Theme.accent();
		String text = label.getString();
		boolean hero = pause && PauseButton.isRay(label);
		float hv = UI.anim(id, hovered && active);
		float fv = UI.anim(id + "f", focused && active);
		int r = 7;
		if (hero) {
			// a quiet dark card with the logo; the accent only appears on hover
			UI.rrect(x, y, w, h, r, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hv));
			UI.spot(x, y, w, h, hv, accent);
			UI.ring(x, y, w, h, r, Theme.mix(Theme.LINE, accent, Math.max(hv, fv)));
			int lh = Math.max(12, h - 12);
			Logo.draw(ctx, x + 10, y + (h - lh) / 2, lh, 1f);
			UI.headText("Ray Client", x + 14 + Logo.width(lh) + 6, y + (h - 8) / 2 + 1, 0xFFFFFFFF);
			UI.chevron(x + w - 14 + Math.round(hv * 2f), y + h / 2 - 2, Theme.mix(Theme.MUTE, accent, hv));
			UI.right("HUD & Mods", x + w - 26, y + (h - 8) / 2 + 1, Theme.mix(Theme.DIM, 0xFFFFFFFF, hv));
			return true;
		}
		if (pause && active && PauseButton.isBack(label)) {
			// the main action: the launcher's solid orange
			UI.rrect(x, y, w, h, r, Theme.mix(accent, 0xFFFFFFFF, 0.10f * hv));
			UI.spot(x, y, w, h, hv * 0.8f, 0xFFFFFFFF);
			UI.rect(x + r, y, w - 2 * r, 1, Theme.fade(0xFFFFFFFF, 0.35f));
			UI.headCenter(text, x + w / 2, y + (h - 8) / 2 + 1, Ui.onAccent());
			return true;
		}
		if (pause && active && PauseButton.isLeave(label)) {
			// leaving: quiet until you point at it, then red
			UI.rrect(x, y, w, h, r, Theme.mix(Theme.CARD, Theme.fade(Theme.BAD, 0.20f), hv));
			UI.spot(x, y, w, h, hv, Theme.BAD);
			UI.ring(x, y, w, h, r, Theme.mix(Theme.LINE, Theme.fade(Theme.BAD, 0.7f), hv));
			UI.center(text, x + w / 2, y + (h - 8) / 2 + 1, Theme.mix(0xFFFF8A94, 0xFFFFFFFF, hv * 0.6f));
			return true;
		}
		UI.rrect(x, y, w, h, r, active ? Theme.mix(Theme.CARD, Theme.CARD_HOVER, hv) : 0xFF0F0E12);
		if (active) UI.spot(x, y, w, h, hv, accent);
		if (!pause) UI.ring(x, y, w, h, r, Theme.mix(Theme.LINE, 0xFF3A3542, active ? hv : 0f));
		if (active && fv > 0.02f) UI.ring(x, y, w, h, r, Theme.fade(accent, 0.8f * fv));
		int tc = active ? Theme.mix(0xFFE4E4E8, 0xFFFFFFFF, hv) : Theme.MUTE;
		if (pause) {
			// the pause menu is a list: text on the left, a small arrow on the right
			UI.text(text, x + 12, y + (h - 8) / 2 + 1, tc);
			if (active && UI.w(text) + 34 < w) UI.chevron(x + w - 14 + Math.round(hv * 2f), y + h / 2 - 2, Theme.mix(Theme.MUTE, accent, hv));
		} else {
			UI.center(text, x + w / 2, y + (h - 8) / 2 + 1, tc);
		}
		return true;
	}
}

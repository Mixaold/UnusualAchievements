package dev.semisaint.unusualachievements.legacy112;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.semisaint.unusualachievements.core.CardTheme;
import dev.semisaint.unusualachievements.util.ModLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@SideOnly(Side.CLIENT)
public final class Client112 {
	private static final KeyBinding OPEN_CARD = new KeyBinding("key.unusualachievements.open_card", Keyboard.KEY_J, "key.categories.unusualachievements.main");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path cfgFile;

	public static final class Cfg {
		public boolean overlayEnabled = true;
		public boolean seenOpenCardHint = false;
		public List<String> seenThemes = new ArrayList<>();
	}
	private static Cfg cfg;
	private static long animStartMs = -1L;
	private static boolean animShowHint = false;
	private static int animHintFrames = 0;

	public static void init() {
		cfgFile = Minecraft.getMinecraft().gameDir.toPath().resolve("config").resolve("unusualachievements.json");
		loadCfg();
		ClientRegistry.registerKeyBinding(OPEN_CARD);
		Network112.setClientHandlers(
			pkt -> Minecraft.getMinecraft().addScheduledTask(() -> Minecraft.getMinecraft().displayGuiScreen(new CardScreen112(pkt))),
			pkt -> Minecraft.getMinecraft().addScheduledTask(() -> {
				animStartMs = System.currentTimeMillis();
				animShowHint = !cfg.seenOpenCardHint;
				animHintFrames = 0;
				Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.BLOCK_NOTE_BELL, 1.0f));
			})
		);
		MinecraftForge.EVENT_BUS.register(new Client112());
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent e) {
		if (e.phase != TickEvent.Phase.END) return;
		Minecraft mc = Minecraft.getMinecraft();
		while (OPEN_CARD.isPressed()) {
			if (mc.player != null && mc.getConnection() != null) {
				EntityPlayer target = raycastPlayer(mc);
				Network112.sendToServer(new Network112.CardRequestMsg(target != null ? target.getUniqueID() : mc.player.getUniqueID()));
			}
		}
	}

	@SubscribeEvent
	public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
		animStartMs = -1L;
	}

	@SubscribeEvent
	public void onRenderHud(RenderGameOverlayEvent.Post e) {
		if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
		if (cfg == null || !cfg.overlayEnabled || animStartMs < 0) return;
		long elapsed = System.currentTimeMillis() - animStartMs;
		long hold = 2000L + (animShowHint ? 1000L : 0L);
		long t4 = 2510L + hold;
		if (elapsed >= t4 + 250L) {
			if (animShowHint && animHintFrames >= 20) { cfg.seenOpenCardHint = true; saveCfg(); }
			animStartMs = -1L;
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		ScaledResolution sr = e.getResolution();
		int cx = sr.getScaledWidth() / 2 + 100;
		int cy = sr.getScaledHeight() - 27;
		GlStateManager.pushMatrix();
		GlStateManager.translate(cx, cy, 0f);
		if (elapsed < 2380L) {
			float s = elapsed < 250L ? (elapsed / 250f) : 1f;
			GlStateManager.scale(s, s, 1f);
			Gui.drawRect(-4, -4, 4, 4, 0xFF2B1900);
			Gui.drawRect(-3, -3, 3, 3, 0xFFFFD700);
		} else {
			GlStateManager.scale(2.2f, 2.2f, 1f);
			mc.fontRenderer.drawStringWithShadow("\u00a7l!", -2, -4, 0xFFFF2B22);
		}
		GlStateManager.popMatrix();
		if (animShowHint && elapsed >= 2510L && elapsed < t4) {
			String key = OPEN_CARD.getDisplayName();
			mc.fontRenderer.drawStringWithShadow(I18n.format("hud.unusualachievements.hint_open_card", key), cx - 20, cy + 12, 0xFFFFFFFF);
			animHintFrames++;
		}
	}

	private static EntityPlayer raycastPlayer(Minecraft mc) {
		Vec3d eye = mc.player.getPositionEyes(1.0f);
		Vec3d look = mc.player.getLook(1.0f);
		Vec3d end = eye.add(look.scale(32.0));
		RayTraceResult br = mc.world.rayTraceBlocks(eye, end, false, true, false);
		double maxDist = br != null ? br.hitVec.distanceTo(eye) : 32.0;
		AxisAlignedBB box = mc.player.getEntityBoundingBox().expand(look.x * 32.0, look.y * 32.0, look.z * 32.0).grow(1.0);
		EntityPlayer best = null;
		double bestDist = maxDist;
		for (Entity ent : mc.world.getEntitiesInAABBexcluding(mc.player, box, e -> e instanceof EntityPlayer && !((EntityPlayer) e).isSpectator())) {
			RayTraceResult hit = ent.getEntityBoundingBox().grow(0.3).calculateIntercept(eye, end);
			if (hit != null) {
				double d = eye.distanceTo(hit.hitVec);
				if (d < bestDist) { bestDist = d; best = (EntityPlayer) ent; }
			}
		}
		return best;
	}

	private static void blitTinted(ResourceLocation tex, int x, int y, float u, float v, int w, int h, int uw, int vh, float tw, float th, int tint) {
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
			GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
		GlStateManager.color(((tint >> 16) & 255) / 255f, ((tint >> 8) & 255) / 255f, (tint & 255) / 255f, ((tint >>> 24) & 255) / 255f);
		Gui.drawScaledCustomSizeModalRect(x, y, u, v, uw, vh, w, h, tw, th);
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.disableBlend();
	}

	private static void loadCfg() {
		cfg = new Cfg();
		if (cfgFile != null && Files.isRegularFile(cfgFile)) {
			try {
				Cfg c = GSON.fromJson(new String(Files.readAllBytes(cfgFile), StandardCharsets.UTF_8), Cfg.class);
				if (c != null) { if (c.seenThemes == null) c.seenThemes = new ArrayList<>(); cfg = c; }
			} catch (Exception e) { ModLog.warn("Failed reading config", e); }
		}
	}

	private static void saveCfg() {
		if (cfgFile == null) return;
		try { Files.createDirectories(cfgFile.getParent()); Files.write(cfgFile, GSON.toJson(cfg).getBytes(StandardCharsets.UTF_8)); }
		catch (Exception ignored) {}
	}

	private static final class CardScreen112 extends GuiScreen {
		private final Network112.CardResponseMsg data;
		private String themeId;
		private int scrollY = 0;
		private int cardL, cardT;

		CardScreen112(Network112.CardResponseMsg data) {
			this.data = data;
			this.themeId = data.themeId;
		}

		@Override public void initGui() {
			buttonList.clear();
			cardL = (width - 260) / 2;
			cardT = (height - 210) / 2;
			buttonList.add(new GuiButton(0, cardL + 192, cardT + 188, 52, 20, I18n.format("screen.unusualachievements.card.close")));
			if (mc.player != null && mc.player.getUniqueID().equals(data.playerId)) {
				buttonList.add(new GuiButton(1, cardL, cardT + 188, 58, 20, I18n.format("screen.unusualachievements.card.themes")));
			}
			animStartMs = -1L;
		}

		@Override protected void actionPerformed(GuiButton btn) {
			if (btn.id == 0) mc.displayGuiScreen(null);
			else if (btn.id == 1) {
				Set<String> unl = new HashSet<>();
				for (Network112.CardResponseMsg.UnlockedEntry u : data.unlocked) unl.add(u.id);
				mc.displayGuiScreen(new ThemeScreen112(this, themeId, unl, id -> themeId = id));
			}
		}

		@Override public void handleMouseInput() throws IOException {
			super.handleMouseInput();
			int dw = Mouse.getEventDWheel();
			if (dw != 0) scrollY = Math.max(0, scrollY - (dw > 0 ? 16 : -16));
		}

		@Override protected void keyTyped(char c, int keyCode) throws IOException {
			if (keyCode == OPEN_CARD.getKeyCode()) { mc.displayGuiScreen(null); return; }
			super.keyTyped(c, keyCode);
		}

		@Override public void drawScreen(int mx, int my, float pt) {
			drawDefaultBackground();
			int pl = cardL - 8, ptY = cardT - 8, pr = cardL + 268, pb = cardT + 218;
			drawRect(pl, ptY, pr, pb, 0xC0101010);
			if (themeId != null && !CardTheme.NONE.equals(themeId) && CardTheme.byId(themeId).isPresent()) {
				blitTinted(new ResourceLocation("unusualachievements", "textures/gui/theme/" + themeId + ".png"),
					pl, ptY, 0, 0, pr - pl, pb - ptY, 260, 210, 260, 210, 0xFFFFFFFF);
				drawRect(pl, ptY, pr, pb, 0x70000000);
			}
			fontRenderer.drawStringWithShadow(I18n.format("screen.unusualachievements.card.title"), cardL, cardT, 0xFFE0E0E0);
			int avY = cardT + 18;
			NetworkPlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(data.playerId) : null;
			if (info != null) {
				blitTinted(info.getLocationSkin(), cardL + 8, avY, 8, 8, 32, 32, 8, 8, 64, 64, 0xFFFFFFFF);
				blitTinted(info.getLocationSkin(), cardL + 8, avY, 40, 8, 32, 32, 8, 8, 64, 64, 0xFFFFFFFF);
			}
			if (themeId != null && !CardTheme.NONE.equals(themeId) && CardTheme.byId(themeId).isPresent()) {
				blitTinted(new ResourceLocation("unusualachievements", "textures/gui/frame/" + themeId + ".png"),
					cardL, avY - 8, 0, 0, 48, 48, 48, 48, 48, 48, 0xFFFFFFFF);
			}
			fontRenderer.drawStringWithShadow(data.nickname.isEmpty() ? "?" : data.nickname, cardL + 48, avY + 12, 0xFFFFFFFF);
			int listTop = avY + 40;
			int listBot = cardT + 184;
			if (data.unknownPlayer) {
				fontRenderer.drawStringWithShadow(I18n.format("screen.unusualachievements.card.unknown_player"), cardL + 8, listTop, 0xFFCCCCCC);
			} else if (data.unlocked.isEmpty()) {
				fontRenderer.drawStringWithShadow(I18n.format("screen.unusualachievements.card.no_achievements"), cardL + 8, listTop, 0xFFCCCCCC);
			} else {
				int y = listTop - scrollY;
				for (Network112.CardResponseMsg.UnlockedEntry e : data.unlocked) {
					List<String> nl = fontRenderer.listFormattedStringToWidth(e.secretName, 232);
					List<String> dl = fontRenderer.listFormattedStringToWidth(e.secretDescription, 232);
					int h = (nl.size() + dl.size()) * fontRenderer.FONT_HEIGHT + 10;
					if (y + h >= listTop && y <= listBot) {
						drawRect(cardL + 6, Math.max(listTop, y), cardL + 254, Math.min(listBot, y + h - 2), 0xB8000000);
						int cy = y + 4;
						for (String l : nl) { if (cy >= listTop && cy + fontRenderer.FONT_HEIGHT <= listBot) fontRenderer.drawStringWithShadow(l, cardL + 10, cy, 0xFFFFD700); cy += fontRenderer.FONT_HEIGHT; }
						for (String l : dl) { if (cy >= listTop && cy + fontRenderer.FONT_HEIGHT <= listBot) fontRenderer.drawStringWithShadow(l, cardL + 10, cy, 0xFFAAAAAA); cy += fontRenderer.FONT_HEIGHT; }
					}
					y += h;
				}
			}
			super.drawScreen(mx, my, pt);
		}

		@Override public boolean doesGuiPauseGame() { return false; }
	}

	private static final class ThemeScreen112 extends GuiScreen {
		private final GuiScreen parent;
		private String selected;
		private final Set<String> unlocked;
		private final java.util.function.Consumer<String> onChosen;
		private final List<String> ids = new ArrayList<>();
		private final List<Boolean> canUse = new ArrayList<>();
		private int pl, pt, pw, ph;

		ThemeScreen112(GuiScreen parent, String selected, Set<String> unlocked, java.util.function.Consumer<String> onChosen) {
			this.parent = parent; this.selected = selected; this.unlocked = unlocked; this.onChosen = onChosen;
		}

		@Override public void initGui() {
			buttonList.clear();
			ids.clear(); canUse.clear();
			ids.add(CardTheme.NONE); canUse.add(Boolean.TRUE);
			for (CardTheme t : CardTheme.all()) {
				ids.add(t.id());
				boolean ok = unlocked.contains(t.requiredAchievement().path());
				canUse.add(Boolean.valueOf(ok));
				if (ok && !cfg.seenThemes.contains(t.id())) { cfg.seenThemes.add(t.id()); saveCfg(); }
			}
			pw = 5 * 78 + 4 * 8 + 28;
			ph = 28 + 3 * (63 + 8 + fontRenderer.FONT_HEIGHT) + 36;
			pl = Math.max(0, (width - pw) / 2);
			pt = Math.max(0, (height - ph) / 2);
			buttonList.add(new GuiButton(0, pl + pw / 2 - 40, Math.min(pt + ph - 28, height - 26), 80, 20, I18n.format("screen.unusualachievements.card.close")));
		}

		@Override protected void actionPerformed(GuiButton btn) {
			if (btn.id == 0) mc.displayGuiScreen(parent);
		}

		@Override protected void mouseClicked(int mx, int my, int btn) throws IOException {
			int gl = pl + 14, gt = pt + 28, rp = 63 + 8 + fontRenderer.FONT_HEIGHT;
			for (int i = 0; i < ids.size(); i++) {
				int x = gl + (i % 5) * 86, y = gt + (i / 5) * rp;
				if (mx >= x && mx < x + 78 && my >= y && my < y + 63) {
					if (canUse.get(i)) {
						selected = ids.get(i);
						onChosen.accept(selected);
						Network112.sendToServer(new Network112.SelectThemeMsg(selected));
						mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
					} else {
						mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 0.5f));
					}
					return;
				}
			}
			super.mouseClicked(mx, my, btn);
		}

		@Override public void drawScreen(int mx, int my, float ptick) {
			drawDefaultBackground();
			drawRect(pl, pt, pl + pw, pt + ph, 0xC0101010);
			drawCenteredString(fontRenderer, I18n.format("screen.unusualachievements.themes.title"), pl + pw / 2, pt + 10, 0xFFE0E0E0);
			int gl = pl + 14, gt = pt + 28, rp = 63 + 8 + fontRenderer.FONT_HEIGHT;
			for (int i = 0; i < ids.size(); i++) {
				int x = gl + (i % 5) * 86, y = gt + (i / 5) * rp;
				String tid = ids.get(i);
				boolean ok = canUse.get(i);
				drawRect(x - 2, y - 2, x + 80, y + 65, tid.equals(selected) ? 0xFFFFD700 : 0xFF2A2A2A);
				if (CardTheme.NONE.equals(tid)) drawRect(x, y, x + 78, y + 63, 0xFF101010);
				else blitTinted(new ResourceLocation("unusualachievements", "textures/gui/theme/" + tid + ".png"),
					x, y, 0, 0, 78, 63, 260, 210, 260, 210, ok ? 0xFFFFFFFF : 0xFF4A4A4A);
				String txt = CardTheme.NONE.equals(tid) ? I18n.format("screen.unusualachievements.themes.none")
					: I18n.format("theme.unusualachievements." + tid);
				if (fontRenderer.getStringWidth(txt) > 78) txt = fontRenderer.trimStringToWidth(txt, 70) + "...";
				drawCenteredString(fontRenderer, txt, x + 39, y + 66, ok ? 0xFFD8D8D8 : 0xFF7A7A7A);
			}
			super.drawScreen(mx, my, ptick);
		}

		@Override public boolean doesGuiPauseGame() { return false; }
	}
}

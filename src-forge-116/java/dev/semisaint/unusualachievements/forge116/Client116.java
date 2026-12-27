package dev.semisaint.unusualachievements.forge116;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.semisaint.unusualachievements.core.CardTheme;
import dev.semisaint.unusualachievements.util.ModLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.network.play.NetworkPlayerInfo;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class Client116 {
	private static final KeyBinding OPEN_CARD = new KeyBinding("key.unusualachievements.open_card", 74, "key.categories.unusualachievements.main");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CFG_FILE = FMLPaths.CONFIGDIR.get().resolve("unusualachievements.json");

	public static final class Cfg {
		public boolean overlayEnabled = true;
		public boolean seenOpenCardHint = false;
		public List<String> seenThemes = new ArrayList<>();
	}
	private static Cfg cfg;
	private static long animStartMs = -1L;
	private static boolean animShowHint = false;
	private static int animHintFrames = 0;

	private Client116() {}

	public static void init() {
		loadCfg();
		Network116.setClientHandlers(
			pkt -> Minecraft.getInstance().setScreen(new CardScreen116(pkt)),
			pkt -> {
				animStartMs = System.currentTimeMillis();
				animShowHint = !cfg.seenOpenCardHint;
				animHintFrames = 0;
				Minecraft.getInstance().getSoundManager().play(SimpleSound.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.0f, 0.35f));
			}
		);
		FMLJavaModLoadingContext.get().getModEventBus().addListener((FMLClientSetupEvent e) ->
			e.enqueueWork(() -> ClientRegistry.registerKeyBinding(OPEN_CARD)));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
			if (e.phase != TickEvent.Phase.END) return;
			Minecraft mc = Minecraft.getInstance();
			while (OPEN_CARD.consumeClick()) {
				if (mc.player != null && mc.getConnection() != null) {
					PlayerEntity target = raycastPlayer(mc);
					Network116.sendToServer(new Network116.CardRequestPkt(target != null ? target.getUUID() : mc.player.getUUID()));
				}
			}
		});
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggedOutEvent e) -> { animStartMs = -1L; });
		MinecraftForge.EVENT_BUS.addListener((RenderGameOverlayEvent.Post e) -> {
			if (e.getType() == RenderGameOverlayEvent.ElementType.ALL) renderHud(e.getMatrixStack());
		});
	}

	private static PlayerEntity raycastPlayer(Minecraft mc) {
		Vector3d eye = mc.player.getEyePosition(1.0f);
		Vector3d look = mc.player.getViewVector(1.0f);
		Vector3d end = eye.add(look.scale(32.0));
		BlockRayTraceResult br = mc.player.level.clip(new RayTraceContext(eye, end, RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, mc.player));
		if (br.getType() != RayTraceResult.Type.MISS) end = br.getLocation();
		AxisAlignedBB box = mc.player.getBoundingBox().expandTowards(look.scale(32.0)).inflate(1.0);
		EntityRayTraceResult er = ProjectileHelper.getEntityHitResult(mc.player, eye, end, box,
			ent -> ent instanceof PlayerEntity && ent != mc.player && !ent.isSpectator(), 1024.0);
		return er != null && er.getEntity() instanceof PlayerEntity ? (PlayerEntity) er.getEntity() : null;
	}

	private static void renderHud(MatrixStack ms) {
		if (cfg == null || !cfg.overlayEnabled || animStartMs < 0) return;
		long elapsed = System.currentTimeMillis() - animStartMs;
		long hold = 2000L + (animShowHint ? 1000L : 0L);
		long t4 = 2510L + hold;
		if (elapsed >= t4 + 250L) {
			if (animShowHint && animHintFrames >= 20) { cfg.seenOpenCardHint = true; saveCfg(); }
			animStartMs = -1L;
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		int cx = mc.getWindow().getGuiScaledWidth() / 2 + 100;
		int cy = mc.getWindow().getGuiScaledHeight() - 27;
		ms.pushPose();
		ms.translate(cx, cy, 0.0);
		if (elapsed < 2380L) {
			float s = elapsed < 250L ? (elapsed / 250f) : 1f;
			ms.scale(s, s, 1f);
			AbstractGui.fill(ms, -4, -4, 4, 4, 0xFF2B1900);
			AbstractGui.fill(ms, -3, -3, 3, 3, 0xFFFFD700);
		} else {
			ms.scale(2.2f, 2.2f, 1f);
			mc.font.drawShadow(ms, new StringTextComponent("!").withStyle(TextFormatting.BOLD), -2, -4, 0xFFFF2B22);
		}
		ms.popPose();
		if (animShowHint && elapsed >= 2510L && elapsed < t4) {
			ITextComponent key = OPEN_CARD.isDefault() ? new StringTextComponent("J") : OPEN_CARD.getTranslatedKeyMessage();
			mc.font.drawShadow(ms, new TranslationTextComponent("hud.unusualachievements.hint_open_card", key), cx - 20, cy + 12, 0xFFFFFFFF);
			animHintFrames++;
		}
	}

	@SuppressWarnings("deprecation")
	private static void blitTinted(MatrixStack ms, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int uw, int vh, int tw, int th, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		Minecraft.getInstance().getTextureManager().bind(tex);
		RenderSystem.color4f(((tint >> 16) & 255) / 255f, ((tint >> 8) & 255) / 255f, (tint & 255) / 255f, ((tint >>> 24) & 255) / 255f);
		AbstractGui.blit(ms, x, y, w, h, u, v, uw, vh, tw, th);
		RenderSystem.color4f(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}

	private static void loadCfg() {
		cfg = new Cfg();
		if (Files.isRegularFile(CFG_FILE)) {
			try {
				Cfg c = GSON.fromJson(new String(Files.readAllBytes(CFG_FILE), StandardCharsets.UTF_8), Cfg.class);
				if (c != null) { if (c.seenThemes == null) c.seenThemes = new ArrayList<>(); cfg = c; }
			} catch (Exception e) { ModLog.warn("Failed reading config", e); }
		}
	}

	private static void saveCfg() {
		try { Files.createDirectories(CFG_FILE.getParent()); Files.write(CFG_FILE, GSON.toJson(cfg).getBytes(StandardCharsets.UTF_8)); }
		catch (Exception ignored) {}
	}

	private static final class CardScreen116 extends Screen {
		private final Network116.CardResponsePkt data;
		private String themeId;
		private int scrollY = 0;
		private int cardL, cardT;

		CardScreen116(Network116.CardResponsePkt data) {
			super(new StringTextComponent(data.nickname.isEmpty() ? "Achievements" : data.nickname));
			this.data = data;
			this.themeId = data.themeId;
		}

		@Override protected void init() {
			cardL = (width - 260) / 2;
			cardT = (height - 210) / 2;
			addButton(new Button(cardL + 192, cardT + 188, 52, 20, new TranslationTextComponent("screen.unusualachievements.card.close"), b -> onClose()));
			if (minecraft.player != null && minecraft.player.getUUID().equals(data.playerId)) {
				Set<String> unl = new HashSet<>();
				for (Network116.CardResponsePkt.UnlockedEntry u : data.unlocked) unl.add(u.id);
				addButton(new Button(cardL, cardT + 188, 58, 20, new TranslationTextComponent("screen.unusualachievements.card.themes"),
					b -> minecraft.setScreen(new ThemeScreen116(this, themeId, unl, id -> themeId = id))));
			}
			animStartMs = -1L;
			minecraft.getSoundManager().play(SimpleSound.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f, 0.4f));
		}

		@Override public boolean mouseScrolled(double mx, double my, double delta) {
			scrollY = Math.max(0, scrollY - (int) (delta * 16));
			return true;
		}

		@Override public boolean keyPressed(int key, int scan, int mod) {
			if (OPEN_CARD.matches(key, scan)) { onClose(); return true; }
			return super.keyPressed(key, scan, mod);
		}

		@Override public void render(MatrixStack ms, int mx, int my, float pt) {
			renderBackground(ms);
			int pl = cardL - 8, ptY = cardT - 8, pr = cardL + 268, pb = cardT + 218;
			AbstractGui.fill(ms, pl, ptY, pr, pb, 0xC0101010);
			if (themeId != null && !CardTheme.NONE.equals(themeId) && CardTheme.byId(themeId).isPresent()) {
				blitTinted(ms, new ResourceLocation("unusualachievements", "textures/gui/theme/" + themeId + ".png"), pl, ptY, 0, 0, pr - pl, pb - ptY, 260, 210, 260, 210, 0xFFFFFFFF);
				AbstractGui.fill(ms, pl, ptY, pr, pb, 0x70000000);
			}
			font.drawShadow(ms, new TranslationTextComponent("screen.unusualachievements.card.title"), cardL, cardT, 0xFFE0E0E0);
			int avY = cardT + 18;
			NetworkPlayerInfo info = minecraft.getConnection() != null ? minecraft.getConnection().getPlayerInfo(data.playerId) : null;
			if (info != null) {
				blitTinted(ms, info.getSkinLocation(), cardL + 8, avY, 8, 8, 32, 32, 8, 8, 64, 64, 0xFFFFFFFF);
				blitTinted(ms, info.getSkinLocation(), cardL + 8, avY, 40, 8, 32, 32, 8, 8, 64, 64, 0xFFFFFFFF);
			}
			if (themeId != null && !CardTheme.NONE.equals(themeId) && CardTheme.byId(themeId).isPresent()) {
				blitTinted(ms, new ResourceLocation("unusualachievements", "textures/gui/frame/" + themeId + ".png"), cardL, avY - 8, 0, 0, 48, 48, 48, 48, 48, 48, 0xFFFFFFFF);
			}
			font.drawShadow(ms, data.nickname.isEmpty() ? "?" : data.nickname, cardL + 48, avY + 12, 0xFFFFFFFF);
			int listTop = avY + 40;
			int listBot = cardT + 184;
			if (data.unknownPlayer) {
				font.drawShadow(ms, new TranslationTextComponent("screen.unusualachievements.card.unknown_player"), cardL + 8, listTop, 0xFFCCCCCC);
			} else if (data.unlocked.isEmpty()) {
				font.drawShadow(ms, new TranslationTextComponent("screen.unusualachievements.card.no_achievements"), cardL + 8, listTop, 0xFFCCCCCC);
			} else {
				int y = listTop - scrollY;
				for (Network116.CardResponsePkt.UnlockedEntry e : data.unlocked) {
					List<IReorderingProcessor> nl = font.split(new StringTextComponent(e.secretName), 232);
					List<IReorderingProcessor> dl = font.split(new StringTextComponent(e.secretDescription), 232);
					int h = (nl.size() + dl.size()) * font.lineHeight + 10;
					if (y + h >= listTop && y <= listBot) {
						AbstractGui.fill(ms, cardL + 6, Math.max(listTop, y), cardL + 254, Math.min(listBot, y + h - 2), 0xB8000000);
						int cy = y + 4;
						for (IReorderingProcessor l : nl) { if (cy >= listTop && cy + font.lineHeight <= listBot) font.drawShadow(ms, l, cardL + 10, cy, 0xFFFFD700); cy += font.lineHeight; }
						for (IReorderingProcessor l : dl) { if (cy >= listTop && cy + font.lineHeight <= listBot) font.drawShadow(ms, l, cardL + 10, cy, 0xFFAAAAAA); cy += font.lineHeight; }
					}
					y += h;
				}
			}
			super.render(ms, mx, my, pt);
		}

		@Override public boolean isPauseScreen() { return false; }
	}

	private static final class ThemeScreen116 extends Screen {
		private final Screen parent;
		private String selected;
		private final Set<String> unlocked;
		private final java.util.function.Consumer<String> onChosen;
		private final List<String> ids = new ArrayList<>();
		private final List<Boolean> canUse = new ArrayList<>();
		private int pl, pt, pw, ph;

		ThemeScreen116(Screen parent, String selected, Set<String> unlocked, java.util.function.Consumer<String> onChosen) {
			super(new TranslationTextComponent("screen.unusualachievements.themes.title"));
			this.parent = parent; this.selected = selected; this.unlocked = unlocked; this.onChosen = onChosen;
		}

		@Override protected void init() {
			ids.clear(); canUse.clear();
			ids.add(CardTheme.NONE); canUse.add(Boolean.TRUE);
			for (CardTheme t : CardTheme.all()) {
				ids.add(t.id());
				boolean ok = unlocked.contains(t.requiredAchievement().path());
				canUse.add(Boolean.valueOf(ok));
				if (ok && !cfg.seenThemes.contains(t.id())) { cfg.seenThemes.add(t.id()); saveCfg(); }
			}
			pw = 5 * 78 + 4 * 8 + 28;
			ph = 28 + 3 * (63 + 8 + font.lineHeight) + 36;
			pl = Math.max(0, (width - pw) / 2);
			pt = Math.max(0, (height - ph) / 2);
			addButton(new Button(pl + pw / 2 - 40, Math.min(pt + ph - 28, height - 26), 80, 20,
				new TranslationTextComponent("screen.unusualachievements.card.close"), b -> minecraft.setScreen(parent)));
		}

		@Override public boolean mouseClicked(double mx, double my, int btn) {
			int gl = pl + 14, gt = pt + 28, rp = 63 + 8 + font.lineHeight;
			for (int i = 0; i < ids.size(); i++) {
				int x = gl + (i % 5) * 86, y = gt + (i / 5) * rp;
				if (mx >= x && mx < x + 78 && my >= y && my < y + 63) {
					if (canUse.get(i)) {
						selected = ids.get(i);
						onChosen.accept(selected);
						Network116.sendToServer(new Network116.SelectThemePkt(selected));
						minecraft.getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.0f, 0.9f));
					} else {
						minecraft.getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_BUTTON_CLICK, 0.5f, 0.5f));
					}
					return true;
				}
			}
			return super.mouseClicked(mx, my, btn);
		}

		@Override public void render(MatrixStack ms, int mx, int my, float ptick) {
			renderBackground(ms);
			AbstractGui.fill(ms, pl, pt, pl + pw, pt + ph, 0xC0101010);
			AbstractGui.drawCenteredString(ms, font, title, pl + pw / 2, pt + 10, 0xFFE0E0E0);
			int gl = pl + 14, gt = pt + 28, rp = 63 + 8 + font.lineHeight;
			for (int i = 0; i < ids.size(); i++) {
				int x = gl + (i % 5) * 86, y = gt + (i / 5) * rp;
				String tid = ids.get(i);
				boolean ok = canUse.get(i);
				AbstractGui.fill(ms, x - 2, y - 2, x + 80, y + 65, tid.equals(selected) ? 0xFFFFD700 : 0xFF2A2A2A);
				if (CardTheme.NONE.equals(tid)) AbstractGui.fill(ms, x, y, x + 78, y + 63, 0xFF101010);
				else blitTinted(ms, new ResourceLocation("unusualachievements", "textures/gui/theme/" + tid + ".png"),
					x, y, 0, 0, 78, 63, 260, 210, 260, 210, ok ? 0xFFFFFFFF : 0xFF4A4A4A);
				ITextComponent label = CardTheme.NONE.equals(tid) ? new TranslationTextComponent("screen.unusualachievements.themes.none")
					: new TranslationTextComponent("theme.unusualachievements." + tid);
				String txt = label.getString();
				if (font.width(txt) > 78) txt = font.plainSubstrByWidth(txt, 70) + "...";
				AbstractGui.drawCenteredString(ms, font, txt, x + 39, y + 66, ok ? 0xFFD8D8D8 : 0xFF7A7A7A);
			}
			super.render(ms, mx, my, ptick);
		}

		@Override public boolean isPauseScreen() { return false; }
	}
}

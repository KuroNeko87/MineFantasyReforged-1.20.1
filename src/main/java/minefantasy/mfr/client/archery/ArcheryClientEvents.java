/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.archery;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.archery.CrossbowItem;
import minefantasy.mfr.archery.MFRBowItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Bow and scope zoom, and the scope overlay (1.12.2 HudHandler onBowFOV, MineFantasyHUD renderScope). Vanilla only
 * zooms for its own bow.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArcheryClientEvents implements IGuiOverlay {

	private static final ResourceLocation SCOPE = MineFantasyReforged.id("textures/gui/scopes/scope_basic.png");

	private ArcheryClientEvents() {}

	@SubscribeEvent
	public static void register(RegisterGuiOverlaysEvent event)
	{
		event.registerBelow(VanillaGuiOverlay.HOTBAR.id(), "crossbow_scope", new ArcheryClientEvents());
		MinecraftForge.EVENT_BUS.addListener(ArcheryClientEvents::onFov);
	}

	private static void onFov(ComputeFovModifierEvent event)
	{
		Player player = event.getPlayer();
		ItemStack used = player.getUseItem();
		if (!player.isUsingItem() || used.isEmpty())
			return;
		if (used.getItem() instanceof MFRBowItem bow)
		{
			float pull = Math.min(1F, bow.getPull(used, player));
			event.setNewFovModifier(event.getFovModifier() * (1F - pull * pull * 0.15F));
		}
		else if (used.getItem() instanceof CrossbowItem crossbow && crossbow.isAiming(used, player) && crossbow.getZoom(used) > 0F)
			event.setNewFovModifier(1F - crossbow.getZoom(used));
		else if (used.getItem() instanceof minefantasy.mfr.gadget.SpyglassItem spyglass)
			// 1.12.2 zoomed to a field of view of 1 - zoom, which at full length was nothing at all
			event.setNewFovModifier(Math.max(0.1F, 1F - spyglass.getZoom(used)));
	}

	private static float scopeZoom(LocalPlayer player)
	{
		ItemStack used = player.getUseItem();
		return used.getItem() instanceof CrossbowItem crossbow && crossbow.isAiming(used, player) ? crossbow.getZoom(used) : 0F;
	}

	/** The scope's crosshairs */
	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height)
	{
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.options.hideGui || !minecraft.options.getCameraType().isFirstPerson() || scopeZoom(player) <= 0.1F)
			return;
		int x = width / 2 - 128;
		int y = height / 2 - 128;
		RenderSystem.enableBlend();
		graphics.blit(SCOPE, x, y, 0, 0, 256, 256);
		RenderSystem.disableBlend();
	}
}

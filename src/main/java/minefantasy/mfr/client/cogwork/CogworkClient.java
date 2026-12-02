/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.cogwork;

import com.mojang.blaze3d.systems.RenderSystem;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.cogwork.CogworkEntity;
import minefantasy.mfr.cogwork.PowerArmour;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of cogwork suits (1.12.2 MineFantasyHUD): the jump key, the fuel gauge (while worn or looked at), the
 * helmet's view slit when the suit is plated, and hiding the wearer, whom the suit's model covers.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CogworkClient implements IGuiOverlay {

	private static final ResourceLocation HUD = MineFantasyReforged.id("textures/gui/hud_overlay.png");
	private static final ResourceLocation HELMET = MineFantasyReforged.id("textures/gui/scopes/cogwork_helm.png");

	private CogworkClient() {}

	public static boolean isJumping(Player player)
	{
		return player instanceof LocalPlayer local && local.input.jumping;
	}

	@SubscribeEvent
	public static void register(RegisterGuiOverlaysEvent event)
	{
		event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "cogwork", new CogworkClient());
		MinecraftForge.EVENT_BUS.addListener(CogworkClient::hideWearer);
	}

	private static void hideWearer(RenderPlayerEvent.Pre event)
	{
		if (PowerArmour.isWearing(event.getEntity()))
			event.setCanceled(true);
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height)
	{
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.options.hideGui)
			return;
		CogworkEntity suit = PowerArmour.getSuit(player);
		if (suit != null)
		{
			if (suit.isFullyArmoured() && minecraft.options.getCameraType().isFirstPerson())
			{
				RenderSystem.enableBlend();
				graphics.blit(HELMET, 0, 0, 0F, 0F, width, height, width, height);
				RenderSystem.disableBlend();
			}
			fuelGauge(graphics, width, suit);
		}
		else if (minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof CogworkEntity looked)
			fuelGauge(graphics, width, looked);
	}

	/** Top right (1.12.2 renderCogworkFuel) */
	private static void fuelGauge(GuiGraphics graphics, int width, CogworkEntity suit)
	{
		int x = width - 176;
		int y = 4;
		graphics.blit(HUD, x, y, 84, 38, 172, 20);
		int filled = (int) (160 * suit.getFuelFraction());
		graphics.blit(HUD, x + 6 + 160 - filled, y + 11, 90, 20, filled, 3);
	}
}

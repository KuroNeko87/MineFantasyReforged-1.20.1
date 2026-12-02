/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.stamina;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.stamina.ClientStamina;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The stamina bar, by default in the bottom-right corner; it flashes when something needs more than you have, and
 * shows the numbers while the inventory is open (1.12.2 MineFantasyHUD.renderStaminaBar)
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class StaminaHud implements IGuiOverlay {

	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/gui/hud_overlay.png");
	private static final int WIDTH = 81;

	private StaminaHud() {}

	@SubscribeEvent
	public static void register(RegisterGuiOverlaysEvent event)
	{
		event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "stamina_bar", new StaminaHud());
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height)
	{
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.options.hideGui || !Stamina.affects(player) || minefantasy.mfr.cogwork.PowerArmour.isWearing(player))
			return;
		float max = ClientStamina.max;
		float value = ClientStamina.value;
		float fraction = max > 0 ? Math.min(1F, value / max) : 0F;
		int filled = (int) Math.min(WIDTH, WIDTH * fraction);
		int x = orient(width, MFRConfig.client(MFRConfig.STAMINA_BAR_X_ORIENT)) + MFRConfig.client(MFRConfig.STAMINA_BAR_X);
		int y = orient(height, MFRConfig.client(MFRConfig.STAMINA_BAR_Y_ORIENT)) + MFRConfig.client(MFRConfig.STAMINA_BAR_Y);
		graphics.blit(TEXTURE, x, y, 0, 0, WIDTH, 5);
		graphics.blit(TEXTURE, x + offset(filled, MFRConfig.client(MFRConfig.STAMINA_BAR_DIRECTION)), y, 0, 5, filled, 5);
		if (ClientStamina.flash > 0 && player.tickCount % 10 < 5)
			graphics.blit(TEXTURE, x, y, 0, 10, WIDTH, 5);
		if (minecraft.screen instanceof InventoryScreen)
		{
			String text = (int) value + " / " + (int) max;
			int colour = ClientStamina.bonus > 0 ? ChatFormatting.AQUA.getColor() : 0xFFFFFF;
			graphics.drawString(minecraft.font, text, x + 41 - minecraft.font.width(text) / 2, y - 2, colour, true);
			// Fat in grams: orange past the threshold, red past half again (1.12.2 fatTxt)
			String fat = (int) ClientStamina.fat + " grams";
			int threshold = MFRConfig.get(MFRConfig.FOOD_FAT_THRESHOLD);
			int fatColour = ClientStamina.fat > threshold * 1.5F ? 0xFF5555 : ClientStamina.fat > threshold ? 0xFFAA00 : 0xFFFFFF;
			graphics.drawString(minecraft.font, fat, x - 30 - minecraft.font.width(fat) / 2, y - 2, fatColour, true);
		}
	}

	private static int orient(int size, int setting)
	{
		return setting < 0 ? 0 : setting > 0 ? size : size / 2;
	}

	/** Where the fill starts so it empties towards the configured side (1.12.2 modifyMetre) */
	private static int offset(int filled, int direction)
	{
		int gap = filled == WIDTH ? 0 : WIDTH - filled - 1;
		if (direction == 0)
			return gap / 2;
		if (direction > 0)
			return gap;
		return 0;
	}
}

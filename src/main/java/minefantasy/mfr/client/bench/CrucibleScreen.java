/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.menu.CrucibleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Crucible (1.12.2 GuiCrucible): grid, output, a lock over the output under hardcore ingots, flame and progress */
public class CrucibleScreen extends AbstractContainerScreen<CrucibleMenu> {

	private static final ResourceLocation BASIC = MineFantasyReforged.id("textures/gui/crucible.png");
	private static final ResourceLocation ADVANCED = MineFantasyReforged.id("textures/gui/crucible_advanced.png");
	private static final ResourceLocation MYTHIC = MineFantasyReforged.id("textures/gui/crucible_mythic.png");

	public CrucibleScreen(CrucibleMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 176;
		imageHeight = 186;
	}

	private ResourceLocation texture()
	{
		return menu.getTier() >= 2 ? MYTHIC : menu.getTier() == 1 ? ADVANCED : BASIC;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		ResourceLocation texture = texture();
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		if (menu.getTemperature() > 0)
			graphics.blit(texture, leftPos + 81, topPos + 75, 243, 0, 14, 12);
		int progress = Math.round(54 * menu.getProgress());
		if (progress > 0)
			graphics.blit(texture, leftPos + 61, topPos + 70, 189, 0, progress, 2);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		// drawn over the slot, so the locked output shows through its icon
		if (menu.isLocked() && menu.getSlot(9).hasItem())
		{
			graphics.pose().pushPose();
			graphics.pose().translate(0, 0, 300);
			graphics.blit(texture(), 128, 31, 225, 2, 18, 18);
			graphics.pose().popPose();
		}
	}
}

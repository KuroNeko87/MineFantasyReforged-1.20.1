/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.menu.AnvilMenu;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Anvil (1.12.2 GuiAnvilMF): the project name, progress bar and the hammer and anvil tiers it needs. The work itself
 * happens by hitting the anvil, not in this screen.
 */
public class AnvilScreen extends AbstractContainerScreen<AnvilMenu> {

	private static final int OFFSET = 28;
	private final ResourceLocation texture;

	public AnvilScreen(AnvilMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 235;
		imageHeight = 210;
		AnvilBlockEntity anvil = menu.getAnvil();
		String name = anvil != null ? BuiltInRegistries.BLOCK.getKey(anvil.getBlockState().getBlock()).getPath() : "anvil_iron";
		texture = MineFantasyReforged.id("textures/gui/" + name + ".png");
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		AnvilBlockEntity anvil = menu.getAnvil();
		if (anvil == null || !anvil.hasProject() || !anvil.knowsCraft(minecraft.player))
			return;
		if (isHovering(OFFSET - 20, 0, 20, 20, mouseX, mouseY))
			graphics.renderTooltip(font, BenchGui.requirement(anvil.getRequiredTool().getDisplayName(), anvil.getRequiredToolTier()), mouseX, mouseY);
		if (isHovering(176 + OFFSET, 0, 20, 20, mouseX, mouseY))
			graphics.renderTooltip(font, BenchGui.requirement(Component.translatable("tooltype.anvil"), anvil.getRequiredAnvilTier()), mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		AnvilBlockEntity anvil = menu.getAnvil();
		if (anvil == null)
			return;
		int progress = (int) (160F * anvil.getProgress());
		if (progress > 0)
			graphics.blit(texture, leftPos + 8 + OFFSET, topPos + 21, 0, 210, progress, 3);
		if (anvil.hasProject() && anvil.knowsCraft(minecraft.player))
		{
			BenchGui.drawToolIcon(graphics, "anvil", anvil.getRequiredAnvilTier(), leftPos + 176 + OFFSET, topPos,
					anvil.getTier() >= anvil.getRequiredAnvilTier());
			BenchGui.drawToolIcon(graphics, anvil.getRequiredTool().getName(), anvil.getRequiredToolTier(), leftPos - 20 + OFFSET, topPos,
					ToolHelper.isToolSufficient(minecraft.player.getMainHandItem(), anvil.getRequiredTool(), anvil.getRequiredToolTier()));
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		AnvilBlockEntity anvil = menu.getAnvil();
		Component name = anvil == null ? Component.empty() : anvil.knowsCraft(minecraft.player) ? anvil.getResultName() : Component.literal("????");
		graphics.drawString(font, name, 10 + OFFSET, 8, 0x000000, false);
	}
}

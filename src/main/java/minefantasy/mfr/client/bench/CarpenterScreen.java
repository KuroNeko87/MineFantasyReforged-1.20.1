/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.menu.CarpenterMenu;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Carpenter bench (1.12.2 GuiCarpenterMF): project name, progress bar and the tool and bench tiers */
public class CarpenterScreen<M extends CarpenterMenu> extends AbstractContainerScreen<M> {

	private static final ResourceLocation CARPENTER = MineFantasyReforged.id("textures/gui/carpenter.png");
	private static final int WIDTH = 176;
	private final ResourceLocation texture;

	public CarpenterScreen(M menu, Inventory inventory, Component title)
	{
		this(menu, inventory, title, CARPENTER);
	}

	protected CarpenterScreen(M menu, Inventory inventory, Component title, ResourceLocation texture)
	{
		super(menu, inventory, title);
		this.texture = texture;
		imageWidth = 195;
		imageHeight = 240;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		CarpenterBlockEntity bench = menu.getBench();
		if (bench == null || !bench.hasProject() || !bench.knowsCraft(minecraft.player))
			return;
		if (isHovering(-20, 0, 20, 20, mouseX, mouseY))
			graphics.renderTooltip(font, BenchGui.requirement(bench.getRequiredTool().getDisplayName(), bench.getRequiredToolTier()), mouseX, mouseY);
		if (isHovering(WIDTH, 0, 20, 20, mouseX, mouseY))
			graphics.renderTooltip(font, BenchGui.requirement(Component.translatable("tooltype." + bench.getBenchIcon()), bench.getRequiredBenchTier()), mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		CarpenterBlockEntity bench = menu.getBench();
		if (bench == null)
			return;
		int progress = (int) (160F * bench.getProgress());
		if (progress > 0)
			graphics.blit(texture, leftPos + 8, topPos + 21, 0, 240, progress, 3);
		if (bench.hasProject() && bench.knowsCraft(minecraft.player))
		{
			BenchGui.drawToolIcon(graphics, bench.getBenchIcon(), bench.getRequiredBenchTier(), leftPos + WIDTH, topPos,
					CarpenterBlockEntity.TIER >= bench.getRequiredBenchTier());
			BenchGui.drawToolIcon(graphics, bench.getRequiredTool().getName(), bench.getRequiredToolTier(), leftPos - 20, topPos,
					ToolHelper.isToolSufficient(minecraft.player.getMainHandItem(), bench.getRequiredTool(), bench.getRequiredToolTier()));
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		CarpenterBlockEntity bench = menu.getBench();
		Component name = bench == null ? Component.empty() : bench.knowsCraft(minecraft.player) ? bench.getResultName() : Component.literal("????");
		graphics.drawString(font, name, 10, 8, 0x000000, false);
	}
}

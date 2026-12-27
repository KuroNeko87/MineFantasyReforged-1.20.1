/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.blockentity.FirepitBlockEntity;
import minefantasy.mfr.blockentity.KitchenBenchBlockEntity;
import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The bars above the hotbar while looking at a bench (1.12.2 MineFantasyHUD.renderCraftMetre / renderQualityBalance):
 * project and progress on the anvil and carpenter bench, the anvil's quality marker, and the forge's temperature and
 * fuel.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BenchHud implements IGuiOverlay {

	private static final int BAR = 160;

	private BenchHud() {}

	@SubscribeEvent
	public static void register(RegisterGuiOverlaysEvent event)
	{
		event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "bench_metre", new BenchHud());
	}

	@Override
	public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height)
	{
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.options.hideGui || minecraft.screen != null || minecraft.level == null)
			return;
		HitResult hit = minecraft.hitResult;
		if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK)
			return;
		BlockEntity blockEntity = minecraft.level.getBlockEntity(blockHit.getBlockPos());
		int x = width / 2 - 86;
		int y = height - 69;
		Font font = minecraft.font;
		if (blockEntity instanceof AnvilBlockEntity anvil)
		{
			boolean knows = anvil.knowsCraft(player);
			metre(graphics, font, x, y, anvil.getProgress(), knows ? anvil.getResultName() : Component.literal("????"));
			if (knows && anvil.hasProject())
			{
				BenchGui.drawToolIcon(graphics, anvil.getRequiredTool().getName(), anvil.getRequiredToolTier(), x - 20, y,
						ToolHelper.isToolSufficient(player.getMainHandItem(), anvil.getRequiredTool(), anvil.getRequiredToolTier()));
				BenchGui.drawToolIcon(graphics, "anvil", anvil.getRequiredAnvilTier(), x + 172, y, anvil.getTier() >= anvil.getRequiredAnvilTier());
			}
			qualityBalance(graphics, x, y + 17, anvil.getQualityBalance(), anvil.getThreshold(), anvil.getSuperThreshold());
		}
		else if (blockEntity instanceof KitchenBenchBlockEntity kitchen
				&& (kitchen.isFilthy() || ToolHelper.getToolType(player.getMainHandItem()) == minefantasy.mfr.tool.Tool.WASH))
			// how dirty it is, when it's too dirty to work or a wash cloth is in hand (1.12.2 renderCraftMetre)
			metre(graphics, font, x, y, kitchen.getDirt() / KitchenBenchBlockEntity.getMaxDirt(),
					Component.translatable("gui.kitchen_bench_dirty_progress"));
		else if (blockEntity instanceof FirepitBlockEntity firepit && firepit.getFuel() > 0)
			metre(graphics, font, x, y, (float) firepit.getFuel() / FirepitBlockEntity.MAX_FUEL, firepit.getStatusLine());
		else if (blockEntity instanceof CarpenterBlockEntity bench)
		{
			boolean knows = bench.knowsCraft(player);
			metre(graphics, font, x, y, bench.getProgress(), knows ? bench.getResultName() : Component.literal("????"));
			if (knows && bench.hasProject())
				BenchGui.drawToolIcon(graphics, bench.getRequiredTool().getName(), bench.getRequiredToolTier(), x - 20, y,
						ToolHelper.isToolSufficient(player.getMainHandItem(), bench.getRequiredTool(), bench.getRequiredToolTier()));
		}
		else if (blockEntity instanceof minefantasy.mfr.blockentity.CrossbowBenchBlockEntity bench && !bench.findResult().isEmpty())
			metre(graphics, font, x, y, bench.getProgress(), bench.findResult().getHoverName());
		else if (blockEntity instanceof minefantasy.mfr.blockentity.BombBenchBlockEntity bench && !bench.findResult().isEmpty())
			metre(graphics, font, x, y, bench.getProgress(), bench.findResult().getHoverName());
		else if (blockEntity instanceof minefantasy.mfr.storage.StorageBoxBlockEntity box && !box.getStored().isEmpty())
			// what a box holds and how full it is (1.12.2 TileEntityAmmoBox as IBasicMetre)
			metre(graphics, font, x, y, box.getFill(), box.getMetreName());
		else if (blockEntity instanceof ForgeBlockEntity forge)
			metre(graphics, font, x, y, forge.getMaxFuel() > 0 ? forge.getFuel() / forge.getMaxFuel() : 0F, forge.getStatusLine());
	}

	/** Name plate with a progress bar under it */
	private static void metre(GuiGraphics graphics, Font font, int x, int y, float fraction, Component name)
	{
		graphics.blit(BenchGui.HUD, x, y, 84, 0, 172, 20);
		int width = (int) Math.ceil(BAR * Math.min(1F, fraction));
		if (width > 0)
			graphics.blit(BenchGui.HUD, x + 6, y + 12, 90, 20, width, 3);
		graphics.drawString(font, name, x + 86 - font.width(name) / 2, y + 3, 0x000000, false);
	}

	/** The anvil's marker with the damage threshold (outer ticks) and the perfect zone (inner ticks) */
	private static void qualityBalance(GuiGraphics graphics, int x, int y, float marker, float threshold, float superThreshold)
	{
		int centre = x + 5 + BAR / 2;
		graphics.blit(BenchGui.HUD, x, y, 84, 23, 172, 10);
		graphics.blit(BenchGui.HUD, (int) (centre + marker * BAR / 2F), y + 1, 84, 33, 3, 5);
		int outer = (int) (threshold / 2F * BAR);
		graphics.blit(BenchGui.HUD, centre - outer - 1, y + 1, 87, 33, 2, 4);
		graphics.blit(BenchGui.HUD, centre + outer, y + 1, 89, 33, 2, 4);
		int inner = (int) (superThreshold / 2F * BAR);
		graphics.blit(BenchGui.HUD, centre - inner, y + 1, 91, 33, 1, 4);
		graphics.blit(BenchGui.HUD, centre + inner, y + 1, 91, 33, 1, 4);
	}
}

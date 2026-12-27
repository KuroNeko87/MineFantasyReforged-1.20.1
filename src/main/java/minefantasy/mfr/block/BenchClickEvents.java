/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.blockentity.BloomeryBlockEntity;
import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Left clicks on the anvil, carpenter bench and a bloomery holding a bloom (1.12.2 onBlockClicked). The click crafts; with a crafting tool in
 * hand (or in creative) it doesn't also start breaking the block, so hammering never knocks the anvil down.
 * Bare-handed left clicks on the bench still craft hands-only recipes and mine it slowly, like 1.12.2. Sneaking skips
 * all of this and just breaks the block, in survival or creative.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class BenchClickEvents {

	private BenchClickEvents() {}

	@SubscribeEvent
	public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event)
	{
		if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START)
			return;
		Player player = event.getEntity();
		// sneaking always breaks the block: kitchen benches take any MFR tool as a working tool, so nothing else could
		if (player.isShiftKeyDown())
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		BlockEntity blockEntity = level.getBlockEntity(pos);
		ItemStack held = player.getMainHandItem();
		if (blockEntity instanceof AnvilBlockEntity anvil)
		{
			boolean working = AnvilBlock.isWorkingTool(held);
			if (player instanceof ServerPlayer serverPlayer)
				AnvilBlock.leftClick(serverPlayer, anvil, Vec3.atCenterOf(pos).add(0, 0.4, 0));
			if (working)
				event.setCanceled(true);
		}
		else if (blockEntity instanceof CarpenterBlockEntity bench && CarpenterBlock.hasRoom(level, pos))
		{
			if (player instanceof ServerPlayer serverPlayer)
				bench.tryCraft(serverPlayer);
			if (CarpenterBlock.isWorkingTool(held))
				event.setCanceled(true);
		}
		else if (blockEntity instanceof minefantasy.mfr.blockentity.CrossbowBenchBlockEntity bench && CrossbowBenchBlock.hasRoom(level, pos)
				&& minefantasy.mfr.recipe.GridRecipe.knowsResearch(player, CrossbowBenchBlock.RESEARCH))
		{
			if (player instanceof ServerPlayer serverPlayer)
				bench.tryCraft(serverPlayer);
			if (ToolHelper.getToolType(held) == Tool.SPANNER)
				event.setCanceled(true);
		}
		else if (blockEntity instanceof minefantasy.mfr.blockentity.BombBenchBlockEntity bench
				&& minefantasy.mfr.recipe.GridRecipe.knowsResearch(player, BombBenchBlock.RESEARCH))
		{
			if (!level.isClientSide)
				bench.tryCraft(player, false);
			if (ToolHelper.getToolType(held) == Tool.SPANNER)
				event.setCanceled(true);
		}
		else if (blockEntity instanceof TanningRackBlockEntity rack)
		{
			// tool strokes work the hide instead of breaking the rack
			if (player instanceof ServerPlayer serverPlayer)
			{
				rack.setKnownResearch(TanningRackBlockEntity.researchOf(serverPlayer));
				if (rack.interact(serverPlayer, true))
					event.setCanceled(true);
			}
			else if (!rack.getHung().isEmpty() && ToolHelper.getToolType(held) != Tool.HANDS && ToolHelper.getToolType(held) != Tool.OTHER)
				event.setCanceled(true);
		}
		else if (blockEntity instanceof BloomeryBlockEntity bloomery && level.getBlockState(pos).getValue(BloomeryBlock.BLOOM))
		{
			Tool tool = ToolHelper.getToolType(held);
			if (tool == Tool.HAMMER || tool == Tool.HEAVY_HAMMER)
			{
				if (player instanceof ServerPlayer serverPlayer)
					bloomery.tryHammer(serverPlayer);
				event.setCanceled(true);
			}
		}
	}
}

/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.tool;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The stone age start (1.12.2 MFREventHandler.playerMineBlock, "Allow Stone-Age"): punching stone with a bare hand
 * knocks off 1-3 sharp rocks, and cutting leaves with a sharp rock gives sticks (1 in 5) and vines (1 in 3), 1-3 each.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class StoneAgeEvents {

	private StoneAgeEvents() {}

	@SubscribeEvent
	public static void onBreak(BlockEvent.BreakEvent event)
	{
		Player player = event.getPlayer();
		if (!(event.getLevel() instanceof Level level) || level.isClientSide || player == null || player.isCreative()
				|| player instanceof FakePlayer || !MFRConfig.get(MFRConfig.ALLOW_STONE_AGE))
			return;
		BlockState state = event.getState();
		ItemStack held = player.getMainHandItem();
		RandomSource random = level.random;
		if (held.isEmpty() && (state.is(Tags.Blocks.STONE) || state.is(BlockTags.BASE_STONE_OVERWORLD)))
			Block.popResource(level, event.getPos(), new ItemStack(MFRItems.SHARP_ROCK.get(), random.nextInt(3) + 1));
		else if (held.is(MFRItems.SHARP_ROCK.get()) && state.is(BlockTags.LEAVES))
		{
			if (random.nextInt(5) == 0)
				Block.popResource(level, event.getPos(), new ItemStack(Items.STICK, random.nextInt(3) + 1));
			if (random.nextInt(3) == 0)
				Block.popResource(level, event.getPos(), new ItemStack(MFRItems.VINE.get(), random.nextInt(3) + 1));
		}
	}
}

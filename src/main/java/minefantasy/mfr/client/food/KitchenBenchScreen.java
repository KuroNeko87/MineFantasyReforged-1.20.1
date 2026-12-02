/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.food;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.block.KitchenBenchBlock;
import minefantasy.mfr.client.bench.CarpenterScreen;
import minefantasy.mfr.menu.KitchenBenchMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Kitchen bench (1.12.2 GuiKitchenBench): the carpenter's screen in the bench's stone */
public class KitchenBenchScreen extends CarpenterScreen<KitchenBenchMenu> {

	public KitchenBenchScreen(KitchenBenchMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title, texture(menu));
	}

	private static ResourceLocation texture(KitchenBenchMenu menu)
	{
		String stone = menu.getBench() != null && menu.getBench().getBlockState().getBlock() instanceof KitchenBenchBlock kitchen
				? kitchen.getStone() : "granite";
		return MineFantasyReforged.id("textures/gui/kitchen_bench_" + stone + ".png");
	}
}

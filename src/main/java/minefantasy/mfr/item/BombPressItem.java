/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.client.bench.BombPressRenderer;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Bomb press item, drawn with the block model */
public class BombPressItem extends MFRBlockItem {

	public BombPressItem(Block block, Properties properties)
	{
		super(block, properties, MFRRarity.COMMON);
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer)
	{
		consumer.accept(new IClientItemExtensions() {
			private BlockEntityWithoutLevelRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer()
			{
				if (renderer == null)
					renderer = new BombPressRenderer.Item();
				return renderer;
			}
		});
	}
}

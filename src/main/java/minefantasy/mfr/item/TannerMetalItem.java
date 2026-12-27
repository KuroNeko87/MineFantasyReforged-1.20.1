/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.client.bench.TanningRackRenderer;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Advanced tanning rack item, drawn with the rack model */
public class TannerMetalItem extends MFRBlockItem {

	public TannerMetalItem(Block block, Properties properties)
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
					renderer = new TanningRackRenderer.MetalItem();
				return renderer;
			}
		});
	}
}

/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.ForgeBlock;
import minefantasy.mfr.init.MFRItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Heating scenes. Each step shows only what the block really does (ForgeBlock / ForgeBlockEntity): fuel by right
 * click, lighting with flint and steel or a tinderbox, the blockstate heat steps 1-3 that follow the temperature,
 * heatable items put in by right click and taken out hot with tongs, burns without heat protection.
 */
public final class HeatingScenes {

	private HeatingScenes() {}

	/** Schematic forge_heating: a stone forge in the middle of a 5x5 plate */
	public static void forgeHeating(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(2, 1, 2);
		scene.title("forge_heating", "Heating Metal in a Forge");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(70)
				.text("A forge heats metal until it is hot enough to work at the anvil")
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(Items.COAL));
		scene.overlay().showText(70)
				.text("Right-click it with fuel such as coal or charcoal. Each fuel burns for a while at its own temperature")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(forge, Direction.WEST))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.overlay().showText(70)
				.text("Light the fuelled forge with flint and steel or a tinderbox")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(forge, Direction.WEST))
				.placeNearTarget();
		scene.idle(20);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.LIT, true).setValue(ForgeBlock.HEAT, 1), false);
		scene.idle(60);

		scene.overlay().showText(80)
				.text("The fire climbs slowly toward the fuel's temperature, and the flames grow with it")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(30);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.HEAT, 2), false);
		scene.idle(30);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.HEAT, 3), false);
		scene.idle(30);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick()
				.withItem(MFRItems.BAR.get().create("iron", 1));
		scene.overlay().showText(80)
				.text("Right-click with a metal bar or hunk to put it in. It heats while the forge burns, and cools when the fire is out")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_TONGS.get()));
		scene.overlay().showText(90)
				.text("Take the hot metal out by using tongs on the top of the forge. Using a lit forge without Blacksmith Attire sets you on fire")
				.attachKeyFrame()
				.colored(net.createmod.ponder.api.PonderPalette.RED)
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}

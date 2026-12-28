/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.BlastFurnaceBlock;
import minefantasy.mfr.block.BloomeryBlock;
import minefantasy.mfr.block.CrucibleBlock;
import minefantasy.mfr.init.MFRItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Smelting scenes. The bloomery (BloomeryBlock / BloomeryBlockEntity): ore with exactly its carbon, lit under open
 * sky, 15 seconds per ore into a bloom, hammered apart into hot bars. The crucible (CrucibleBlock /
 * CrucibleBlockEntity): heat from below, alloy ratios, firebrick walls from the fireclay crucible up, pouring into an
 * ingot mould. The blast furnace (BlastFurnaceBlock / BlastFurnaceBlockEntity): heater and chamber layout, carbon and
 * input dropping down, blast fuel, one result per chamber a minute, the fire burst, smoke through a chimney.
 */
public final class SmeltingScenes {

	private SmeltingScenes() {}

	/** Schematic bloomery: a bloomery under open sky */
	public static void bloomery(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bloomery = util.grid().at(2, 1, 2);
		scene.title("bloomery", "Smelting Ore in a Bloomery");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bloomery), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(70)
				.text("A bloomery turns ore into metal bars. It needs the research for the metal, such as Iron Smithing for iron")
				.pointAt(util.vector().topOf(bloomery))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().blockSurface(bloomery, Direction.WEST), Pointing.RIGHT, 60).rightClick()
				.withItem(new ItemStack(Items.RAW_IRON));
		scene.overlay().showText(90)
				.text("Right-click it to open it. Put in ore with exactly the carbon it needs, such as one coal for each ore")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(bloomery, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(bloomery), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.overlay().showText(90)
				.text("Light it with flint and steel, a fire charge or a tinderbox. It only works under open sky, and smelts each ore in 15 seconds")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bloomery))
				.placeNearTarget();
		scene.idle(60);
		scene.world().modifyBlock(bloomery, s -> s.setValue(BloomeryBlock.BLOOM, true), false);
		scene.idle(40);

		scene.overlay().showText(70)
				.text("The result is a bloom; the bloomery glows while it holds one")
				.pointAt(util.vector().topOf(bloomery))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(bloomery), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_HAMMER.get()));
		scene.idle(20);
		scene.world().createItemEntity(util.vector().topOf(bloomery), new Vec3(0, 0.15, 0), MFRItems.BAR.get().create("iron", 1));
		scene.overlay().showText(100)
				.text("Strike the bloom with a hammer, either click, with nothing solid above it. Each blow may knock out one hot bar; better hammers succeed more often")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bloomery))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(90)
				.text("From here the bars go to the forge to be heated, onto the anvil to be shaped, and the results into a trough to be quenched")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bloomery))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Schematic crucible: a stone crucible on a lit forge (left), a fireclay crucible in firebrick on a lit forge (right) */
	public static void crucible(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos stoneForge = util.grid().at(1, 1, 2);
		BlockPos stone = util.grid().at(1, 2, 2);
		BlockPos fireclayForge = util.grid().at(5, 1, 2);
		BlockPos fireclay = util.grid().at(5, 2, 2);
		scene.title("crucible", "Alloying in a Crucible");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(stoneForge), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(stone), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(90)
				.text("A crucible melts metals together into an alloy. Using one needs the Bronze Smithing research")
				.pointAt(util.vector().topOf(stone))
				.placeNearTarget();
		scene.idle(100);

		scene.world().modifyBlock(stone, s -> s.setValue(CrucibleBlock.ACTIVE, true), false);
		scene.overlay().showText(90)
				.text("It needs heat from below: a burning forge passes on its temperature, fire and lava give a little")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(stoneForge, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(stone), Pointing.DOWN, 60).rightClick()
				.withItem(MFRItems.BAR.get().create("copper", 1));
		scene.overlay().showText(100)
				.text("Open it and fill the grid in the alloy's ratio, such as two copper bars to one tin bar for bronze. A hot crucible melts them into the result")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(stone))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(util.vector().topOf(stone), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.INGOT_MOULD.get()));
		scene.overlay().showText(100)
				.text("With the hardcore ingots option, on by default, pour the result out by right-clicking with an ingot mould, then cool the filled mould in water")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(stone))
				.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(fireclayForge), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(4, 2, 1, 6, 2, 3), Direction.DOWN);
		scene.idle(20);
		scene.world().modifyBlock(fireclay, s -> s.setValue(CrucibleBlock.ACTIVE, true), false);
		scene.overlay().showText(100)
				.text("Stronger alloys need a fireclay crucible. It only heats up when walled in by firebrick on all four sides")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(fireclay))
				.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Schematic blast_furnace: crucible, heater, two chambers, chimney */
	public static void blastFurnace(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos crucible = util.grid().at(2, 1, 2);
		BlockPos heater = util.grid().at(2, 2, 2);
		BlockPos lower = util.grid().at(2, 3, 2);
		BlockPos top = util.grid().at(2, 4, 2);
		BlockPos chimney = util.grid().at(2, 5, 2);
		scene.title("blast_furnace", "Building a Blast Furnace");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(crucible), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 2, 1, 3, 2, 3), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(90)
				.text("A blast furnace refines metal, for example prepared iron into pig iron. It needs the Refining research")
				.pointAt(util.vector().topOf(heater))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showOutlineWithText(util.select().position(heater), 90)
				.text("The furnace stands on a heater: firebrick on its four corners, its four sides left open")
				.attachKeyFrame()
				.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(1, 3, 1, 3, 4, 3), Direction.DOWN);
		scene.idle(20);
		scene.overlay().showOutlineWithText(util.select().fromTo(lower, top), 90)
				.text("Chambers are stacked on top of it, each walled in by firebrick on its four sides")
				.attachKeyFrame()
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(top), Pointing.DOWN, 60).rightClick()
				.withItem(new ItemStack(MFRItems.PREPARED_IRON.get()));
		scene.overlay().showText(100)
				.text("Carbon, such as coal or coke, and the input go into the top chamber. They drop down one at a time into the chambers below")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(top, Direction.WEST))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(util.vector().blockSurface(heater, Direction.NORTH), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(MFRItems.COKE.get()));
		scene.world().modifyBlock(heater, s -> s.setValue(BlastFurnaceBlock.BURNING, true), false);
		scene.overlay().showText(90)
				.text("The heater burns blast fuel: coal, coal dust, coal blocks or coke")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(heater, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.world().setBlock(util.grid().at(1, 2, 2), Blocks.FIRE.defaultBlockState(), false);
		scene.world().setBlock(util.grid().at(3, 2, 2), Blocks.FIRE.defaultBlockState(), false);
		scene.world().setBlock(util.grid().at(2, 2, 1), Blocks.FIRE.defaultBlockState(), false);
		scene.world().setBlock(util.grid().at(2, 2, 3), Blocks.FIRE.defaultBlockState(), false);
		scene.overlay().showText(80)
				.text("Every minute each built chamber with carbon and an input turns one input into its result")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(lower, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(100)
				.text("Results fall into a crucible under the heater, or onto the ground, and fire bursts out of the heater's open sides")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(crucible))
				.placeNearTarget();
		scene.idle(60);
		scene.world().setBlock(util.grid().at(1, 2, 2), Blocks.AIR.defaultBlockState(), false);
		scene.world().setBlock(util.grid().at(3, 2, 2), Blocks.AIR.defaultBlockState(), false);
		scene.world().setBlock(util.grid().at(2, 2, 1), Blocks.AIR.defaultBlockState(), false);
		scene.world().setBlock(util.grid().at(2, 2, 3), Blocks.AIR.defaultBlockState(), false);
		scene.idle(60);

		scene.world().showSection(util.select().position(chimney), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
				.text("Smoke builds up inside and has to leave through the top, so put a chimney there. A chamber too full of smoke may explode")
				.attachKeyFrame()
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(chimney))
				.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}
}

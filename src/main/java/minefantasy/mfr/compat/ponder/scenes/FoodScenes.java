/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.FoodBlock;
import minefantasy.mfr.init.MFRItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Food scenes: the stove and oven on a forge or firepit (RoastBlock / RoastBlockEntity, FirepitBlockEntity's 100-200
 * degrees, the overheat and stoveCooksBasics defaults), the kitchen bench and its dirt (KitchenBenchBlock /
 * KitchenBenchBlockEntity), cakes cut with a knife (FoodBlock and its transformation recipes), the quern
 * (QuernBlock / QuernBlockEntity).
 */
public final class FoodScenes {

	private FoodScenes() {}

	/** Schematic cooking: a stove on a lit forge, an oven on a burning firepit */
	public static void cooking(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(1, 1, 2);
		BlockPos stove = util.grid().at(1, 2, 2);
		BlockPos firepit = util.grid().at(5, 1, 2);
		BlockPos oven = util.grid().at(5, 2, 2);
		scene.title("cooking", "Cooking on a Stove and in an Oven");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(firepit), Direction.DOWN);
		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(stove), Direction.DOWN);
		scene.world().showSection(util.select().position(oven), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
				.text("A stove or an oven cooks with the heat of a forge or a burning firepit underneath")
				.pointAt(util.vector().topOf(oven))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(stove), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(Items.BEEF));
		scene.overlay().showText(90)
				.text("Right-click it with food to put it on, and again to take it off. The stove fries, and also cooks any food a furnace can")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(stove))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(oven, Direction.WEST), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(MFRItems.RAW_BREAD.get()));
		scene.overlay().showText(80)
				.text("The oven bakes, such as raw bread into bread")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(oven, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(100)
				.text("Each dish needs heat within its own range. A firepit gives a gentle 100 to 200 degrees; a forge can be far hotter")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(firepit))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(80)
				.text("Food that gets too hot, or is left on too long, burns")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(stove))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Schematic kitchen_bench: a kitchen bench and a cake */
	public static void kitchenBench(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bench = util.grid().at(1, 1, 2);
		BlockPos cake = util.grid().at(3, 1, 2);
		scene.title("kitchen_bench", "The Kitchen Bench");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(90)
				.text("A kitchen bench works like a carpenter bench, for food: lay the recipe out inside, then work the top with the right tool or a bare hand")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(90)
				.text("Every recipe leaves it a little dirtier, less so for a skilled cook. Once it is filthy, nothing more can be made on it")
				.attachKeyFrame()
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(bench, Direction.WEST), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(MFRItems.WASH_CLOTH_WOOL.get()));
		scene.overlay().showText(80)
				.text("Scrub it clean by right-clicking a side with a wash cloth")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(bench, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(cake), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
				.text("Cakes, pies and cheese wheels are placed on solid ground, one per block, and break if you mine them")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(cake))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(cake), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_KNIFE.get()));
		scene.idle(10);
		scene.world().modifyBlock(cake, s -> s.setValue(FoodBlock.BITES, 1), false);
		scene.world().createItemEntity(util.vector().topOf(cake), new Vec3(0, 0.15, 0), new ItemStack(MFRItems.CAKE_SLICE.get()));
		scene.overlay().showText(80)
				.text("Use a knife on them to cut off a slice at a time")
				.pointAt(util.vector().topOf(cake))
				.placeNearTarget();
		scene.idle(30);
		scene.world().modifyBlock(cake, s -> s.setValue(FoodBlock.BITES, 2), false);
		scene.idle(60);
		scene.markAsFinished();
	}

	/** Schematic quern: a quern */
	public static void quern(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos quern = util.grid().at(2, 1, 2);
		scene.title("quern", "Grinding with a Quern");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(quern), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showControls(util.vector().blockSurface(quern, Direction.WEST), Pointing.RIGHT, 60).rightClick()
				.withItem(new ItemStack(Items.WHEAT));
		scene.overlay().showText(90)
				.text("A quern grinds things down, such as wheat into flour. Right-click a side to reach its slots")
				.pointAt(util.vector().blockSurface(quern, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(quern, Direction.WEST), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(MFRItems.CLAY_POT.get()));
		scene.overlay().showText(80)
				.text("Its recipes take an empty clay pot as well, which holds what is ground")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(quern, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(quern), Pointing.DOWN, 60).rightClick();
		scene.overlay().showText(90)
				.text("Right-click the top to turn the stone. Every quarter turn grinds one item")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(quern))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}

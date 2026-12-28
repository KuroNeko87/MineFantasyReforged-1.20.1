/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.material.MaterialHelper;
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
 * Workshop scenes: the carpenter bench (CarpenterBlock / CarpenterBlockEntity), tanning racks (TanningRackBlock /
 * TanningRackBlockEntity), repair kits (RepairKitBlock), the salvage bench (SalvageBlock), the crossbow bench
 * (CrossbowBenchBlock / CrossbowBenchBlockEntity) and the bomb crafting table and press (BombBenchBlock,
 * BombPressBlock and their block entities).
 */
public final class WorkshopScenes {

	private WorkshopScenes() {}

	private static ItemStack spanner()
	{
		return MaterialHelper.construct(MFRItems.STANDARD_SPANNER.get(), "iron");
	}

	/** Schematic carpenter: a carpenter bench */
	public static void carpenter(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bench = util.grid().at(2, 1, 2);
		scene.title("carpenter", "The Carpenter Bench");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
				.text("Many things are made at the carpenter bench, from the first stone tools to furniture and parts")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().blockSurface(bench, Direction.WEST), Pointing.RIGHT, 50).rightClick();
		scene.overlay().showText(90)
				.text("Right-click it with anything but the recipe's tool to open it, and lay the recipe out on its four by four grid")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(bench, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(bench), Pointing.DOWN, 60).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_HAMMER.get()));
		scene.overlay().showText(90)
				.text("Then right-click the top with the tool the recipe asks for, or with a bare hand, until it is made")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
				.text("Containers left over, such as buckets and bowls, go to the side slots. The bench needs free space above it")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Schematic tanning: shabby, refined and advanced racks */
	public static void tanning(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos shabby = util.grid().at(1, 1, 2);
		BlockPos refined = util.grid().at(2, 1, 2);
		BlockPos metal = util.grid().at(3, 1, 2);
		scene.title("tanning", "Tanning Hides");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(shabby, refined), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showControls(util.vector().topOf(refined), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.HIDE_SMALL.get()));
		scene.overlay().showText(80)
				.text("Tanning racks turn hides into leather. Right-click a rack with a hide to hang it up")
				.pointAt(util.vector().topOf(refined))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(refined), Pointing.DOWN, 60).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_KNIFE.get()));
		scene.overlay().showText(90)
				.text("Work it with the recipe's tool, either click, until it is done: a knife for hides, shears to cut leather into strips")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(refined))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
				.text("Better tools work faster, and the tool must be of the tier the recipe asks for. The shabby rack sometimes falls apart")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(shabby))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(metal), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
				.text("The advanced rack also has a lever: sneak and right-click, or give it a redstone signal, for a strong stroke without any tool, once a second")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(metal))
				.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Schematic repair_kit: basic, advanced and ornate kits */
	public static void repairKit(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos basic = util.grid().at(1, 1, 2);
		BlockPos ornate = util.grid().at(3, 1, 2);
		scene.title("repair_kit", "Repair Kits");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 2, 3, 1, 2), Direction.DOWN);
		scene.idle(15);

		ItemStack worn = new ItemStack(Items.IRON_SWORD);
		worn.setDamageValue(200);
		scene.overlay().showControls(util.vector().topOf(basic), Pointing.DOWN, 60).rightClick().withItem(worn);
		scene.overlay().showText(90)
				.text("Place a repair kit and right-click it with a damaged tool, weapon or armour piece. Each try may succeed and mend some of it")
				.pointAt(util.vector().topOf(basic))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(90)
				.text("The basic kit mends a quarter of the durability; the advanced and ornate kits mend it all, and succeed more often")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(2, 1, 2))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
				.text("A success may use the kit up. Its odds are shown on the kit")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(basic))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(80)
				.text("Only the ornate kit mends enchanted items, half their durability at a time")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(ornate))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Schematic salvage: a salvage bench */
	public static void salvage(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bench = util.grid().at(2, 1, 2);
		scene.title("salvage", "Salvaging Items");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);

		scene.world().createItemEntity(util.vector().topOf(bench).add(0, 0.5, 0), Vec3.ZERO, new ItemStack(Items.IRON_SWORD));
		scene.overlay().showText(80)
				.text("A salvage station breaks items back down into their parts. Drop the item onto it")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(bench), Pointing.DOWN, 50).rightClick();
		scene.overlay().showText(90)
				.text("Then right-click the station: up to four of the dropped items break down at once")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(100)
				.text("Each part comes back only by chance. It is better with a saw or hammer in hand, Artisanry above 10, the Scavenger research and a less worn item")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Schematic crossbow_bench: a crossbow bench */
	public static void crossbowBench(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bench = util.grid().at(2, 1, 2);
		scene.title("crossbow_bench", "Building Crossbows");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showControls(util.vector().blockSurface(bench, Direction.WEST), Pointing.RIGHT, 60).rightClick()
				.withItem(new ItemStack(MFRItems.CROSSBOW_STOCK_WOOD.get()));
		scene.overlay().showText(90)
				.text("Crossbows are put together at a crossbow bench. Open it and put in a stock and arms, and a mod or muzzle if you like")
				.pointAt(util.vector().blockSurface(bench, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(bench), Pointing.DOWN, 60).rightClick().withItem(spanner());
		scene.overlay().showText(90)
				.text("Then strike the top with a spanner, either click, until the crossbow is done. Better spanners take fewer strokes")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(70)
				.text("It needs the Crossbow Crafting research and free space above the bench")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	/** Schematic bomb_bench: a bomb crafting table with a bomb press on it */
	public static void bombBench(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bench = util.grid().at(2, 1, 2);
		BlockPos press = util.grid().at(2, 2, 2);
		scene.title("bomb_bench", "Making Bombs");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showControls(util.vector().blockSurface(bench, Direction.WEST), Pointing.RIGHT, 60).rightClick()
				.withItem(new ItemStack(MFRItems.BLACKPOWDER.get()));
		scene.overlay().showText(90)
				.text("Bombs, mines, bomb arrows and explosive quarrels are made at the bomb crafting table, with the Bomb Crafting research")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(90)
				.text("Open it and put in a casing, a powder, a filling and a fuse")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(bench, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(bench), Pointing.DOWN, 60).rightClick().withItem(spanner());
		scene.overlay().showText(80)
				.text("Strike the top with a spanner, either click, until it is built")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(press), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
				.text("A bomb press on top builds it in one push, when right-clicked or given a redstone signal")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(press))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}

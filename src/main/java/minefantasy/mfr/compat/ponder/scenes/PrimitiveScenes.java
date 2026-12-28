/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.FirepitBlock;
import minefantasy.mfr.init.MFRItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The stone age start (StoneAgeEvents with the default "allow stone age" option, FirepitBlock / FirepitBlockEntity,
 * TinderboxItem): sharp rocks from punching stone, sticks and vines from cutting leaves with a sharp rock, a firepit
 * fuelled with sticks or timber and lit with dry rocks, whose sparks catch one time in ten.
 */
public final class PrimitiveScenes {

	private PrimitiveScenes() {}

	/** Schematic stone_age: stone, oak leaves and a firepit */
	public static void stoneAge(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos stone = util.grid().at(1, 1, 1);
		BlockPos leaves = util.grid().at(3, 1, 1);
		BlockPos firepit = util.grid().at(2, 1, 3);
		scene.title("stone_age", "A Stone Age Start");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(stone), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(70)
				.text("Before metal there is stone. Breaking stone with a bare hand knocks loose one to three sharp rocks")
				.pointAt(util.vector().topOf(stone))
				.placeNearTarget();
		scene.idle(40);
		scene.world().destroyBlock(stone);
		scene.world().createItemEntity(util.vector().centerOf(stone), new Vec3(0, 0.2, 0), new ItemStack(MFRItems.SHARP_ROCK.get(), 2));
		scene.idle(40);

		scene.world().showSection(util.select().position(leaves), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
				.text("Cutting leaves with a sharp rock sometimes gives sticks, and more often vines")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(leaves))
				.placeNearTarget();
		scene.idle(40);
		scene.world().destroyBlock(leaves);
		scene.world().createItemEntity(util.vector().centerOf(leaves), new Vec3(0, 0.2, 0), new ItemStack(Items.STICK, 2));
		scene.world().createItemEntity(util.vector().centerOf(leaves), new Vec3(0.05, 0.2, 0), new ItemStack(MFRItems.VINE.get(), 1));
		scene.idle(50);

		scene.overlay().showText(70)
				.text("Sharp rocks, sticks and vines make the first tools at a carpenter bench, and two sharp rocks make dry rocks, a fire starter")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(leaves))
				.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().position(firepit), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(firepit), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.STICK));
		scene.idle(10);
		scene.world().modifyBlock(firepit, s -> s.setValue(FirepitBlock.PLANKS, true), false);
		scene.overlay().showText(70)
				.text("A firepit burns sticks or timber: right-click it with them")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(firepit))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(firepit), Pointing.DOWN, 60).rightClick().withItem(new ItemStack(MFRItems.DRY_ROCKS.get()));
		scene.overlay().showText(80)
				.text("Light it with dry rocks. Only one spark in ten catches, so keep trying; flint and steel always works")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(firepit))
				.placeNearTarget();
		scene.idle(40);
		scene.world().modifyBlock(firepit, s -> s.setValue(FirepitBlock.BURNING, true), false);
		scene.idle(50);
		scene.markAsFinished();
	}
}

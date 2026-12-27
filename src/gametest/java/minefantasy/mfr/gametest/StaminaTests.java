/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.stamina.Stamina;
import minefantasy.mfr.weapon.WeaponItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Stamina regeneration and hit costs against 1.12.2 (StaminaMechanics.getStaminaRegen, StaminaBar.getBaseRegenModifier,
 * StaminaMechanics.getWeaponModifier). Dodge costs: DodgeTests.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StaminaTests {

	private StaminaTests() {}

	/**
	 * One regeneration tick, unarmoured and empty-handed: max / 20 / regenSeconds × (regen config × 1.5 × 5/3), × 1.5
	 * when sneaking, × 1.5 at 2 health or less; nothing while the pause (idle) runs.
	 */
	@GameTest(template = "empty")
	public static void regenerationTick(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		try
		{
			if (!Stamina.affects(player))
				throw new IllegalStateException("stamina does not affect the test player");
			Method tick = Stamina.class.getDeclaredMethod("tick", net.minecraft.world.entity.player.Player.class);
			tick.setAccessible(true);
			float max = Stamina.getMax(player);
			float base = max / 20F / MFRConfig.getF(MFRConfig.STAMINA_REGEN_SECONDS) * MFRConfig.getF(MFRConfig.STAMINA_REGEN) * 1.5F * (5F / 3F);
			Object[][] cases = {{"plain", false, 20F, base}, {"sneaking", true, 20F, base * 1.5F}, {"2 health", false, 2F, base * 1.5F},
					{"sneaking at 2 health", true, 2F, base * 1.5F * 1.5F}};
			for (Object[] c : cases)
			{
				player.setShiftKeyDown((Boolean) c[1]);
				player.setHealth((Float) c[2]);
				Stamina.setValue(player, max / 2F);
				Stamina.setIdle(player, 0F);
				tick.invoke(null, player);
				float gained = Stamina.getValue(player) - max / 2F;
				if (!Gt.near(gained, (Float) c[3]))
					problems.add(c[0] + ": +" + gained + " per tick, 1.12.2 +" + c[3]);
			}
			player.setShiftKeyDown(false);
			player.setHealth(20F);
			Stamina.setValue(player, max / 2F);
			Stamina.setIdle(player, 40F);
			tick.invoke(null, player);
			if (Stamina.getValue(player) > max / 2F)
				problems.add("regenerated during the pause");
		}
		catch (ReflectiveOperationException | IllegalStateException e)
		{
			problems.add(e.toString());
		}
		Gt.remove(player);
		Gt.check(helper, "regenerationTick", problems, "plain, sneaking, low health, pause");
	}

	/**
	 * Cost of a hit: empty hand 0; any other item 2; a sword 5; a digging tool 10 (1.12.2 ItemTool: pickaxe, axe,
	 * shovel); MineFantasy weapons their own drain; all × weapon config × decay modifiers.
	 */
	@GameTest(template = "empty")
	public static void hitCosts(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		WeaponItem mfrWeapon = null;
		for (Item item : ForgeRegistries.ITEMS)
			if (item instanceof WeaponItem w)
			{
				mfrWeapon = w;
				break;
			}
		Object[][] cases = {{ItemStack.EMPTY, 0F}, {new ItemStack(Items.STICK), 2F}, {new ItemStack(Items.IRON_SWORD), 5F},
				{new ItemStack(Items.IRON_PICKAXE), 10F}, {new ItemStack(Items.IRON_AXE), 10F}, {new ItemStack(Items.IRON_SHOVEL), 10F},
				// R4-09: hoes are DiggerItems in 1.20.1 but cost what any other item costs in 1.12.2 (ItemHoe was no ItemTool)
				{new ItemStack(Items.IRON_HOE), 2F}, {new ItemStack(Items.DIAMOND_HOE), 2F}};
		for (Object[] c : cases)
		{
			ItemStack held = (ItemStack) c[0];
			player.setItemInHand(InteractionHand.MAIN_HAND, held.copy());
			float expected = (Float) c[1] * MFRConfig.getF(MFRConfig.STAMINA_WEAPON) * Stamina.getDecayModifier(player, true, true);
			float actual = Stamina.getHitCost(player);
			if (!Gt.near(actual, expected))
				problems.add((held.isEmpty() ? "empty hand" : held.getItem().toString()) + ": " + actual + ", 1.12.2 " + expected);
		}
		if (mfrWeapon != null)
		{
			ItemStack weapon = minefantasy.mfr.material.MaterialHelper.construct(mfrWeapon, "steel");
			player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
			float expected = mfrWeapon.getStaminaDrainOnHit(weapon) * MFRConfig.getF(MFRConfig.STAMINA_WEAPON) * Stamina.getDecayModifier(player, true, true);
			if (!Gt.near(Stamina.getHitCost(player), expected))
				problems.add(mfrWeapon + ": " + Stamina.getHitCost(player) + ", expected its own drain " + expected);
		}
		// the hoe exclusion is for combat only: a hoe still tills
		net.minecraft.core.BlockPos soil = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
		helper.getLevel().setBlockAndUpdate(soil, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
		helper.getLevel().setBlockAndUpdate(soil.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
		net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(soil).add(0, 0.5, 0),
				net.minecraft.core.Direction.UP, soil, false);
		player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		if (!helper.getLevel().getBlockState(soil).is(net.minecraft.world.level.block.Blocks.FARMLAND))
			problems.add("an iron hoe no longer tills dirt: " + helper.getLevel().getBlockState(soil));
		Gt.remove(player);
		Gt.check(helper, "hitCosts", problems, "empty, other item, sword, digging tools, hoes (R4-09), MineFantasy weapon; hoe tills");
	}
}

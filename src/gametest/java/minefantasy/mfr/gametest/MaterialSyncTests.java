/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MFR-025: the server's material table (config, datapacks, jars) and its sync to clients. Fixtures in
 * data/mfr_gametest/minefantasyreforged/materials: gt_materials.json defines gt_testium (hardness 4.5, colour 0x0A141E)
 * and a nameless entry that must be skipped; z_gt_materials.json defines gt_testium again (hardness 9, colour 0xC80000)
 * and wins (R5-01: equal datapack priority, later resource id). The client side (two servers, disconnect, singleplayer) is checked by the
 * harness (V10 materials-server-a / -b, singleplayer-defaults).
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MaterialSyncTests {

	private MaterialSyncTests() {}

	@GameTest(template = "empty")
	public static void datapackMaterial(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		CustomMaterial testium = CustomMaterialRegistry.getMaterial("gt_testium");
		if (testium == CustomMaterialRegistry.NONE)
			problems.add("datapack material gt_testium not loaded");
		else
		{
			// R5-01 policy: same datapack priority, the later resource id (z_gt_materials) wins
			if (testium.getHardness() != 9F)
				problems.add("gt_testium hardness " + testium.getHardness() + ": z_gt_materials.json (9) must win over gt_materials.json (4.5)");
			if (testium.getColour() != 0xC80000 || testium.getMeltingPoint() != 1234 || testium.getRarity() != MFRRarity.UNCOMMON
					|| testium.getType() != CustomMaterialType.METAL_MATERIAL || testium.getArmourProtection(0) != 1.1F)
				problems.add("gt_testium fields not as defined: " + describe(testium));
			if (!CustomMaterialRegistry.getList(CustomMaterialType.METAL_MATERIAL).contains(testium))
				problems.add("gt_testium missing from the metal list");
			if (!testium.isMadeFrom(new ItemStack(Items.AMETHYST_SHARD)))
				problems.add("gt_testium ingredient (amethyst shard) not resolved");
		}
		for (String builtIn : List.of("steel", "bronze", "iron", "oak_wood"))
			if (CustomMaterialRegistry.getMaterial(builtIn) == CustomMaterialRegistry.NONE)
				problems.add("built-in material " + builtIn + " missing from the server table");
		Gt.check(helper, "datapackMaterial", problems, "datapack material, file precedence, built-in set kept");
	}

	/** Every material survives the packet with every field intact; the packet is registered server-to-client */
	@GameTest(template = "empty")
	public static void materialPacketRoundTrip(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		List<CustomMaterial> sent = List.copyOf(CustomMaterialRegistry.getValues());
		ByteBuf raw = Unpooled.buffer();
		try
		{
			FriendlyByteBuf buf = new FriendlyByteBuf(raw);
			new CustomMaterialRegistry.SyncPacket(sent).encode(buf);
			List<CustomMaterial> received = CustomMaterialRegistry.SyncPacket.decode(buf).materials();
			if (buf.readableBytes() != 0)
				problems.add(buf.readableBytes() + " unread byte(s)");
			if (received.size() != sent.size())
				problems.add(received.size() + " materials received of " + sent.size());
			for (int i = 0; i < Math.min(sent.size(), received.size()); i++)
				if (!describe(sent.get(i)).equals(describe(received.get(i))))
					problems.add("material " + sent.get(i).getName() + " changed: " + describe(sent.get(i)) + " -> " + describe(received.get(i)));
			for (int i = 0; i < Math.min(sent.size(), received.size()); i++)
				if (!sent.get(i).getIngredient().isEmpty() && !Arrays.equals(itemsOf(sent.get(i)), itemsOf(received.get(i))))
				{
					problems.add("ingredient of " + sent.get(i).getName() + " resolves differently after the packet");
					break;
				}
		}
		finally
		{
			raw.release();
		}
		if (Gt.indexOf(new CustomMaterialRegistry.SyncPacket(List.of()), NetworkDirection.PLAY_TO_CLIENT) < 0)
			problems.add("material SyncPacket is not registered as a server-to-client message");
		Gt.check(helper, "materialPacketRoundTrip", problems, sent.size() + " materials");
	}

	/**
	 * A received table replaces the one in use: changed values show on existing items at once, a removed material
	 * falls back to "none" without errors, and the original table can be put back. Runs within one tick and restores
	 * the server's table before returning, so no other test sees the replacement.
	 */
	@GameTest(template = "empty")
	public static void receivedTableReplaces(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		List<CustomMaterial> original = List.copyOf(CustomMaterialRegistry.getValues());
		CustomMaterial steel = CustomMaterialRegistry.getMaterial("steel");
		Item weapon = null;
		for (Item item : ForgeRegistries.ITEMS)
			if (item instanceof minefantasy.mfr.weapon.WeaponItem)
			{
				weapon = item;
				break;
			}
		try
		{
			ItemStack bronzeWeapon = weapon == null ? ItemStack.EMPTY : MaterialHelper.construct(weapon, "bronze");
			ItemStack steelWeapon = weapon == null ? ItemStack.EMPTY : MaterialHelper.construct(weapon, "steel");
			List<CustomMaterial> changed = new ArrayList<>();
			for (CustomMaterial m : original)
				if (m.getName().equals("bronze"))
					continue;   // removed
				else if (m == steel)
					changed.add(new CustomMaterial("steel", m.getType(), null, 0x123456, 99F, m.getDurability(), m.getFlexibility(), m.getSharpness(),
							m.getResistance(), m.getDensity(), m.getTier(), m.getRarity(), m.getEnchantability(), m.getCrafterTier(),
							m.getCrafterAnvilTier(), m.getCraftTimeModifier(), m.getMeltingPoint(), new float[] {1F, 1F, 1F}, m.isUnbreakable()));
				else
					changed.add(m);
			new CustomMaterialRegistry.SyncPacket(changed).install();
			if (CustomMaterialRegistry.getMaterial("steel").getHardness() != 99F)
				problems.add("received steel hardness not in use: " + CustomMaterialRegistry.getMaterial("steel").getHardness());
			if (CustomMaterialRegistry.getMaterial("bronze") != CustomMaterialRegistry.NONE)
				problems.add("removed material bronze still defined");
			if (CustomMaterialRegistry.getList(steel.getType()).stream().anyMatch(m -> m.getName().equals("bronze")))
				problems.add("removed material bronze still listed");
			if (!steelWeapon.isEmpty())
			{
				if (MaterialHelper.getMain(steelWeapon).getHardness() != 99F)
					problems.add("an existing steel item shows hardness " + MaterialHelper.getMain(steelWeapon).getHardness() + ", not the received 99");
				try
				{
					if (MaterialHelper.getMain(bronzeWeapon) != CustomMaterialRegistry.NONE)
						problems.add("an existing bronze item still resolves bronze");
					bronzeWeapon.getMaxDamage();
					bronzeWeapon.getHoverName();
					bronzeWeapon.getRarity();
				}
				catch (RuntimeException e)
				{
					problems.add("an item of a removed material throws " + e);
				}
			}
		}
		finally
		{
			new CustomMaterialRegistry.SyncPacket(original).install();
		}
		if (CustomMaterialRegistry.getMaterial("steel") != steel || CustomMaterialRegistry.getMaterial("bronze") == CustomMaterialRegistry.NONE)
			problems.add("server table not restored");
		Gt.check(helper, "receivedTableReplaces", problems, "changed value on existing items, removed material falls back, table restored");
	}

	static String describe(CustomMaterial m)
	{
		return m.getName() + "/" + m.getType() + "/" + Integer.toHexString(m.getColour()) + "/" + m.getHardness() + "/" + m.getDurability() + "/"
				+ m.getFlexibility() + "/" + m.getSharpness() + "/" + m.getResistance() + "/" + m.getDensity() + "/" + m.getTier() + "/" + m.getRarity()
				+ "/" + m.getEnchantability() + "/" + m.getCrafterTier() + "/" + m.getCrafterAnvilTier() + "/" + m.getCraftTimeModifier() + "/"
				+ m.getMeltingPoint() + "/" + m.getArmourProtection(0) + "," + m.getArmourProtection(1) + "," + m.getArmourProtection(2) + "/" + m.isUnbreakable();
	}

	private static String[] itemsOf(CustomMaterial m)
	{
		return Arrays.stream(m.getIngredient().getItems()).map(s -> String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()))).sorted().toArray(String[]::new);
	}
}

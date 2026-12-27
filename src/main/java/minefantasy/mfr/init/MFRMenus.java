/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.init;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.menu.AnvilMenu;
import minefantasy.mfr.menu.BigFurnaceMenu;
import minefantasy.mfr.menu.BlastFurnaceMenu;
import minefantasy.mfr.menu.BloomeryMenu;
import minefantasy.mfr.menu.CarpenterMenu;
import minefantasy.mfr.menu.KitchenBenchMenu;
import minefantasy.mfr.menu.CrucibleMenu;
import minefantasy.mfr.menu.QuernMenu;
import minefantasy.mfr.menu.ForgeMenu;
import minefantasy.mfr.menu.ResearchBenchMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Menu types (1.12.2 containers) */
public final class MFRMenus {

	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MineFantasyReforged.MOD_ID);

	public static final RegistryObject<MenuType<ResearchBenchMenu>> RESEARCH_BENCH = MENUS.register("research_bench",
			() -> IForgeMenuType.create(ResearchBenchMenu::new));

	public static final RegistryObject<MenuType<ForgeMenu>> FORGE = MENUS.register("forge",
			() -> IForgeMenuType.create(ForgeMenu::new));
	public static final RegistryObject<MenuType<AnvilMenu>> ANVIL = MENUS.register("anvil",
			() -> IForgeMenuType.create(AnvilMenu::new));
	public static final RegistryObject<MenuType<CarpenterMenu>> CARPENTER = MENUS.register("carpenter_bench",
			() -> IForgeMenuType.create(CarpenterMenu::new));
	public static final RegistryObject<MenuType<BloomeryMenu>> BLOOMERY = MENUS.register("bloomery",
			() -> IForgeMenuType.create(BloomeryMenu::new));
	public static final RegistryObject<MenuType<CrucibleMenu>> CRUCIBLE = MENUS.register("crucible",
			() -> IForgeMenuType.create(CrucibleMenu::new));
	public static final RegistryObject<MenuType<BigFurnaceMenu>> BIG_FURNACE = MENUS.register("big_furnace",
			() -> IForgeMenuType.create(BigFurnaceMenu::new));
	public static final RegistryObject<MenuType<BlastFurnaceMenu>> BLAST_FURNACE = MENUS.register("blast_furnace",
			() -> IForgeMenuType.create(BlastFurnaceMenu::new));
	public static final RegistryObject<MenuType<QuernMenu>> QUERN = MENUS.register("quern",
			() -> IForgeMenuType.create(QuernMenu::new));

	public static final RegistryObject<MenuType<KitchenBenchMenu>> KITCHEN_BENCH = MENUS.register("kitchen_bench",
			() -> IForgeMenuType.create(KitchenBenchMenu::new));

	public static final RegistryObject<MenuType<minefantasy.mfr.menu.CrossbowBenchMenu>> CROSSBOW_BENCH = MENUS.register("crossbow_bench",
			() -> IForgeMenuType.create(minefantasy.mfr.menu.CrossbowBenchMenu::new));

	public static final RegistryObject<MenuType<minefantasy.mfr.menu.BombBenchMenu>> BOMB_BENCH = MENUS.register("bomb_bench",
			() -> IForgeMenuType.create(minefantasy.mfr.menu.BombBenchMenu::new));

	private MFRMenus() {}
}

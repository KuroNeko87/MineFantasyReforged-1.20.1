/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.SkillProgress;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.List;

/**
 * /mfr (aliases /mf, /minefantasy). 1.12.2 only had "edit material/quality/unbreakable"; skills and research commands
 * are new and mostly useful for testing and server admins. Quality/unbreakable come back with the tools (M5).
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class MFRCommand {

	private static final DynamicCommandExceptionType UNKNOWN_RESEARCH = new DynamicCommandExceptionType(
			name -> Component.translatable("command.minefantasyreforged.research.unknown", name));
	private static final DynamicCommandExceptionType UNKNOWN_MATERIAL = new DynamicCommandExceptionType(
			name -> Component.translatable("command.minefantasyreforged.edit.unknown_material", name));
	private static final DynamicCommandExceptionType UNKNOWN_SKILL = new DynamicCommandExceptionType(
			name -> Component.literal("Unknown skill: " + name));

	private static final SuggestionProvider<CommandSourceStack> SKILLS = (context, builder) ->
			SharedSuggestionProvider.suggest(Arrays.stream(Skill.values()).map(Skill::getName), builder);
	private static final SuggestionProvider<CommandSourceStack> RESEARCH = (context, builder) ->
			SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(java.util.stream.Stream.of("all"),
					KnowledgeRegistry.getAll().stream().map(KnowledgeEntry::getName)), builder);
	private static final SuggestionProvider<CommandSourceStack> MATERIALS = (context, builder) ->
			SharedSuggestionProvider.suggest(CustomMaterialRegistry.getValues().stream().map(CustomMaterial::getName), builder);

	private MFRCommand() {}

	@SubscribeEvent
	public static void register(RegisterCommandsEvent event)
	{
		CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("mfr").requires(source -> source.hasPermission(2))
				.then(Commands.literal("skill")
						.then(Commands.literal("get").then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("skill", StringArgumentType.word()).suggests(SKILLS).executes(MFRCommand::getSkill))))
						.then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("skill", StringArgumentType.word()).suggests(SKILLS)
										.then(Commands.argument("level", IntegerArgumentType.integer(Skill.START_LEVEL, Skill.MAX_LEVEL))
												.executes(MFRCommand::setSkill)))))
						.then(Commands.literal("xp").then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("skill", StringArgumentType.word()).suggests(SKILLS)
										.then(Commands.argument("amount", IntegerArgumentType.integer())
												.executes(MFRCommand::addXP))))))
				.then(Commands.literal("research")
						.then(Commands.literal("unlock").then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("entry", StringArgumentType.word()).suggests(RESEARCH)
										.executes(context -> setResearch(context, true)))))
						.then(Commands.literal("lock").then(Commands.argument("player", EntityArgument.player())
								.then(Commands.argument("entry", StringArgumentType.word()).suggests(RESEARCH)
										.executes(context -> setResearch(context, false)))))
						.then(Commands.literal("list").then(Commands.argument("player", EntityArgument.player())
								.executes(MFRCommand::listResearch))))
				.then(Commands.literal("edit")
						.then(Commands.literal("material").then(Commands.argument("material", StringArgumentType.word())
								.suggests(MATERIALS).executes(MFRCommand::editMaterial))));
		dispatcher.register(root);
		dispatcher.register(Commands.literal("mf").requires(source -> source.hasPermission(2)).redirect(dispatcher.getRoot().getChild("mfr")));
		dispatcher.register(Commands.literal("minefantasy").requires(source -> source.hasPermission(2)).redirect(dispatcher.getRoot().getChild("mfr")));
	}

	private static Skill skill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		String name = StringArgumentType.getString(context, "skill");
		Skill skill = Skill.byName(name);
		if (skill == null)
			throw UNKNOWN_SKILL.create(name);
		return skill;
	}

	private static int getSkill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		Skill skill = skill(context);
		SkillProgress progress = PlayerData.get(player).getSkill(skill);
		context.getSource().sendSuccess(() -> Component.translatable("command.minefantasyreforged.skill.get", player.getDisplayName(),
				skill.getDisplayName(), progress.getLevel(), progress.getXP(), progress.getXPForLevel()), false);
		return progress.getLevel();
	}

	private static int setSkill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		Skill skill = skill(context);
		int level = IntegerArgumentType.getInteger(context, "level");
		Skills.setLevel(player, skill, level);
		context.getSource().sendSuccess(() -> Component.translatable("command.minefantasyreforged.skill.set", player.getDisplayName(),
				skill.getDisplayName(), level), true);
		return level;
	}

	private static int addXP(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		Skill skill = skill(context);
		int amount = IntegerArgumentType.getInteger(context, "amount");
		Skills.addXP(player, skill, amount);
		context.getSource().sendSuccess(() -> Component.translatable("command.minefantasyreforged.skill.xp", player.getDisplayName(),
				amount, skill.getDisplayName()), true);
		return amount;
	}

	private static int setResearch(CommandContext<CommandSourceStack> context, boolean unlock) throws CommandSyntaxException
	{
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		String name = StringArgumentType.getString(context, "entry");
		List<KnowledgeEntry> entries;
		if (name.equals("all"))
			entries = List.copyOf(KnowledgeRegistry.getAll());
		else
		{
			KnowledgeEntry entry = KnowledgeRegistry.get(name);
			if (entry == null)
				throw UNKNOWN_RESEARCH.create(name);
			entries = List.of(entry);
		}
		PlayerData data = PlayerData.get(player);
		for (KnowledgeEntry entry : entries)
		{
			if (unlock)
				ResearchLogic.unlock(player, entry);
			else
				data.removeResearch(entry.getName());
		}
		MFRNetwork.syncPlayerData(player);
		String key = unlock ? "command.minefantasyreforged.research.unlock" : "command.minefantasyreforged.research.lock";
		context.getSource().sendSuccess(() -> Component.translatable(key, player.getDisplayName(), name), true);
		return entries.size();
	}

	private static int listResearch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		List<String> names = PlayerData.get(player).getResearch().stream().sorted().toList();
		context.getSource().sendSuccess(() -> Component.translatable("command.minefantasyreforged.research.list",
				player.getDisplayName(), names.size(), String.join(", ", names)), false);
		return names.size();
	}

	/** 1.12.2 "/mf edit material": metals go in the main slot, woods in the haft slot */
	private static int editMaterial(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty() || (MaterialHelper.getMain(held) == CustomMaterialRegistry.NONE && MaterialHelper.getHaft(held) == CustomMaterialRegistry.NONE))
		{
			context.getSource().sendFailure(Component.translatable("command.minefantasyreforged.edit.no_material"));
			return 0;
		}
		String name = StringArgumentType.getString(context, "material");
		CustomMaterial material = CustomMaterialRegistry.getMaterial(name);
		if (material == CustomMaterialRegistry.NONE)
			throw UNKNOWN_MATERIAL.create(name);
		boolean woodInHaft = material.getType() == CustomMaterialType.WOOD_MATERIAL && MaterialHelper.getHaft(held) != CustomMaterialRegistry.NONE;
		MaterialHelper.setMaterial(held, woodInHaft ? MaterialHelper.SLOT_HAFT : MaterialHelper.SLOT_MAIN, material);
		context.getSource().sendSuccess(() -> Component.translatable("command.minefantasyreforged.edit.success"), false);
		return 1;
	}
}

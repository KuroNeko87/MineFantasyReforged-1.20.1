/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.network;

import minefantasy.mfr.client.ClientPacketHandlers;
import minefantasy.mfr.knowledge.Skill;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: play the level up chime and print "Your artisanry skill has increased to 5" */
public record LevelUpPacket(Skill skill, int level) {

	public void encode(FriendlyByteBuf buf)
	{
		buf.writeEnum(skill);
		buf.writeVarInt(level);
	}

	public static LevelUpPacket decode(FriendlyByteBuf buf)
	{
		return new LevelUpPacket(buf.readEnum(Skill.class), buf.readVarInt());
	}

	public void handle(Supplier<NetworkEvent.Context> context)
	{
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.levelUp(skill, level));
		context.get().setPacketHandled(true);
	}
}

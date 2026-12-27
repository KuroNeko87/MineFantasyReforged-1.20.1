/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/**
 * Calibration for the thread tests: a test-only channel whose handler records the thread it runs on, without
 * queueing. Gt.receiveOffThread is only trusted when this packet, delivered the same way, is handled on the delivering
 * thread. Accepts a missing or different version on the other side, so it never blocks a connection.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GtProbe {

	static SimpleChannel channel;
	static volatile String lastThread;

	private GtProbe() {}

	@SubscribeEvent
	public static void setup(FMLCommonSetupEvent event)
	{
		event.enqueueWork(() -> {
			channel = NetworkRegistry.newSimpleChannel(MineFantasyReforged.id("gt_probe"), () -> "1", version -> true, version -> true);
			channel.messageBuilder(Probe.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder(Probe::encode).decoder(Probe::decode)
					.consumerNetworkThread(Probe::handle).add();
		});
	}

	public record Probe() {
		void encode(FriendlyByteBuf buf)
		{
		}

		static Probe decode(FriendlyByteBuf buf)
		{
			return new Probe();
		}

		/** Runs where Forge dispatches it: never queued */
		void handle(Supplier<NetworkEvent.Context> context)
		{
			lastThread = Thread.currentThread().getName();
			context.get().setPacketHandled(true);
		}
	}
}

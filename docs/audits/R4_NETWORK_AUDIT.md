# R4 network packet audit

> **Correction (2026-12-27, run 20261227-173108, D-R4-19).** The central finding below was wrong. All 8 messages are
> registered in `MFRNetwork.register()` with `consumerMainThread`, which makes Forge wrap each handler in
> `enqueueWork`: every handler already runs on the game thread, in arrival order with vanilla packets. The audit read
> the handler bodies, not the registrations. Runtime evidence: the probe-calibrated GameTest thread tests and the V10
> client probes show game-thread handling for all 8, and the login, respawn and dimension syncs arrive. Withdrawn:
> R4-02, the thread-safety part of R4-03, and the client ordering defect of §2.4. Still valid: §1's disconnect point
> (queued work runs on a player whose disconnect was already handled; `r5_offhandAfterDisconnect`), the authority and
> validation results (no defect), and R4-04. The text below is kept as written, for the record.

Scope: the mod's channel `minefantasyreforged:main` (8 packets, `network/MFRNetwork.java`), each handler's whole
execution path including the methods it calls, compared with the 1.12.2 packets
(`DodgeCommandPacket`, `RemoveOffhandPacket`, `ResearchRequestPacket`, `PlayerDataPacket`, `LevelUpPacket`,
`StaminaPacket`). The audit is offline (source and bytecode). Runtime coverage is listed in §5; nothing here is a
runtime result.

The ports' menus send no custom packets (no `clickMenuButton` overrides, no menu packets): every workstation
interaction goes through vanilla container packets, which vanilla already handles on the game thread with
`stillValid` checks. The three client-to-server packets below are therefore the whole client-controlled surface.

## 1. Framework facts (Forge 47.3.0, checked in bytecode)

| Fact | Evidence | Consequence |
|---|---|---|
| Mod packets are dispatched on the Netty thread on both sides. | `ServerGamePacketListenerImpl.handleCustomPayload` and `ClientPacketListener.handleCustomPayload` call `NetworkHooks.onCustomPayload` first, before any `ensureRunningOnSameThread`. | A handler that does not use `enqueueWork` runs concurrently with the game tick. |
| `Context.enqueueWork` submits to the receiving side's `BlockableEventLoop` (`submitAsync` unless already on it). | `NetworkEvent$Context.enqueueWork` | Vanilla packets use the same queue (`PacketUtils.ensureRunningOnSameThread` → `executeIfPossible`), so queued mod work keeps its order relative to vanilla packets from the same connection. |
| Packet direction is enforced. | `IndexedMessageCodec` calls `NetworkHooks.validatePacketDirection`, which disconnects ("Illegal packet received, terminating connection") and throws when a packet arrives from the wrong side. | A client cannot send one of the 5 server-to-client packets to the server. |
| A packet that fails to decode disconnects the sender. | Decoder exceptions reach `Connection.exceptionCaught`. | Over-long or malformed payloads are rejected; the server keeps running. |
| Disconnects are processed in the server tick, queued tasks between ticks. | `Connection.tick`/`handleDisconnection` vs `MinecraftServer.pollTask` | Work queued just before a disconnect can run after the player was removed and saved. Queued work must check `player.hasDisconnected()`, as vanilla's queued packets check `isAcceptingMessages()`. |

## 2. Per-packet results

Legend: OK = correct; R4-03 = runs on the Netty thread (approved release blocker); n/a = not applicable to this packet.

### 2.1 ResearchPurchasePacket (client → server)

| Check | Result |
|---|---|
| Direction | OK: registered `PLAY_TO_SERVER`, enforced by Forge. |
| Sender | OK: `Context.getSender()`, null rejected. Name read with `readUtf(256)`; longer payloads fail to decode (disconnect). |
| Server authority | OK: the client sends only a name. Every condition is evaluated on the server from server state: entry exists, `isEasy` (perk, no artefacts, or the easy-research option), `canPurchase` (not pre-unlocked, parent unlocked, not already owned), `hasSkills`. Same conditions as 1.12.2 `InformationBase.onPurchase` + `ResearchLogic.tryUnlock`. |
| Costs | n/a: easy research is free in 1.12.2 too; entries that need artefacts are bought at the research table (vanilla menu), never through this packet. |
| Repeated / stale | OK by logic: the second request fails `canPurchase` (already owned), so research is added once. |
| Thread | **R4-03.** Indirect path also off-thread: `PlayerData.addResearch` (set written while the tick may save or sync it), `MFRTriggers.RESEARCH.fire` (advancement progress, not thread-safe), two `level.playSound` calls (iterate the level's player list), `MFRNetwork.syncPlayerData` (serialises the data while the tick may change it). |
| Disconnect while queued | Must be checked after the fix (`hasDisconnected`). |
| Distance, dimension, workstation, stamina, cooldown, items | n/a: 1.12.2 had none for this packet; none added (no defect justifies one). |

### 2.2 RemoveOffhandPacket (client → server)

| Check | Result |
|---|---|
| Direction, sender | OK (as above). The packet carries no data, so there is nothing to forge. |
| Server authority / item identity / quantity | OK: the server reads its own off-hand stack; only unstackable items (max stack size 1) move, as in 1.12.2. The port empties the off-hand slot before `Inventory.placeItemBackInInventory`, which merges into or fills main-inventory slots and drops the rest; no path creates or deletes items. Equivalent to 1.12.2 (`placeItemBackInInventory` then `offHandInventory.clear()`, same stack object). |
| Slot validation | OK: fixed slot (off-hand 0); no client index. |
| Repeated | OK by logic: after the first request the off-hand is empty. |
| Thread | **R4-03.** Inventory writes race with the game thread, e.g. a vanilla `SWAP_ITEM_WITH_OFFHAND` or a menu click being handled in the same tick: one side can read the stack before the other clears it, which is the duplication path. `placeItemBackInInventory` also sends slot packets. |
| Disconnect while queued | Must be checked after the fix, otherwise the item can move after the player was saved. |

### 2.3 DodgePacket (client → server)

| Check | Result |
|---|---|
| Direction, sender | OK. |
| Malformed / out-of-range | OK: the direction byte is clamped to -1…1 in `decode`. |
| Server authority | OK for the part the server owns: the server computes the cost itself (`getDodgeCost` from server-side armour bulk, off-hand shield and config) and charges it with `Stamina.tryAbility` (availability check, decay modifiers, fatigue). The leap itself is client movement, as in 1.12.2 (`commandDodge` leaps on the client, the server's `initDodge` mainly pays). Heavy armour (bulk > 1) pays nothing because the client refuses that dodge too. |
| Stamina | OK by logic; cost differs from 1.12.2 in rounding, see finding R4-04. |
| Repeated | Each request charges stamina, as each 1.12.2 `DodgeCommandPacket` did; extra requests only cost the sender. No cooldown existed in 1.12.2; none added. |
| Thread | **R4-03.** `Stamina.modify`/`setIdle` write the player's stamina data while the tick regenerates and syncs it (lost updates). |

### 2.4 SyncPlayerDataPacket, LevelUpPacket, StaminaSyncPacket, BalancePacket, SmithingData.SyncPacket (server → client)

| Check | Result |
|---|---|
| Direction | OK: `PLAY_TO_CLIENT`, enforced; client classes only reached through `DistExecutor` or plain static holders. |
| Authority | OK: the client only displays server data. Values come from the server, so no client-side validation is needed beyond decoding (enum ordinal and list sizes are checked by `FriendlyByteBuf`). |
| Thread | **R4-03** (and R4-02 for SmithingData). Indirect paths: `PlayerData.load` on the local player plus `CompatHooks.researchChanged` (JEI hides and shows recipes off-thread); `LevelUpPacket` plays a sound and adds a chat line off-thread; `SmithingData` swaps lists and calls `CompatHooks.smithingDataChanged` (JEI recipe manager off-thread); stamina and balance write static fields read by the HUD. |
| Ordering | **Defect, part of R4-03.** The login, respawn and dimension-change syncs are sent right after vanilla packets that create or replace the client's player. Vanilla handles those on the client thread later, while the mod's sync runs at once on the Netty thread: it can find no player yet (data dropped, `syncPlayerData` returns when `player == null`) or the player that is about to be replaced. Result: research and skills can be missing on the client after joining, respawning or changing dimension until the next sync. Queuing the handlers fixes the order, because both then run in arrival order on the client thread. |
| Integrated server | `SmithingData` statics are shared with the integrated server; the packet sets equal immutable copies, so no visible change, but the swap happens off-thread. Material sync (R5) must not clear the integrated server's own data when the client side resets (D-R4-08). |

## 3. Findings

| ID | Severity | Summary | Status |
|---|---|---|---|
| R4-03 | High | All 8 handlers run on the Netty thread (§2). Extended: the client-side ordering defect for login, respawn and dimension-change syncs (§2.4) and the missing disconnect check for queued work (§1) are part of the same fix. | approved → R5, release blocker |
| R4-02 | Low | SmithingData sync off-thread. | approved → R5, consolidated into R4-03, verified separately (V10 C-SMITH) |
| R4-04 | Low | Dodge cost loses 1.12.2's integer rounding (and the cogwork bulk of 5): 1.12.2 computes `int cost = (int)((15 or 10) * (bulk + 1))`, adds the integer shield cost, then `cost *= dodgeCostModifier` (rounded down again); the port keeps fractions (e.g. one medium piece, backward dodge: 18.75 instead of 18 before decay). | approved (D-R4-15) → R5 |

No authority defect was found: no packet lets the client choose an item, slot, quantity, price, skill value or
target. No rate limit or new restriction is proposed.

## 4. R5 fix pattern (R4-03)

```java
public void handle(Supplier<NetworkEvent.Context> context)
{
	NetworkEvent.Context ctx = context.get();
	ctx.enqueueWork(() -> {
		ServerPlayer player = ctx.getSender();
		if (player == null || player.hasDisconnected())
			return;
		// existing validation and mutation, unchanged, together on the server thread
	});
	ctx.setPacketHandled(true);
}
```

Client sync data that arrives before the client player exists (possible even when queued, e.g. a sync sent during
login handling) is not dropped: `ClientPacketHandlers` keeps the latest player-data tag and applies it when the local
player is created (D-R4-16). Queued server work holds no player reference beyond the lambda and re-checks
`hasDisconnected()`.

Client handlers queue a `DistExecutor` call into `ClientPacketHandlers`, which also takes over the static writes of
`StaminaSyncPacket` and `BalancePacket`. Preflight check N then becomes mandatory and stricter: a handler body may
contain only reading the context, `enqueueWork(...)` and `setPacketHandled(true)`, so no work can be added outside
the queued lambda later.

## 5. Regression coverage

| Area | Where | Kind |
|---|---|---|
| The 3 server-bound handlers run on the server thread | GameTests `NetworkTests.r5_*Thread`: the real packet is fed into the player's channel from a separate thread while the server thread is busy; a handler that queues its work cannot have changed anything when that thread returns | pending R4-03 |
| Legitimate requests succeed, invalid ones change nothing, repeats are idempotent, inventory/stamina/research stay consistent, wrong-direction and malformed packets disconnect | GameTests `NetworkTests` | required |
| Disconnect while work is queued | GameTests `NetworkTests.r5_*Disconnect` | pending R4-03 |
| Sync packets sent on login (after the vanilla login packet) and on `/reload` | GameTests `NetworkTests` (packets captured on the test channel) | required |
| The 5 client-bound handlers run on the client thread | Client harness (V10), same foreign-thread technique on a real client | pending R4-03 |
| Research and skills present on the client after join, respawn and dimension change | V10 against a dedicated server (release jar) | pending R4-03 |
| `/reload` reaches the client (smithing data; armour weights) | V10, datapack switched on the server | required; armour weights pending R3-03 |
| Material sync across two servers with different material sets, singleplayer afterwards | V10 | pending R4-02/MFR-025 |
| Packet floods (off-hand with vanilla hand swaps, research, dodges) and disconnect during a flood | V10 against a dedicated server; checked by item counts, stamina, research and the server log | required (consistency); passing before R5 does not prove safety, see below |

Server exceptions found in V10 count as the expected R4-03 failure only when the exception type is a race exception
(`ConcurrentModificationException`, index out of bounds), the reporting thread is a Netty IO thread and the stack
passes through one of the three handlers' `handle` methods; any other exception fails V10 (D-R4-16).

Real races are timing-dependent and may not show up in a given run, so the floods are a consistency check, not proof.
Multiplayer safety rests on the thread-ownership tests plus the strict check N, not on the floods passing.

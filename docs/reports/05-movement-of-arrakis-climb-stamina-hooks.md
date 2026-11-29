# Report — Prompt 05 Climb stamina hooks

Status: done; hooks built and checked on a dedicated server, client side not run (as asked). Tag `movement-05`.

## What was built
- Package `com.paulorchard.islandcraft.movementofarrakis.api`: `ClimbMove`, `ClimbMoveEvent.Check`, `ClimbMoveEvent.Performed`, `Climbing.isClimbing`. The shape suggested in the prompt, unchanged, plus a `Climbing` class for the query.
- `Check` is posted after all of this mod's own refusals, on the client and on the server. `Performed` is posted on the server only.
- Refusals behave as in the prompt's table. A refused direct climb or grab returns before the jump key is touched.
- With `/arrakis-movement debug` on:
  - client: `no grab: refused by another mod (height …)` or `no pull-up: refused by another mod`;
  - server: `server: another mod refused DIRECT_CLIMB` / `GRAB` / `PULL_UP`.
- **Input priority:** the `MovementInputUpdateEvent` handler is now `EventPriority.HIGH` (it was `NORMAL`). A listener at `NORMAL`, `LOW` or `LOWEST` runs after it.
- The pull-up decision moved into `core.PullGate` so it can be tested.
- Version 0.5.0. Network version unchanged (2): no payload changed.
- No change to ledge rules, timing, poses, arms, camera or ladder stride. No stamina, numbers or HUD.

## Confirmed (tested, or read from code or the jar)
Unit tests: 31 pass, 3 new (the pull-up asks other mods only once a press is due and there is room; start or refuse).

Dedicated server, with a temporary probe (a stand-in server player calling the real grab, action and move handlers; removed before the commit and not in the jar):

| Scene | Seen |
| --- | --- |
| Control: upward move with no grab | `jumpFromGround` ran, `isClimbing` false |
| Direct climb, then first move | `Check`, one `Performed`; **no** `jumpFromGround` |
| Hang, first move, pull-up sent twice | `Check GRAB`, `Performed GRAB`, `Check PULL_UP`, one `Performed PULL_UP`; no `jumpFromGround` |
| `isClimbing` inside `Performed` | true |
| Direct climb cancelled, grab cancelled | refused, no `Performed`, not climbing |
| Pull-up cancelled | released, no `Performed PULL_UP` |
| No ledge | no `Check` posted |

The server also started and stopped cleanly with the final build (Movement alone, in the dev server). The jar in `ArrakisTest01\mods` is identical to the built one (SHA-1 `57c30265…`); 0.4.0 removed.

Read from the 26.1.2.127 and event bus 8.0.5 sources:
- `ServerGamePacketListenerImpl.handleMovePlayer` calls `jumpFromGround` when the server's player is on the ground, the packet says it is not, and the move goes up.
- Custom payload work (`ServerPayloadContext.enqueueWork`) and vanilla move packets go into the same first-in, first-out `PacketProcessor` queue. So the grab is handled before the climb's first position.
- `MovementInputUpdateEvent` is posted from `LocalPlayer.aiStep` through `ClientHooks.onMovementInputUpdate`.
- The event bus refuses listeners on abstract event classes.

## Inferred (not verified)
- Everything on a client: the client `Check`, the refused jump behaving as a normal jump, the key not staying swallowed, the dropped pull-up press, the debug lines, and client `isClimbing`. All from reading the code.
- That 2, 3 and 4 block climbs still look and work as before. Your acceptance check covers this.
- Real network traffic. The probe called the handlers directly, in the order the queue would.
- A listener on `Check` and `Performed` from a separate mod. The probe registered both inside this mod.

## Answers to the prompt's questions
**The exact class and method names, and an example.**

All in `com.paulorchard.islandcraft.movementofarrakis.api`:

| Name | Members |
| --- | --- |
| `ClimbMove` (enum) | `DIRECT_CLIMB`, `GRAB`, `PULL_UP` |
| `ClimbMoveEvent` (abstract, extends NeoForge `PlayerEvent`) | `getEntity()`, `getMove()` |
| `ClimbMoveEvent.Check` (cancellable) | `setCanceled(boolean)`, `isCanceled()` |
| `ClimbMoveEvent.Performed` | |
| `Climbing` | `static boolean isClimbing(Player player)` |

```java
NeoForge.EVENT_BUS.addListener((ClimbMoveEvent.Check event) -> {
    // Both sides: event.getEntity().level().isClientSide() tells them apart.
    if (!canPay(event.getEntity(), event.getMove())) event.setCanceled(true);
});
NeoForge.EVENT_BUS.addListener((ClimbMoveEvent.Performed event) ->
        charge((ServerPlayer) event.getEntity(), event.getMove())); // server only

boolean climbing = Climbing.isClimbing(player);
```

- Register on `Check` and `Performed`, not on `ClimbMoveEvent` itself.
- In single player both sides post `Check` on the same bus, from different threads.
- Charge in `Performed`, not in `Check`: another listener may still refuse.
- A direct climb posts `DIRECT_CLIMB` only; it never posts `PULL_UP`. A hang climb posts `GRAB`, then `PULL_UP` if the player pulls up.
- The mod id is `islandcraft_movementofarrakis`. Load Water's listener class only when it is present.

**Does the server call `jumpFromGround` during a climb, and is `isClimbing` true when it does?**

**For an accepted climb it does not call it.** Accepting the grab sets the server player's on-ground flag to false before the first position is handled, so vanilla's condition fails. `isClimbing` is already true at that point. The control scene shows the same move does call it without a grab. Water therefore has nothing to skip at climb start; checking `isClimbing` there is a harmless safeguard.

The server can still call it with `isClimbing` false if it **refuses** a grab the client predicted: the client's upward moves already in flight look like a jump. By the code, the climb start sends no jump key, so Water 0.2.0's rule (charge only with the key down) should not charge it. Not tested.

**The jar.**

`C:\Apps\IslandCraft-MC\MovementOfArrakis\build\libs\IslandCraft-MovementOfArrakis-0.5.0.jar`

The same file is in `C:\Users\paulo\curseforge\minecraft\Instances\ArrakisTest01\mods`.

## Numbers
No new settings or numbers. Input handler priority: `HIGH`. Network version: 2.

## Surprises, problems, deviations
- **Water moved on while this ran.** The instance now has Water 0.3.0 (it was 0.2.0 at the start). Its report 03 says the climb hookup waits for this jar. By its toml it does not depend on Movement.
- **Water blocks jumps with a mixin, not the input event** (its report 02). The `HIGH` priority is still there as the prompt asked, but Water may not need it.
- **Held pull-up press makes a jump on top** (found in Water's report 03, agrees with this code). If jump is held from the pull-up press until you arrive, the held key gets through. Left as it is, because behaviour with no listener had to stay the same.
- A refused direct climb or grab becomes an ordinary jump. If Water also blocks that jump, the press does nothing.
- Server `PULL_UP`: a lip removed in the same tick as the pull-up message is noticed by the end-of-tick check, after `Check` and `Performed`. The move is then released although it was reported. Very unlikely; not changed.
- If client and server disagree on the kind of climb (hang or direct), each `Check` carries that side's own answer.

## How the owner can see it
1. Restart the game. `ArrakisTest01` already has the new jar.
2. Use the test walls from report 02. Climb 2, 3 and 4 blocks: all as before.
3. `/arrakis-movement debug` shows `grab: direct climb` or `grab: hang` as before.

Nothing refuses a climb until Water's prompt 02 integration is run, so the refusal lines cannot be seen yet.

In `logs\latest.log`, `refused by another mod` should not appear with this step alone.

## Suggested next steps (IDEA's view)
1. Run the climb-hookup part of Water's prompts against this jar.
2. Check refusals together then, in particular: refused jump key not stuck, and refused pull-up then pressing again.
3. Decide whether the held pull-up press should be swallowed, as the direct climb's already is.

## Owner observations (human)

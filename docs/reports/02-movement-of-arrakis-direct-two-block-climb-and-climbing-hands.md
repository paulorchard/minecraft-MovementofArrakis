# Report — Prompt 02 Direct two-block climb and climbing hands

Status: done in code and unit tests; nothing on the client side has been run in game yet. Tag `movement-02`.

## What was built
- **Direct climb.** Ledges below `HangMinHeight` (2.5) go straight up on one jump press. A lead-in of `DirectLeadSeconds` (0.15) takes you to the Drive key, then the pull clip plays from 0.26 to the end. Sneak does not interrupt it. Every other release rule is the same as before.
- **Height range.** Defaults are now `MinLedgeHeight` 1.9 and `MaxLedgeHeight` 4.5. An old config file is updated once when the world starts (new key `ConfigVersion`).
- **Climbing hands.** New client setting `FirstPersonHands` = `climbing` (default), `vanilla` or `hidden`, changed in game with `/arrakis-movement hands <mode>`.
- Mod version 0.2.0, network version 2. Jar `IslandCraft-MovementOfArrakis-0.2.0.jar`, copied to `ArrakisTest01\mods`; the 0.1.0 jar was removed from there.

## Confirmed (tested, or read from code or the jar)
Tested:
- `build` passes with 19 unit tests. New ones cover:
  - 1.9, 2.0 and 2.49 climb directly; 2.5 and 4.5 hang; 4.6 is refused.
  - No position jump through the direct climb.
  - Vertical speed and limb speeds carry through the join.
  - Only old default heights are replaced by the config update.
- One dedicated-server start and stop. The old 2.0/4.0 file in `run-server` became 1.9/4.5 and logged the update line. No player joined.
- The jar in the instance folder is identical to the built one.

Read from the 26.1.2.127 jar and sources:
- The new mixin targets exist: `Player.onClimbable()`, field `LivingEntity.lastClimbablePos`, and `ItemInHandRenderer.tick()` with its item and hand-height fields.
- Vanilla's first-person renderer does not look at climbing state. It has no ladder-hand animation.
- Climb sounds come from the block at the player (climbable tag or powder snow), not from `onClimbable()`.
- The field-of-view modifier does not look at climbing state.

From your last play session (0.1.0): 12 grabs, 12 finished pull-ups, no refusals, no movement corrections, no mixin errors.

## Inferred (not verified)
- **The client mixins have never been applied in a running game.** `runClient` was not started. A mistake in one would show as a crash at startup.
- Whether Punchy shows ladder hands. Punchy was not opened, listed or inspected.
- No server corrections with the climbing flag and velocity on. Reason: vanilla moves the player by that velocity during the tick, then our end-of-tick position replaces it before the position is sent.
- No extra sounds or visual side effects from that short movement.
- Third person with Not Enough Animations: our pose is applied after its hook and resets each part, so ours should win. If it also moves the whole model somewhere other than the parts, that would not be covered.
- How the direct climb looks, what other players see of it, and `slow` with it.
- The config update in your test world (same code path as the dedicated server).

## Answers to the prompt's questions
**What exactly did you override to make the client climbing, and what else reads that state?**

- Overridden: `Player.onClimbable()` returns true, only for the local player object, only during its own climb, only in `climbing` mode. Server players never match.
- Also set: `lastClimbablePos` is set to the lip block each tick and put back afterwards.
- Velocity: after positioning the player each tick, vertical velocity is set to that tick's change in height.
- The flag drops one tick before the climb is cleared, so a ladder pose cannot show after ours ends. Release, teleport, refusal, death, respawn, mode change and logout all remove it.
- No blocks are placed or faked, and the server is told nothing.

Vanilla readers of the state, and the effect here:

| Reader | Effect during our climb |
|---|---|
| `LocalPlayer.aiStep` | Cannot start elytra gliding (movement keys are already suppressed) |
| `LivingEntity` ladder physics | Clamps velocity and resets fall distance. The position is then overwritten by the path, so the path is not clamped |
| `LivingEntity` climb-up on jump or wall bump | Can set upward velocity; also overwritten |
| `travelInWater`, `travelFallFlying` | Not reachable in a normal climb |
| `isPushable` | Other entities do not push you on your client |
| `Player.canCriticalAttack` | No critical hit on the client; the server decides damage as before |
| `FallLocation` (death messages), server stats and move checks | Run on the server, which does not have the flag |

NeoForge animation mods may also read it. That is the point for Punchy, and Not Enough Animations' ladder pose may react and is then replaced by ours.

**How are empty hands shown while an item is held?**

At the end of `ItemInHandRenderer.tick()`, the renderer's own copies of the two visible items are set to empty and the hands are held raised. Your inventory and held item are not touched. When the climb ends, vanilla's normal swap animation brings the item back.

What vanilla does in each mode:

| Mode | First person | Flag |
|---|---|---|
| `climbing` | One bare main arm in the usual place. Vanilla draws nothing for an empty off hand | on |
| `vanilla` | Hands and held items as normal | off |
| `hidden` | Nothing, as in 0.1.0 | off |

If Punchy reads the held item from the player instead of from the renderer, it may still show the item. Third person hides items in all modes, as before.

**How did you join the lead-in to Drive without a stop, and what is the speed of the player through the join?**

- The lead-in is a cubic curve that starts at rest and ends on Drive **with the same rate of change the pull clip has as it passes Drive**. This applies to height, gap, lean and every limb channel. The Hang and Dip keys are not used.
- Limbs start from the vanilla pose the model had at that moment (not from another mod's pose).
- At the join the player moves **3.81 blocks/s upward and 0 horizontally**, the same on both sides, for every ledge height. Drive is where the clip's gap turns round, so the zero horizontal speed is part of the clip.
- Peak speed during the lead-in: about 6.7 blocks/s on a 1.9 ledge, 7.7 on 2.0, 12.5 on 2.49.

## Numbers
| Item | Value |
|---|---|
| `HangMinHeight` | 2.5 (0–9) |
| `DirectLeadSeconds` | 0.15 (0.05–0.5) |
| Direct climb total | 0.64 s (0.15 + 0.49) |
| `MinLedgeHeight` / `MaxLedgeHeight` | 1.9 / 4.5 |
| `RiseSeconds`, `GrabReach` | unchanged, 0.3 and 0.8 |
| Lead-in end (Drive) | up −1.15, gap 0.38, lean 6 |

## Surprises, problems, deviations
- **Report 01 was wrong about the log.** In the CurseForge instance, log lines do not show the logger name, so searching for `ArrakisMovement` finds nothing. Search for the message texts below.
- The config update cannot tell a chosen 2.0 or 4.0 from the old default, so it replaces either, once. If you set them back afterwards they stay.
- `DirectLeadSeconds` is capped at 0.5. With a long lead-in the curve would dip below the ground before rising.
- Mouse buttons still work during a climb, as before. In `climbing` mode the hands look empty although the real item is still in use.
- Client and server need the same jar (network version changed).
- One earlier log search also returned a resource-reload line that lists loaded mods. Nothing from it was used.

## How the owner can see it
Creative world with cheats, flat open ground, then run all lines from the same spot:

```
/tp @s ~ ~ ~ 0 0
/fill ~-12 ~ ~3 ~-10 ~1 ~5 stone
/fill ~-8 ~ ~3 ~-6 ~2 ~5 stone
/fill ~-4 ~ ~3 ~-2 ~3 ~5 stone
/fill ~0 ~ ~3 ~2 ~2 ~5 stone
/fill ~0 ~3 ~3 ~2 ~3 ~5 stone_slab
/fill ~4 ~ ~3 ~6 ~3 ~5 stone
/fill ~4 ~4 ~3 ~6 ~4 ~5 stone_slab
/fill ~8 ~ ~3 ~10 ~3 ~5 stone
/fill ~8 ~4 ~3 ~10 ~4 ~5 snow[layers=3]
/fill ~12 ~ ~3 ~14 ~1 ~5 stone
/fill ~12 ~2 ~3 ~14 ~2 ~5 stone_slab
/arrakis-movement debug
```

You face south, so +X is on your **left**. From your right to your left:

| Wall | Height | Expected |
|---|---|---|
| 1 | 2 | direct climb |
| 2 | 3 | hang |
| 3 | 4 | hang |
| 4 | 3 + slab = 3.5 | hang |
| 5 | 4 + slab = 4.5 | hang |
| 6 | 4 + 3 snow layers = 4.25 | hang |
| 7 | 2 + slab = 2.5 | hang (the boundary) |

Snow layers stand in for sand layers. Dunes of Arrakis' sand source has only the full `dune_sand` block.

First-person hands, no restart needed:

```
/arrakis-movement hands            (shows the current mode)
/arrakis-movement hands climbing
/arrakis-movement hands vanilla
/arrakis-movement hands hidden
```

Test `climbing` with an empty hand and again holding an item. `/arrakis-movement slow 0.15` gives time to look; `slow 1` restores it. The setting is also in `config\islandcraft_movementofarrakis-client.toml`.

Search `logs\latest.log` for:

| Text | Meaning |
|---|---|
| `Loaded clips:` | mod loaded |
| `Updated server config to version 2: MinLedgeHeight=1.9, MaxLedgeHeight=4.5` | old config updated (first world load only) |
| `[debug] grab: direct climb` / `[debug] grab: hang` / `[debug] no grab:` | client decision |
| `Grab accepted for` … `direct climb` or `hang` | server accepted |
| `Direct climb finished for` | direct climb done |
| `Pull-up started for` / `Pull-up finished for` | hang climb |
| `First-person hands set to` | mode changed |
| `released from ledge:` | let go or interrupted |
| `Grab refused`, `left the climb path`, `moved wrongly`, `moved too quickly`, `Mixin apply` | should not appear |

## Suggested next steps (IDEA's view)
- Try `climbing` with Punchy first. Decide on first-person hands only after seeing it.
- If the 2.4-block direct climb feels too snappy, raise `DirectLeadSeconds` to 0.2.
- Test with two players on a dedicated server.

## Owner observations (human)

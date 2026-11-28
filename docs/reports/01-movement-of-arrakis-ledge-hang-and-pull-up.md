# Report — Prompt 01 Grab a ledge, hang, pull up

**Status:** partly done: built, unit-tested, server smoke-started and deployed, but never played in a client, so nothing visual or in-game is verified. Tag `movement-01` is the first build (NeoForge 26.1.2.129); the retarget to 26.1.2.127 is the commit after it.

## What was built
- Mod `islandcraft_movementofarrakis` 0.1.0, jar `IslandCraft-MovementOfArrakis-0.1.0.jar`, copied to `ArrakisTest01\mods` (there was no older jar to remove). No dependency on any other mod.
- Jump at a ledge → rise (ladder stride) → looping hang → jump → pull-up → standing on top.
- Let go on sneak, damage, death, teleport, dimension change, and lip block removed or reshaped.
- Clips in `src/main/resources/data/islandcraft_movementofarrakis/movement/clips.json`. Retune by editing and rebuilding (it is read from the jar, not as a datapack).
- Server config: `Enabled`, `MinLedgeHeight`, `MaxLedgeHeight`, `GrabReach`, `RiseSeconds`.
- `/arrakis-movement debug` (toggle) and `/arrakis-movement slow <factor>` (operator, 0.05 to 1.0).
- `THIRD-PARTY-NOTICES` in the repo and the jar (Not Enough Animations licence, covering `core/LadderStride.java`).

## Confirmed (tested, or read from code or the jar)
**Tested**
- Build succeeds; 14 unit tests pass (4 spline and timeline, 10 ledge checks on plain data).
- Each channel returns its key values at the key times; the hang loops without a jump; the path from grab to standing has no position jump.
- Ledge checks: walls of 2, 3, 4 pass; 1 and 5 refused; roof over the lip refused; overhang in front refused; recessed wall below the lip passes.
- A dedicated server starts and stops cleanly with the mod. No player joined it.

**Read from the 26.1.2 / NeoForge 26.1.2.129 sources and jars** (after the retarget to .127: it compiles, tests pass, the dev server starts, and the mixin target descriptors were re-checked against the .127 jar; the source reading below was not repeated)
- Mixin targets (descriptors checked with `javap`): `HumanoidModel.setupAnim(HumanoidRenderState)`, `PlayerModel.setupAnim(AvatarRenderState)`, `AvatarRenderer.setupRotations(AvatarRenderState, PoseStack, float, float)`, `ServerGamePacketListenerImpl.teleport(PositionMoveRotation, Set)`.
- `handleMovePlayer` accepts a move without correction when `player.noPhysics` is true. `Player.tick` resets `noPhysics` every tick, so it is set again in `PlayerTickEvent.Post`.
- The "floating too long" kick applies to a hang; `resetFlyingTicks()` is called every server tick.
- `Player.updatePlayerPose` would force a swimming or crouching pose inside the lip; NeoForge's `setForcedPose(STANDING)` prevents it.
- Events used: `MovementInputUpdateEvent` (fires before the vanilla jump logic), `PlayerTickEvent.Post`, `ServerTickEvent.Post`, `ClientTickEvent.Post`, `RenderHandEvent`, `LivingDamageEvent.Post`, `LivingDeathEvent`, `PlayerEvent.PlayerChangedDimensionEvent` / `StartTracking` / `PlayerLoggedIn` / `PlayerLoggedOut`, `RegisterCommandsEvent`, `RegisterPayloadHandlersEvent`, `RegisterClientPayloadHandlersEvent`, `RegisterRenderStateModifiersEvent.registerAvatarEntityModifier`.
- Not Enough Animations 1.12.7 injects at the head and return of `PlayerModel.setupAnim`, the head of `AvatarRenderer.extractRenderState` and `LivingEntityRenderer.extractRenderState`, and the head of `ItemInHandLayer.submitArmWithItem`.

**Other mods:** Punchy's jar was not opened, listed or inspected (only its file name appeared in the mods folder listing). From Not Enough Animations I extracted `LICENSE`, the mixin config and four mixin classes, and read only their injection annotations with `javap` to find hook points. No code was copied; the stride formula came from the prompt.

## Inferred (not verified)
- All four mixins apply at runtime. A dedicated server does not load the client three, and no join loaded the server one. If one fails, the game fails loudly and names it in `latest.log`.
- No rubber-banding or "moved wrongly" on single player or a dedicated server.
- Our pose wins over Not Enough Animations (mixin priority 2000 should run after its default 1000).
- Direction of the lean and the look of every pose.
- Armour, skin layers, cape and elytra following.
- What other players see.
- Release on damage, teleport, sneak and lip break.
- Punchy compatibility.

## Answers to the prompt's questions
**How are movement and pose split between client and server, and how are other players told?**
- The client predicts: on a fresh jump press it runs the ledge check, suppresses the vanilla jump, and moves its own player along the path each tick.
- It sends its start position and facing. The server redoes the whole check with its own world and config, and refuses (client returns to the start) or accepts.
- While accepted, the server turns collision off for that player, so the client's moves pass vanilla validation. It checks that the player stays within 0.5 blocks of the path's bounding box, watches the lip block and damage, and ends the climb when the final position arrives.
- The client also sends "pull-up started" and "let go".
- Other players get a payload with the climb plan (grab, pull-up, end, and when they start tracking). They compute the same path and pose themselves, and the model is drawn on that path, so pose and position stay together.
- Pose code is client only; no pose data crosses the network.

**How did you handle the gap overlap with the lip?**
- Collision is suspended (`noPhysics`) on both sides for the scripted move. The real position is the animated position, so camera, name tag and other players all follow it without separate offsets.
- On let-go the player is first moved out to gap 0.301, so there is no push-out.
- After a server-side let-go, collision stays off for 5 to 20 ticks so moves already in flight are not corrected.

**Which hooks apply the pose, lean and up/gap, and what happens with armour, skin layers, held items, Not Enough Animations present and absent?**
- Pose: return of `HumanoidModel.setupAnim` and `PlayerModel.setupAnim`. Each part is reset, then set to the clip's absolute ZYX rotation.
- Lean: return of `AvatarRenderer.setupRotations`, a rotation about a pivot 12 model pixels (× 0.9375) above the feet.
- up and gap: the real player position; the render state's x, y, z are also set from the path at render time.
- Armour uses `HumanoidModel`, so the same hook poses it. Outer skin layers are children of the parts. Cape and elytra inherit the lean; cape flutter is zeroed.
- Held items are hidden during rise, hang and pull-up, in third and first person. I hid them without seeing them, on the expectation that they would stick out of the raised hands.
- With Not Enough Animations, ours runs later and overwrites. Without it nothing changes; there is no dependency.

**What did the first-person view do, including anything you could not verify?**
- The camera is the vanilla camera at standing eye height on the player's real position, so it follows up and gap. No roll or tilt; looking around is free.
- At the hang the eye is about 0.2 below the lip and 0.26 from the face.
- Vanilla hands and items are not drawn (`RenderHandEvent` cancelled).
- Unverified: all of it in practice, including smoothness (position is interpolated linearly between 20 per second samples), near-plane clipping, and whether Punchy draws its own arms regardless of the cancelled event.

## Numbers
| Item | Value |
|---|---|
| Ledge height | 2.0 to 4.0 above the feet (config) |
| Grab reach | centre at most 0.8 from the face; at least 0.29 |
| Facing | nearest of the four directions, which is always within 45° |
| Rise / hang loop / pull-up | 0.3 s / 2.4 s / 0.75 s |
| Stride-to-hang blend / hang-to-pull blend | 0.1 s / 0.08 s |
| End position | 0.55 past the face, on the ledge top |
| Room needed on top | 0.6 × 1.8 box, with something under it |
| Server tolerance for the start position | 1.5 blocks |
| Unit tests | 14 passed |

**Partial blocks** (heights are measured from the real feet to the real collision top):

| Case | Height | Result |
|---|---|---|
| 3-block wall with a slab or sand/snow layers on top | 3.125 to 3.875 | grabs |
| 2-block wall approached from a slab or raised layers | below 2.0 | **refused** |
| 4-block wall with a slab or 2+ layers on top | above 4.0 | **refused** |
| 4-block wall approached from soul sand or mud | 4.125 | **refused** |
| 3 rock + 1 Dune Sand (a full block) | 4.0 | grabs |
| 4 rock + 1 Dune Sand | 5.0 | refused |

The layer collision heights are from my knowledge of vanilla and were not tested in a world. Raising `MaxLedgeHeight` to 4.5 and lowering `MinLedgeHeight` to 1.9 would cover some of the edge cases.

## Surprises, problems, deviations
- The prompt named NeoForge 26.1.2.129 (copied from Weather of Arrakis), but the mod pack runs 26.1.2.127. The first jar required `[26.1.2.129,)` and would not have loaded there. Now built against 26.1.2.127 and requires `[26.1.2.127,)`.
- The folder already had `git init` (branch `master`, no commits) and an IntelliJ Gradle skeleton staged. I replaced `build.gradle.kts` and `settings.gradle.kts` with the Weather of Arrakis style setup and unstaged and ignored `.idea/` (files left on disk). IDEA will need a Gradle reload.
- Added checks the prompt did not ask for:
  - Something must be underfoot at the end position, so thin lips such as panes are refused.
  - Room on top is checked again at pull-up.
- If the face only fits after moving sideways (a taller block beside you), the rise also shifts you to within the block.
- Standing under an overhanging lip (recessed wall) refuses the grab: step back until you are in front of the face.
- Stairs whose low step faces you should be refused as "way blocked" (not tested).
- The head follows the clip, so other players do not see where you look while hanging.
- `slow` applies to climbs started after you set it, and resets when the server restarts.
- `runClient` was not started.

## How the owner can see it
Launch `ArrakisTest01`, open a creative world with cheats, stand on flat open ground, then:

```
/tp @s ~ ~ ~ 0 0
/fill ~-12 ~ ~3 ~-10 ~ ~5 stone
/fill ~-8 ~ ~3 ~-6 ~1 ~5 stone
/fill ~-4 ~ ~3 ~-2 ~2 ~5 stone
/fill ~0 ~ ~3 ~2 ~3 ~5 stone
/fill ~4 ~ ~3 ~6 ~4 ~5 stone
/fill ~8 ~ ~3 ~10 ~2 ~5 stone
/fill ~8 ~4 ~3 ~10 ~4 ~5 stone
/fill ~12 ~ ~3 ~14 ~1 ~5 stone
/fill ~12 ~2 ~3 ~14 ~2 ~5 islandcraft_dunesofarrakis:dune_sand
/arrakis-movement debug
```
Run all the `/fill` lines from the same spot. You face south, so +X is on your **left**. Walking along the row from your right to your left: 1, 2, 3, 4, 5 blocks, then 3 with a roof, then 2 rock + 1 Dune Sand. For the Arrakis rock test, replace `stone` with the rock block.

- Poses: `/arrakis-movement slow 0.15`, grab, press F5. `/arrakis-movement slow 1` to restore.
- Damage test (survival): `/damage @s 1` while hanging. Teleport test: `/tp @s ~ ~ ~` while hanging.

Lines to look for in `logs\latest.log` (all contain `ArrakisMovement`):

| Line | Meaning |
|---|---|
| `Loaded clips: hang 2.4s, pull-up 0.75s` | mod loaded |
| `[debug] grab (height 3.000)` | client accepted |
| `[debug] no grab: <reason> (height …)` | which check failed |
| `Grab accepted for <name>: ledge 3.000 high at x, y, z` | server accepted |
| `Grab refused for <name>: <reason>` | server disagreed with the client (should not happen) |
| `Pull-up started for …` / `Pull-up finished for …` | normal pull-up |
| `<name> released from ledge: <reason>` | let go |
| `<name> left the climb path` | should never appear |

Also search for `moved wrongly` and `moved too quickly`; neither should appear during a climb.

## Suggested next steps (IDEA's view)
- Owner play-test first; the poses, lean direction and first person are the main unknowns.
- Test on a dedicated server with two players and some added latency.
- Decide whether the height range should be widened for the partial-block cases above.
- Consider a first-person arms pose, since hands are currently hidden.

## Owner observations (human)

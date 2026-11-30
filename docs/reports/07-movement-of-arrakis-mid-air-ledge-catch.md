# Report — Prompt 07 Mid-air ledge catch

Status: done as far as it can be without playing it: built, unit-tested, server side probed on a dedicated server, deployed. **No catch has been made by a real player; the client trigger has never run in a game.** Tag `movement-07` (not pushed).

## What was built
- Holding jump in the air catches a ledge: into a hang (rising or falling), or straight over when just short of the top. The ground grab is unchanged and goes first.
- Catch: `CatchSeconds` from the exact position and speed into the hang; rise clip from Reach; first-person arms come in over the catch. Straight over: pull clip from Crest, with the fading offset.
- Late-catch damage through vanilla fall damage, paid when the hands reach the lip, or at release if that comes first.
- Server validation, refusal handling, path envelope and other players' view for the new paths.
- Eight new server config keys with your defaults. Existing config files get them added.
- Debug lines for catches and refusals.
- Version 0.7.0, network version 3 (new `catch` message; the climb message carries the air data).
- `api`: still three `ClimbMove` values. Hang catch is `GRAB`, straight over is `DIRECT_CLIMB`. Only their comments changed.
- Jar `IslandCraft-MovementOfArrakis-0.7.0.jar` in `ArrakisTest01\mods` (SHA-1 `b2eb9007…`, same as the build); 0.6.0 removed from there.

**Water of Arrakis needs** (not edited): `gradle.properties` line 16, `movement_jar`, still points at 0.5.0. Set it to `../MovementOfArrakis/build/libs/IslandCraft-MovementOfArrakis-0.7.0.jar` for its next build. The Water jar in the instance accepts Movement `[0.5.0,)`.

## Confirmed (tested, or read from code or the jar)
**Unit tests: 49 pass** (16 new):
- The three bands and their edges; no over catch after a fall of more than `AirOverMaxFall`.
- A one-block hop, and a Jump Boost II jump onto 1.5, are left alone. A control with the prediction switched off shows those same flights do pass catchable positions.
- A jump at a 3-block ledge is caught while rising.
- A ledge crossed within one 3-block tick is caught.
- Catch path: exact start, hang at the end, starting speed kept, no more than 0.15 past either end, never further into the wall.
- Over path: exact start, ends on top.
- Damage rule: free, halved, lethal, hurt player, absorption.

**Server probe** (temporary stand-in player on a dedicated server, removed before commit):
- Damage numbers below.
- A catch was accepted; damage landed on server tick 3 (0.15 s). Released in the same tick as the catch, it was still paid. A 3.2-block fall cost nothing.
- A totem saved the player at the end of a catch and they stayed on the ledge.
- Refused, with fall distance and health intact: point far off the path, ledge out of range, player on the ground, over catch after a 5-block fall.
- A catch point 3.2 below the server position was accepted with fall speed 3 a tick.

**Server smoke start** of the final code without the probe: starts, no errors. The eight keys appear in the generated config.

**Read from the 26.1.2.127 sources:** the fall damage formula and pipeline order; server fall distance accumulation; teleport does not reset it; the client's tick-end event runs before the position is sent.

## Inferred (not verified)
- Everything visual, and the feel of the catch, for you and for other players.
- The client trigger in play: hold rules, debug lines, how often it fires.
- No rubber-banding. The catch message is sent before that tick's position, and I assume the server handles the two in that order.
- That a refused catch's teleport looks acceptable.
- Water refusing and charging correctly. Its hooks and the move names are unchanged.
- Wind charge and mace impulse rules applied to a catch (vanilla measures them from the player's current height, which is the ledge, not a landing).

## Answers to the prompt's questions
**How do you tell vanilla movement would carry the player onto the ledge?**
The client plays the rest of the jump forward: vanilla gravity and drag, the current velocity (so Jump Boost and Slow Falling are in), block collision with a 0.6 × 1.8 box. It does this twice, with forward held and with nothing held. The jump counts as landing by itself if either run lands at `top − 0.6` or higher (walking steps up the rest). It also counts if it lands more than 0.5 above the take-off and within 1.25 of the top (a staircase). If either is true, nothing is caught.
"With forward held" is my choice: it protects a hop you could still steer onto the block, even if you are not pressing forward at that moment. The server does not repeat the prediction.

**Real damage numbers.** See Numbers. Your reference is right: 10 → 7 and 3.5; 20 → 17 and 8.5; 23 kills.
"Would be lethal" is not recomputed by this mod. It calls vanilla's `causeFallDamage` with the full distance, and at the last step before health is taken (NeoForge `LivingDamageEvent.Pre`, lowest priority) reads the amount. By then safe distance, multiplier, Jump Boost, Resistance, Feather Falling, Protection and other mods have applied. If it is at least health plus absorption, it is left alone; otherwise it is multiplied by `CatchDamageFactor`.

**How does the server validate a catch, and what if it disagrees?**
It uses its own state: not already climbing, the usual state rules, not on the ground and nothing under its position. The claimed point must be within 1.5 of the server position, plus the largest recent per-tick movement (last 6 ticks, capped 4.5), sideways and downwards, and no more than 1.5 above. It runs the same ledge check at that point, takes fall distance as its own value plus the drop to the point, and asks other mods last. The client sends no fall distance.
If it refuses, it tells the client and teleports it back to the server position with the same velocity. Moves already in flight are ignored, so no "moved wrongly", and fall distance stays. The jump press is used up.

**Cases where holding jump catches something you might not expect**
- **Sprint-jumping with space held over rough ground:** a 1.5–2 high bump the jump will not clear is now vaulted or grabbed.
- **A running jump at a 2-block wall from a bit far:** often goes straight over, no hang, because by the time it is in reach `h` is under 1.2.
- **Pillaring up beside a wall** while facing it, with jump held 4 ticks or more.
- **Coming out of water, or off a ladder,** with jump still held from inside. The press counts.
- **Floating blocks and overhangs** are ledges like any other.
- **Wall descent:** catch, sneak, press again. Each drop under 6 blocks is free.
- Facing is where you look, as for the ground grab.

## Numbers
Vanilla: `floor(fall + 0.000001 − 3)`, then protections. Measured on the server, full health, no armour:

| Fall (blocks) | Landing | Catch |
|---|---|---|
| 6 | 3 | 0 |
| 6.01 | 3 | 1.5 |
| 7 | 4 | 2 |
| 10 | 7 | 3.5 |
| 20 | 17 | 8.5 |
| 22 | 19 | 9.5 |
| 23 | 20, dies | dies |
| 24 | 21, dies | dies |

| Case | Fall | Landing | Catch |
|---|---|---|---|
| Health 10 | 12 | 9 | 4.5 |
| Health 10 | 13 | dies | dies |
| Absorption I (+4) | 23 | 20 | 10 |
| Absorption I | 27 | dies | dies |
| Jump Boost II | 10 | 5 | 2.5 |
| Resistance I | 20 | 13.6 | 6.8 |
| Feather Falling IV | 20 | 8.84 | 4.42 |
| Feather Falling IV | 40 | 19.24 | 9.62 |
| Creative, or `fall_damage` off | 40 | 0 | 0 |

Plain jump apex: 1.252, so the highest catch is just over 5.0 above take-off.

## Surprises, problems, deviations
- **A level jump across a gap will rarely go straight over.** The jump already fell about 1.25 from its apex, so with `AirOverMaxFall` 1.5 only `h` 0.1–0.25 qualifies. Further short than that, you drop to `h` 1.2 and hang instead (free). Onto a landing one block higher the whole over band works. If you want level gaps to go over, try `AirOverMaxFall` 2.5.
- **A ledge exactly 5 up** is catchable only at the very top of the jump, and you must be in reach then.
- **My additions, not in the prompt:**
  - A press made on the ground must be held 4 ticks before it can catch, so a tap never does. A press in mid-air counts at once.
  - Sideways momentum stops during a catch rather than swinging past the final spot.
  - The body lean fades in with the limbs.
  - Debug shows only the first refusal reason for each press.
- **Edge:** a dimension change during the 0.15 s catch would probably avoid the damage, because vanilla makes a travelling player invulnerable.
- **Trust:** the server takes the client's velocity (capped) and facing, and does not check the prediction. A modified client could go over where vanilla would have landed it.
- The dev world used for the probe had leftover blocks at the test spot; the first run was invalid and was redone after clearing it.
- `runClient` was not run: catching needs a person pressing jump.

## How the owner can see it
Creative, cheats on, somewhere you don't mind building. Then:

**Build** (faces point north; stand to the north and look south):
```
/fill 990 99 990 1015 99 1006 stone
/fill 991 100 1004 993 100 1005 stone
/fill 995 100 1004 997 101 1005 stone
/fill 999 100 1004 1001 102 1005 stone
/fill 1003 100 1004 1005 103 1005 stone
/fill 1007 100 1004 1009 104 1005 stone
/fill 1011 100 1004 1013 105 1005 stone
/tp @s 1000.5 100 995 0 0
```
From low x to high x the towers are 1, 2, 3, 4, 5 and 6 high. The 6 should never be caught with a plain jump.

**Gap** (landing one block higher):
```
/fill 980 95 990 986 95 1012 stone
/fill 981 99 990 983 99 999 stone
/fill 981 100 1004 983 100 1007 stone
/tp @s 982.5 100 991.5 0 0
```

**Fall ledge** (top at y 120):
```
/fill 996 99 1008 1004 99 1016 stone
/fill 999 119 1014 1001 119 1015 stone
```
Then `/gamemode survival`, `/arrakis-movement debug`, and `/tick rate 5` to give yourself time to react (`/tick rate 20` afterwards). Run one `/tp` and press and hold space right after:

| Command | Fall at the catch | Expected, full health |
|---|---|---|
| `/tp @s 1000.5 124.5 1013.6 0 0` | about 5.8 | free |
| `/tp @s 1000.5 129 1013.6 0 0` | about 10.3 | 3.5 |
| `/tp @s 1000.5 139 1013.6 0 0` | about 20.3 | 8.5 |
| `/tp @s 1000.5 141.5 1013.6 0 0` | about 22.7 | 9.5, survives |
| `/tp @s 1000.5 144 1013.6 0 0` | about 25 | dies |

The debug line gives the exact fall.

**Health:**
```
/gamerule natural_health_regeneration false
/effect give @s minecraft:instant_health 1 10
/damage @s 10 minecraft:generic
```
The second line fills it, the third leaves 10. With health 10, a fall of 13 or more kills.

**Log lines**

In chat with debug on:
- `[arrakis-movement] falling catch, h 1.23, fallen 10.27, damage 3.500` (also `rising catch`, `over catch`)
- `[arrakis-movement] no catch: the jump lands there by itself (h 0.247)`
- `[arrakis-movement] server refused the catch: <why>` — please report any of these

In `logs/latest.log` (tag `ArrakisMovement`):
- `Catch accepted for <name>: rising catch, h 3.75, fallen 0.00 at <x, y, z>`
- `<name>: rising catch, h 3.75, fallen 0.00, damage 0.000`
- `Catch refused for <name>: <why>`
- `Climb over finished for <name>`

**Check by eye:** hopping a one-block step and running with space held on flat ground look exactly vanilla; a tap never catches; no snap at the catch, including from height.

## Suggested next steps (IDEA's view)
- Play the towers first, then sprint-jump around rough terrain with space held. That is where unwanted catches would show.
- Decide on `AirOverMaxFall` after trying the gap.
- If vaulting small bumps is annoying, require forward to be held, or raise the lower limit for going over.
- Update Water's `movement_jar` and check that an empty stamina bar gives no catch.

## Owner observations (human)

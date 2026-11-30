# Report — Prompt 06 Our own animations, no borrowed material

Status: done; built, unit-tested, server smoke-started and deployed, but no climb has been played. The git history on GitHub still contains the removed material. Tag `movement-06` (not pushed).

## What was built
- **Removed:** the borrowed limb formula and its blend, the third-party notices file, the jar packing line and the credits line.
- **New clips:** `clips.json` replaced with the four approved clips (`rise`, `hang`, `pull`, `direct`).
- **Interpolation:** uniform Catmull-Rom for all four clips.
- **Rise:** plays the `rise` clip over `RiseSeconds`, with `up` and `gap` scaled to the real ledge and start. Limbs blend in over the first 0.08 s.
- **Direct climb:** plays the `direct` clip. Its part up to Drive takes `DirectLeadSeconds` and is scaled about Drive. Limbs blend in over the lead-in.
- **Old approach/arrival code** removed (nothing else used it).
- **Server envelope** now comes from `ClimbTimeline.bounds()`, the same sampling the client plays, in 0.01 s steps (was 0.02) with the end included. Still inflated by 0.5.
- Version 0.6.0. Jar `IslandCraft-MovementOfArrakis-0.6.0.jar`, in `ArrakisTest01\mods`; 0.5.0 removed from there.
- Network version unchanged (2). No change to ledge rules, keys, the `api` package, commands, settings, arm values, dip or pull-back.

## Confirmed (tested, or read from code or the jar)
**Unit tests: 33 pass.** New or changed:
- Every key of all four clips is returned at its time.
- All eight rows of the approved table, tolerance 0.002.
- Rise end = hang start = pull start.
- Start and end of the rise and of the direct climb are exact, and so is the join at Drive.
- For every ledge height from 1.90 to 4.50 in steps of 0.01, at gaps 0.29 to 0.8, both kinds of climb: the path stays within the server's bounds, has no position jump, never goes more than 0.05 below the start, and does not come within 0.05 of the end early.
- Removed with the old code: the two speed-matching tests of the direct lead-in and the old spline's formula test.

**Server:** one dedicated-server start and stop. It logged `Loaded clips: rise 0.3s, hang 2.4s, pull-up 0.75s, direct 0.64s` and no errors. No player joined.

**Jar** (all entries listed, contents unpacked and searched): classes, `clips.json`, the mixin config, `neoforge.mods.toml` and the manifest. No notices file, no credits field.

**Names:** it compiles against NeoForge 26.1.2.127. No mixin target or event changed.

**Water:** the Water 0.5.0 jar in the instance asks for Movement `[0.5.0,)`, so it accepts 0.6.0. The `api` package is unchanged.

The jar in the instance folder has the same SHA-1 as the built one (`4a2a245e…`).

## Inferred (not verified)
- Everything visual: the new rise, the blends, the pull-up and direct climb matching Blockbench, and what other players see.
- That the interpolation matches Blockbench. It matches your formula and table; I did not compare against Blockbench itself.
- No rubber-banding or drops. The tests cover the path, but no player moved along it on a server.
- Water still charging stamina. Its hooks and our events are unchanged.
- Our pose still winning over other animation mods. The mixin priority is unchanged.
- `runClient` was not started: only your eyes can settle the open points.

## Answers to the prompt's questions
**What was removed, and what do the source and jar searches find now?**

| Removed | Where |
| --- | --- |
| `core/LadderStride.java` | deleted |
| `STRIDE_BLEND` and its use | `ClimbTimeline` |
| `THIRD-PARTY-NOTICES` | deleted |
| The `jar` task block that packed it | `build.gradle` |
| `credits` line | `neoforge.mods.toml` |
| The comment naming that mod | `PlayerModelMixin`, now "other animation mods" |

Searched `src`, the build files and the description text for: Not Enough Animations, notenoughanimations, NEA (whole word), LadderStride, ladder stride, ladder animation, tr7zw, stride, third-party. There is no README.

- **Only hits, in source and jar:** `client/FirstPersonModelCompat` naming `dev.tr7zw.firstperson.api.ActivationHandler` and `FirstPersonAPI`. Kept: these are that mod's public API (MIT, as the prompt states; I did not check its licence myself). We call it by name and ship none of its code.
- Outside that scope, `docs/reports` 01, 02, 04, 05 and this report mention the names. Left as they are.

**Which commits and tags still contain the removed material, and has it been pushed to origin?**

**Yes, it has been pushed.** `origin` is `https://github.com/paulorchard/minecraft-MovementofArrakis.git`. `git ls-remote` showed `master` at `8425a69` and all five old tags.

| Commit | Tag |
| --- | --- |
| `9aca249` | `movement-01` |
| `d7b0e25` | none |
| `4fab1c1` | `movement-02` |
| `844a807` | `movement-03` |
| `4bc6dab` | `movement-04` |
| `8425a69` | `movement-05` |

Every commit before this one has the formula file, the notices file and the credits line. `movement-06` has a clean tree, but its history includes them.

Not checked: whether the repository is public, and whether GitHub has releases with jars attached.

Old jars also contain it. `build\libs\IslandCraft-MovementOfArrakis-0.5.0.jar` is still there, because Water's build points at it. Do not publish any jar before 0.6.0.

Your options:
1. Leave history as it is. Anyone with access can still get the old material.
2. Publish from a new repository that starts with one commit of the current tree. Keep this one private. **This is what I would do.**
3. Rewrite history, delete the old tags and force-push. GitHub can keep old objects reachable for a while.

**Did anything else turn out to come from another mod or someone else's assets?**

I found nothing else copied or derived from another mod, and the jar holds no textures, sounds or models. This rests on reading our source and the earlier reports; I did not compare against other mods' code.

Things that are not wholly ours, none of them from another mod:
- The Gradle wrapper (`gradlew`, `gradlew.bat`, wrapper jar), Apache 2.0. It is in the repo, not in the mod jar.
- `build.gradle` looks like the standard NeoForge mod template layout (inferred, not verified).
- `FirstPersonView.pullBack` does what vanilla's third-person camera does (rays back from the near plane), in our own code.
- `PunchyCompat` was written from Punchy's public documentation.
- The clips are yours as given in the prompts; I cannot check their origin.
- The old spline's comment said it was ported from your previs. It is gone with the old code.

**Did Catmull-Rom overshoot or the body scaling cause any problem?**

No release or correction should come of it, by the tests above. The overshoot:

| Where | Overshoot |
| --- | --- |
| End of pull-up and direct climb | feet up to 0.119 above the ledge top (the Over key is 0.08) |
| Pull-up, around Dip | `up` reaches −1.937 (the key is −1.90) |
| Pull-up, around Drive | `gap` 0.382 (the key is 0.38) |
| Rise, hang | none that matters |

- **Low ceilings:** at the highest point the head is 1.92 above the ledge top, while the room check clears 1.88 to 1.9. A partial-block ceiling just above that could be clipped for a moment. Ledge rules were not changed.
- **Direct climb join:** the speed is no longer matched at Drive. Upward speed in blocks/s just before and after:

| Ledge | Before | After |
| --- | --- | --- |
| 1.9 | 3.8 | 4.6 |
| 2.0 | 4.3 | 4.6 |
| 2.49 | 6.8 | 4.6 |
| 4.5 (only with a high `HangMinHeight`) | 17.1 | 4.6 |

**Settings that make the scaling look bad** (nothing breaks):
- **Very low `HangMinHeight`** (1.9 or less, so a 1.9 ledge hangs): the hang is 1.82 below the lip, so the rise moves the feet only 0.08 up while the arms play the full spring and reach. The pull-up's dip then puts the feet up to 0.037 into the ground. The scaling cannot flip sign, because `MinLedgeHeight` cannot go below 1.9.
- **Very high `HangMinHeight`:** a 4.5 direct climb covers about 3.35 blocks in the 0.15 s lead-in (peak 27 blocks/s), then slows abruptly.
- **Large `GrabReach`** (1.5): the `gap` movement is stretched up to about 9 times in a direct climb. It stays between the start and Drive, but is fast sideways.

## Numbers
| Item | Value |
| --- | --- |
| Rise clip / hang loop / pull clip / direct clip | 0.3 / 2.4 / 0.75 / 0.64 s |
| Direct climb total | `DirectLeadSeconds` (0.15) + 0.49 = 0.64 s |
| Limb blend at the start of a rise | 0.08 s (or `RiseSeconds` if shorter), smoothstep |
| Hang-to-pull blend | 0.08 s, unchanged |
| Rise scaling anchors | `up` −1.82, `gap` 0.26 |
| Direct scaling anchors | `up` −1.15, `gap` 0.38 |
| Peak feet speed in the rise | 1.9 blocks/s (2.0 ledge, gap 0.5) to 19.7 (4.5 ledge, gap 0.8) |

## Surprises, problems, deviations
- **Water's build needs the new file name.** `movement_jar` in Water's `gradle.properties` still says `...-0.5.0.jar`. It should become `../MovementOfArrakis/build/libs/IslandCraft-MovementOfArrakis-0.6.0.jar`. I did not edit that project. Until then it builds against the old jar, which still exists.
- The prompt did not name a curve for the rise's 0.08 s blend; I used smoothstep, as in the direct lead-in.
- **Lean is not blended** at the start of a rise: the clip's first key has lean 4, so the body tilts 4° at once.
- The first-person arms keep their timing and values, but the camera and shoulders follow the body, whose path in the rise and the direct lead-in has changed.
- A command of mine hung partway through the edits (a stray `cat` waiting for input, then no Python on this machine). I stopped it, removed the empty `/tmp/null` it made, and redid the edits.

## How the owner can see it
Restart the game; `ArrakisTest01` has the new jar. Creative world with cheats, flat open ground, run all lines from the same spot:

```
/tp @s ~ ~ ~ 0 0
/fill ~-8 ~ ~3 ~-6 ~1 ~5 stone
/fill ~-4 ~ ~3 ~-2 ~2 ~5 stone
/fill ~0 ~ ~3 ~2 ~3 ~5 stone
/fill ~4 ~ ~3 ~6 ~3 ~5 stone
/fill ~4 ~4 ~3 ~6 ~4 ~5 stone_slab
/arrakis-movement debug
```

You face south, so +X is on your **left**. From your right to your left: 2 blocks (direct), 3 (hang), 4 (hang), 4.5 (hang, the highest).

```
/arrakis-movement slow 0.15     (slow 1 to restore)
```

1. F5, then climb the 3 and 4 block walls: load, spring, both arms up, catch, hang.
2. Pull up, and climb the 2-block wall: compare with Blockbench. Try close to the wall and from as far back as it will grab.
3. First person: arms, view dip and camera as before.
4. Survival, for stamina: `/gamemode survival`, then climb.

Search `logs\latest.log` for:

| Text | Meaning |
| --- | --- |
| `Loaded clips: rise 0.3s, hang 2.4s, pull-up 0.75s, direct 0.64s` | 0.6.0 is the jar loaded |
| `[debug] grab: hang` / `[debug] grab: direct climb` | client decision |
| `Grab accepted for` | server accepted |
| `Pull-up started for` / `Pull-up finished for` / `Direct climb finished for` | climbs completed |
| `Movement of Arrakis found: ledge climbs cost stamina` | Water hooked in |
| `refused by another mod` | not enough stamina (expected when low) |
| `Grab refused`, `left the climb path`, `pull-up timed out`, `moved wrongly`, `moved too quickly`, `Mixin apply` | should not appear |

`released from ledge:` should appear only when you let go or were interrupted.

## Suggested next steps (IDEA's view)
- Decide how to publish before making the GitHub repository public or uploading a jar (option 2 above).
- Update Water's `movement_jar`, then delete the old jars in `build\libs`.
- The mod description still says "Grab a ledge, hang, and pull up." and the licence "All Rights Reserved". Check both before publishing.
- Test with two players on a dedicated server.

## Owner observations (human)

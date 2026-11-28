# Report — Prompt 03 First-person body view

Status: done in code and unit tests; not yet run in game. Tag `movement-03`.

## What was built
- `FirstPersonHands` is now `auto` (default), `hidden` or `vanilla`.
  - `auto`: with First-person Model installed it behaves as `hidden` during climbs, otherwise as `vanilla`.
  - `hidden`: same mechanism as before (the hand render event is cancelled during your own climb).
  - `vanilla`: hands and held items drawn as normal.
- The climbing mode is removed.
- A saved `climbing` is rewritten to `auto` when you next join a world.
- `/arrakis-movement hands` takes the three values. With no value it says what the saved mode means here.
- One log line on joining a world gives the saved mode, whether First-person Model was found, and the effect.
- Mod version 0.3.0. Jar `IslandCraft-MovementOfArrakis-0.3.0.jar`, copied to `ArrakisTest01\mods`; the 0.2.0 jar was removed from there.
- **Network version unchanged (2).** No payload or server code changed.

## Confirmed (tested, or read from code or the jar)
- `build` passes with 23 unit tests. Four are new: `auto` with and without First-person Model, `hidden`, `vanilla`, old `climbing`, and an unknown value.
- One dedicated-server start and stop. No player joined.
- The mod id is `firstperson`: your game log lists it as `mod/firstperson`. Its jar was not opened.
- `ModList.get().isLoaded(String)` exists in the FancyModLoader jars in the Gradle cache.
- The built jar contains three client mixins (`AvatarRendererMixin`, `HumanoidModelMixin`, `PlayerModelMixin`), the same three as 0.1.0.
- No code left in the mod overrides climbing state, writes the climbable position or sets a climbing velocity.
- Ledge rules, timing, poses, server code and network code were not edited.
- The jar in the instance folder is identical to the built one.

## Inferred (not verified)
- The client side was not run (`runClient` not started). This change mostly removes code, and your climbs will exercise the rest.
- A saved `climbing`, `hidden` or `vanilla` loads without a config warning. The setting is now a text value that accepts all of these, but no client has loaded it.
- `auto` looks the same as the `hidden` you approved, since both cancel the same event.
- Punchy behaves normally outside climbs and on real ladders. The mod now only acts on hands during its own climb. Punchy was not opened, listed or inspected.
- Of the two FancyModLoader versions in the cache I did not check which one 26.1.2.127 uses; both have the method.

## Answers to the prompt's questions
The prompt has no separate question list. As the report asks: what was removed, and what still depends on it.

Removed:

| Item | What it did |
|---|---|
| `PlayerClimbingMixin` | Made `Player.onClimbable()` return true |
| `LivingEntityAccessor` | Read and wrote `lastClimbablePos` |
| `ItemInHandRendererMixin` | Drew the first-person hands empty |
| `ClientClimbs.reportsClimbing`, `showsEmptyHands`, and the velocity and position code | Drove the three mixins |
| `ClientClimb` fields `lastY`, `lip`, `savedClimbablePos` | State for the above |

Nothing still depends on any of it. Two things look similar and were kept, both from prompt 01:
- The grab check reads `onClimbable()` to refuse a grab while you are on a real ladder.
- Velocity is zeroed while the path moves you.

## Numbers
No gameplay numbers changed.

## Surprises, problems, deviations
- **Your client config said `climbing`, not `hidden`**, when I checked. It will become `auto`, which with First-person Model looks like `hidden`. Run `/arrakis-movement hands hidden` if you want it saved as `hidden`.
- `auto` only checks that First-person Model is installed. If you switch its body view off inside that mod, `auto` still hides the hands, so you would see neither. Use `vanilla` then.
- The setting is stored as text rather than as a fixed list, so that the old value is not treated as a broken file. An unknown value is reset to `auto` by NeoForge.

## How the owner can see it
Use the test walls from report 02.

```
/arrakis-movement hands            (saved mode and what it means here)
/arrakis-movement hands auto
/arrakis-movement hands hidden
/arrakis-movement hands vanilla
/arrakis-movement debug
```

Check:
1. `hidden`, then `auto`: climbs of 2, 3 and 4 blocks should look as you approved them.
2. `vanilla`: normal hands and held item during a climb.
3. Outside climbs and on a real ladder: Punchy's hands as usual.
4. F5: third person unchanged.

Search `logs\latest.log` for:

| Text | Meaning |
|---|---|
| `First-person hands: saved mode auto (First-person Model found): no separate hands during climbs` | normal line on joining a world |
| `(was climbing, now removed)` | the old value was rewritten (once) |
| `First-person hands set to` | mode changed by command |
| `Direct climb finished for`, `Pull-up finished for` | climbs completed |
| `Configuration file` … `movementofarrakis-client` … `not correct` | should not appear |
| `Mixin apply`, `moved wrongly` | should not appear |

## Suggested next steps (IDEA's view)
- Check what other players see on a two-player server; that has not been tested in any prompt.

## Owner observations (human)

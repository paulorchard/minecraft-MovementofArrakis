# Report — Prompt 04 Own first-person arms

Status: done; arms and camera seen working in a dev client, Punchy and shader behaviour not testable there. Tag `movement-04`.

## What was built
- **Own first-person arms** during rise, hang, pull-up and direct climb: skin, sleeve, slim or wide, and chest armour. Vanilla hands and items are hidden meanwhile.
- **Camera** pull-back (shortened if a block is behind) and view dip, in first person only. After an early end they return over 0.1 s; after teleport, death, respawn or logout, at once.
- **Tuning**: all 13 values are client config (`[arms]` section). `/arrakis-movement arms` lists them, `arms <name> <value>` sets one, `arms reset` restores defaults.
- **Punchy** is asked to step aside during your own climbs, through its documented API.
- **First-person Model**: the `auto` mode is gone. If the mod is present, its view is suppressed during climbs in `arms` mode.
- **Modes**: `arms` (default), `hidden`, `vanilla`. Saved `auto` or `climbing` becomes `arms`.
- **Ladder stride** retuned (`cos(y*3.6)*0.5`, arm base −1.3). The Not Enough Animations notice is kept and now says the values were retuned.
- Mod version 0.4.0, jar `IslandCraft-MovementOfArrakis-0.4.0.jar`, in `ArrakisTest01\mods`; 0.3.0 removed. Network version unchanged (2). First-person Model was already gone from that folder.

## Confirmed (tested, or read from code or the jar)
Unit tests (28 pass): hand weight over both kinds of climb, the dip, no dip snap with lead-ins of 0.05, 0.15 and 0.5, the hang hand end exactly at the pinned point in all four directions, the arm model not mirrored, and the settings migration.

Dedicated server: started and stopped with the new build.

**One `runClient` session**, needed because tests cannot show whether arms render or mixins apply. A temporary harness (removed, not committed, not in the jar) joined a local dev server, built walls, pressed jump and saved screenshots. Seen:
- All mixins applied; no crash.
- Two arms with hands on the lip, in the hang and during the push-up.
- They stayed on the lip when looking up, down and 50° to the side.
- The lip hid the part of the arm below its top.
- Slim default skin, sleeve, iron chestplate with a redstone trim, and a dyed leather chestplate.
- The held torch was hidden during the climb and back after sneaking off.
- Camera 0.25 behind the player in the hang; dip up to 34° in the pull-up and the direct climb; camera back at the player after sneaking off.
- One hang climb, one direct climb and one sneak release, all accepted by the server.

Read from the 26.1.2.127 jars and sources:
- `SubmitCustomGeometryEvent`, `ViewportEvent.ComputeCameraAngles`, `EntityRenderersEvent.AddLayers.getContext()`, `EquipmentLayerRenderer.renderLayers`, `Camera.alignWithEntity(float)`.
- Targeting uses `player.raycastHitResult(partialTicks, cameraEntity)`, from the player, not the drawn camera.

## Inferred (not verified)
- **Punchy steps aside.** It is not in the dev client and was not opened or inspected.
- First-person Model suppression. It was not installed anywhere I ran.
- Wide skins, enchantment glint (not clearly visible in the screenshots), and shader packs.
- The camera shortening when there is a block behind.
- The new third-person stride.
- The `/arrakis-movement arms` commands (not typed in the dev client).
- Your saved `auto` becoming `arms`, and a one-time "not correct. Correcting" warning for the client config because of the new `[arms]` section.

## Answers to the prompt's questions
**How are the arms rendered, and what happens with skin, sleeves, slim models, armour, glint, lighting and shader mods?**

- They are world geometry, submitted with the level's other geometry, using the mod's own copies of the arm model parts. Depth testing gives normal block occlusion. Nothing else can pose these copies.
- Skin: your current skin texture, drawn like vanilla's first-person arm. Sleeve: follows your skin-customisation toggle.
- Slim: the 3-pixel parts are used, centred on the hand point.
- Armour: the chest item only, through vanilla's equipment renderer, so layers, dye, trim and glint come from vanilla. As in vanilla, armour is 4 pixels wide even on slim arms.
- Armour from a mod that supplies its own model is **not drawn**, because it would draw the whole chest piece at the arm.
- Invisible: no skin arm; armour still shows.
- F1 (hidden HUD): no arms, as vanilla hides hands.
- Lighting: the light level at the player, with normal entity shading.
- Shader packs: the arms use ordinary entity render types, so a shader should treat them as an entity. They are probably missing from shadows. Neither was tested.

**How did the Punchy call go, and what could you verify without looking inside Punchy?**

- Registered once at client setup, only when `punchy` is loaded: `punchy.api.PunchyApi.disable(modId, supplier)` by reflection. The supplier is true only while your own climb exists.
- The public page differs from the prompt in one way: **it does not say `disable` needs API version 2.** It has no version tag; version 2's listed additions do not include it, so it is probably version 1. It also says version 1 has no `version()` method. So the mod calls `disable` whenever it exists, and uses `version()` only for the log line.
- The page also says the player can turn off a mod's registrations on Punchy's Compatibility tab. If your hands do not change, check there.
- Verified: only that our code compiles and loads without Punchy. Whether the call succeeds will show in your log.

**How are the camera pull-back and dip applied, and do they affect targeting?**

- Dip: added to the pitch in `ComputeCameraAngles`, never past straight down. Pull-back: a small mixin moves the camera after vanilla has placed it.
- Neither touches your rotation or position, so targeting is unchanged. During a climb the crosshair therefore does **not** show exactly what you would hit, mostly during the dip.
- Pull-back safety: four rays straight back from the corners of the near plane, 0.1 apart.

## Numbers
All approved defaults are used unchanged.

| Name | Default | Name | Default |
|---|---|---|---|
| camBack | 0.25 | shoulderDrop | 0.55 |
| nod | 34 | shoulderBack | 0.05 |
| spread | 0.73 | armLen | 0.74 |
| handUp | 0.03 | release | 0.50 |
| handIn | 0.05 | releaseDur | 0.15 |
| thick | 0.94 | grabIn | 0.15 |
| shoulderW | 0.77 | | |

## Surprises, problems, deviations
- **Direct-climb dip:** the formula starts part way up its curve (1.8° at the default, about 18° with a 0.05 lead-in). It is eased in over at least 0.15 s.
- `grabIn` is limited to the rise time, so a long value cannot make the hands jump in.
- If the camera pull-back is shortened by a block, the shoulders still use the full value, as the prompt's formula says.
- Arms are drawn only while the hand weight is above zero.
- In the dev client, on a 2-block wall with the default field of view, the hands were mostly below the screen by about 0.37 s, because the view is dipped while the camera is well above the lip.
- Your saved mode was `auto`, not `hidden`, when I checked, so it should become `arms` by itself.

## How the owner can see it
Use the test walls from report 02, then:

```
/arrakis-movement hands arms
/arrakis-movement slow 0.15        (slow 1 to restore)
/arrakis-movement arms             (list)
/arrakis-movement arms nod 20      (tune one)
/arrakis-movement arms reset
```

Armour:

```
/item replace entity @s armor.chest with leather_chestplate[dyed_color=3361970]
/item replace entity @s armor.chest with iron_chestplate
/item replace entity @s armor.chest with iron_chestplate[enchantments={protection:1}]
/item replace entity @s armor.chest with iron_chestplate[trim={material:"redstone",pattern:"coast"}]
/item replace entity @s armor.chest with air
```

For slim and wide, change the skin model in the launcher and restart.

Search `logs\latest.log` for:

| Text | Meaning |
|---|---|
| `First-person hands: saved mode arms` | on joining; `(was auto, now removed)` the first time |
| `Punchy API version` … `asked it to step aside` | Punchy call succeeded |
| `Could not ask Punchy` | it failed; send me the line |
| `First-person arms drawn (slim skin)` / `(wide skin)` | arms rendered (once per game start) |
| `First-person arm setting`, `First-person hands set to` | changed by command |
| `Mixin apply`, `moved wrongly` | should not appear |

## Suggested next steps (IDEA's view)
- Check the Punchy log line first, then judge the arms.
- If the hands leave the screen too early on 2-block walls, try `arms nod 20`.
- Check a shader pack before further tuning.

## Owner observations (human)

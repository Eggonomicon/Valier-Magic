---
title: Rune Scribe
school: hybrid
ages: [lv]
systems: [runes, forged-tools]
items: [valiermagic:rune_scribe, valiermagic:rune_stencil]
shots: [wiki-block-rune_scribe.png, wiki-item-rune_stencil_0.png, wiki-codex-page-confluence.rune_scribe.png]
codex: confluence.rune_scribe
quests: [embers.lv.rune_scribe]
---
The Rune Scribe cuts runes from GregTech plates, with ember for the heat and starlight for the inscription. A Rune Stencil chooses the rune; the plate's metal sets its tier.

## How to build it
- **Rune Scribe**: an LV hull, 2 Dawnstone plates, Aquamarine and 2 LV circuits (by hand with steel plates and a wrench, or in an LV assembler).
- **Rune Stencil**: paper, 2 Ember Shards and a key item; from MV on, also 4 plates of that age's metal. The LV ones: Mending (Aquamarine), Haste (redstone), Warding (an iron plate). Every stencil is listed on [Runes](/pages/core/runes.html).

## How to use it
1. Feed it ember with a receptor, and place it next to a starlight store.
2. Put a Rune Stencil in its stencil slot. It is kept, not used up.
3. Put at least 2 plates in its plate slot.
4. Each cut takes 2 plates and gives one rune.

| Plate | Rune tier |
| --- | --- |
| Steel | LV |
| Aluminium | MV |
| Stainless steel | HV |
| Titanium | EV |
| Tungstensteel | IV |
| HSS-G | LuV |
| Naquadah | ZPM |
| Neutronium | UV |
| Cosmic neutronium | UHV |
| Infinity | UEV |
| Transcendent metal | UIV |
| Spacetime | UMV |
| Star matter or magmatter | UXV |

Any stencil works with any of these plates: an LV Haste stencil and titanium plates cut an EV Rune of Haste.

## Energy and limits
- A cut of tier T costs 300 x 1.6^T ember (`embers.sockets.runeEmber`) and 15 x 1.6^T starlight (`embers.sockets.runeStarlight`): LV 480 and 24, HV 1,229 and 61, IV 3,146 and 157, UV about 12,900 and 644.
- Its store grows with the dearest rune the server has, so it always holds one cut.
- About one rune a second while both energies and plates last.

## Automation
Pipes put plates and stencils in and take runes out. WAILA shows "Next: cut Rune of Haste (LV)", the cost, what it waits for, or "Idle: needs 2 plates (steel to tungstensteel) and a Rune Stencil".

## Etching
A forged-tool part in the plate slot and a rune in the stencil slot etches the rune into the part. See [Forged traits](/pages/core/forged-traits.html).

## Tips
- Socket runes at the [Socketing Table](/pages/hybrid/socketing-table.html) (LV to EV) or the [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html) (IV and up).
- The WAILA idle line names steel to tungstensteel, but the later plates work too.

# Design research

Surveyed 2026-09-02. Three questions: what does good look like right now, what do finance apps
specifically do, and what can we take off the shelf instead of building.

## 1. The platform has a strong opinion, and we should take it

**Material 3 Expressive** shipped with Android 16 and is Google's most heavily validated design
update: 46 rounds of research, 18,000 participants. For an Android-only app (ADR 0001) this is
not one option among several -- it is the native idiom, it is free, and it is what the device
already looks like.

What it actually changes, beyond a coat of paint:

- **Bigger, more varied type.** An expressive display ramp, with weight and size used to make
  hierarchy obvious rather than polite.
- **Generous, varied shape.** Much rounder corners, and shape used as an identifying feature per
  component rather than one radius everywhere.
- **Tonal surface containers** instead of elevation shadows: `surfaceContainerLowest` through
  `surfaceContainerHighest`, a real ladder of depth that works in light and dark.
- **Springy motion.** Motion physics that respond to the gesture rather than playing a fixed
  curve.
- **Dynamic colour**, extracted from the user's wallpaper, if we allow it.
- New components: FAB menu, floating toolbar, split buttons, connected button groups, loading
  indicators.

Meanwhile iOS 26 went the opposite way with Liquid Glass -- translucency, refraction, depth. The
two platforms have genuinely diverged, which is one more reason ADR 0001 is right: a single
uniform interface across both now satisfies neither.

**The 2026 trend list**, minus the froth: AI-native interfaces, bento grids, gesture navigation,
accessibility-first, and *low-stimulus UI*. That last one matters for a finance app. A calm
surface that does not fight for attention is now the fashionable choice as well as the correct
one.

## 2. What finance apps do, and what to take from each

| App | Known for | Worth taking |
|---|---|---|
| **Copilot Money** | Widely called the best-looking budgeting app; everything feels polished and intentional | Restraint. Generous whitespace, a small palette, and typography doing the work instead of colour |
| **Monarch** | The strongest all-rounder across platforms | Information density that stays legible. It handles a lot without feeling like a spreadsheet |
| **Monzo** | Pioneered the neobank look; "hot coral" is instantly recognisable | **One bold, ownable colour.** A single saturated brand hue beats a tasteful multi-colour palette for recognition |
| **Revolut** | Multi-currency, crypto, stocks, budgeting in one app without feeling overwhelming | Progressive disclosure. The complexity is there and it is not on the first screen |

The pattern across all four: **a calm neutral ground, one confident accent, and typography
carrying the hierarchy.** None of them are colourful in the way a consumer app usually is.

### What none of them have

Not one is built around capture uncertainty, because not one of them captures -- they all
aggregate, where the data arrives already clean and already true. So the certainty language in
`03-design-system.md` has no prior art to borrow from and has to be invented. That is the part
of this design worth spending real effort on; the rest is well-trodden.

## 3. What we can reuse

Almost everything except the certainty language and the review flow.

| Need | Take | Not build |
|---|---|---|
| The whole component set | **`androidx.compose.material3`** with the expressive APIs | Buttons, sheets, dialogs, chips, nav, snackbars, date pickers |
| Component reference | [composables.com](https://composables.com) -- 158 M3 components with runnable examples, and an M3 Expressive section | Reading source to work out a signature |
| Expressive patterns | `meticha/material-3-expressive-catalog`, `NicosNicolaou16/Material_3_Expressive_List` | FAB menus, floating toolbars, button groups |
| Theme and palette generation | **Material Theme Builder** -- generates the full tonal palette and the Compose theme file from one seed colour | Hand-picking 40 colour roles |
| Charts | **Vico** -- Compose-native, M3-aware | Axes, scrolling, animation |
| Swipe to approve/reject | `SwipeToDismissBox` | The single most important gesture in the app, already in the box |
| Widgets | **Glance** | RemoteViews |
| Icons | `material-icons-extended`, referenced individually | Drawing an icon set |
| Encrypted storage | Room + `net.zetetic:sqlcipher-android` | A storage layer |

**The rule this implies:** if a component exists in Material 3, use it as-is and theme it. Build
custom only where the product is genuinely different -- the review card, the certainty marks, the
evidence panel, the gap notice. That is maybe six components out of sixty.

## 4. What this changes about our design

Three corrections to the first pass, all of them fair.

**It was not mobile-first.** The specification artboards were 900 to 1620px wide -- desktop
documents for a project with no web layer. Everything is now authored at phone width, including
the reference sheets. If a design cannot be read on the device it ships to, it is the wrong
artefact.

**It was too dense.** 10px navigation labels and 12px secondary text are web densities. Material
3 puts labels at 12sp minimum and body at 14-16sp, and touch targets at 48dp. The first pass was
a web layout wearing a phone frame.

**It ignored the platform.** Inventing a look from scratch when Material 3 Expressive exists
means paying for every component twice and still landing somewhere less coherent. The palette,
the shape system and the type ramp should come from the platform, with our identity expressed
through the seed colour, the type choice, and the parts that are genuinely ours.

## 5. The colour question, reopened

The first pass used a warm brown-black with amber, and it was wrong -- muddy, dated, and closer
to a leather-bound-ledger metaphor than to anything shipping in 2026.

What survives from it is one principle, and it survives because it is about legibility rather
than taste: **direction is not colour-coded.** Sign, weight and alignment carry income versus
expense. Red/green is the commonest colour-blindness collision, red reads as *error* rather than
*outgoing*, and a month of expenses rendered mostly red stops meaning anything.

Three directions are drawn as artboards rather than argued here, because a palette is a thing to
look at:

- **Paper** -- light-first, warm white, near-black ink, one deep accent. Calm and editorial;
  closest to Copilot. The safest and the least distinctive.
- **Signal** -- dark-first, true neutral, one high-chroma accent. Modern and technical, high
  contrast, strong at a glance in a shop.
- **Expressive** -- full Material 3 Expressive: tonal containers, generous rounding, large
  display type, colour-blocked cards, dynamic colour ready. The most native, the most modern, and
  the cheapest to build because it is what the toolkit already does.

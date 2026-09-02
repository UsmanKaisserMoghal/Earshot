# Design

UI/UX is not a finishing pass here. In a capture app the interface **is** the trust mechanism:
the user is being asked to believe that a machine read their bank alerts correctly. Everything
below serves that.

**Mobile-first is literal, not a slogan.** There is no web layer and none is planned, so every
artefact -- including the specification sheets -- is authored at phone width. A design that
cannot be read on the device it ships to is the wrong artefact.

**Material 3 Expressive is the substrate.** It shipped with Android 16 after 46 rounds of
research with 18,000 participants, it is what the device already looks like, and it is free.
Inventing a look from scratch means paying for every component twice and landing somewhere less
coherent. Our identity comes from the seed colour, the type choice, and the six components that
are genuinely ours. See [`05-design-research.md`](05-design-research.md).

## The design problem, stated honestly

Three things make this app harder to design than a normal finance tracker.

**1. The app is frequently uncertain, and must say so without being annoying.** A confident wrong
number is the worst outcome. A screen full of warnings is the second worst, because the user
learns to dismiss them. Uncertainty needs a visual language with more than two states.

**2. The main interaction is judgement, not entry.** The user's job is approving, correcting and
teaching -- not typing. That is closer to a triage inbox than to a spreadsheet, and almost no
finance app is designed that way.

**3. It must be legible at a glance and auditable on demand.** "You spent this much" is the
glance. "Because this SMS, parsed by this rule, matched this account, at this confidence" is the
audit. Both, without the second drowning the first.

## Principles

1. **Show the evidence, one tap away.** Never further, never in the way. Every number can answer
   "why".
2. **Certainty is a visual property.** Confirmed, proposed, and unsure look different at a glance,
   consistently, everywhere.
3. **The queue is the home.** What needs you comes before what happened.
4. **Nothing destructive without an undo**, and undo is visible, not a gesture people must know.
5. **Every number states its age.** A stale balance presented as current is how a tool misleads
   an honest user.
6. **Money is right-aligned, tabular, and never truncated.** Non-negotiable.
7. **One primary action per screen.** If there are two, the screen is two screens.
8. **Motion explains, or it is absent.** Transitions that show where a thing went, nothing else.

## The visual language of certainty

The single most important system in the app, and the one no existing finance app has.

| State | Means | Treatment |
|---|---|---|
| **Confirmed** | the user decided, or a bank statement proved it | full contrast, no adornment |
| **Auto** | a rule that earned auto-approve wrote it | full contrast, small rule mark |
| **Proposed** | captured and parsed, awaiting review | subdued fill, left edge accent |
| **Unsure** | parsed with low confidence, or a field is a guess | dotted underline on the uncertain field only |
| **Conflict** | two sources disagree | both values shown, neither chosen |
| **Gap** | arithmetic says something is missing | a stated amount, an account, and a nudge |

**The uncertainty attaches to the field, not the record.** A record whose amount is certain and
whose category is a guess should show exactly that. Marking the whole row "unsure" is what makes
people stop reading the marks.

## Colour

**Three directions are drawn rather than argued** -- Expressive, Paper and Signal -- because a
palette is a thing to look at. See the design canvas. What follows holds whichever wins.

Money apps default to red-and-green and it is a mistake on three counts: red/green is the most
common colour-blindness pair, red reads as *error* rather than *outgoing*, and a screen mostly
made of expenses becomes mostly red, which is exhausting and meaningless.

- **Direction is expressed by sign, alignment and a subtle weight difference**, not primarily by
  colour. `-4,500` and `+250,000` are legible in greyscale.
- **Colour is reserved for state**: needs attention, conflict, gap. It is scarce so it means
  something.
- **Categories get colour**, from a fixed accessible palette, because that is where colour
  genuinely encodes an unordered dimension.
- Full light and dark, with contrast checked rather than assumed. Dark is the default assumption
  for a phone opened at a shop counter.

## Type and number formatting

**Sizing is Material 3's, not the web's.** Body 16sp, secondary 14sp, navigation labels 12sp
minimum, touch targets 48dp and 56dp for list rows. The first pass used 10px nav labels and 12px
secondary text, which is a web density on a phone.

- One family, two or three weights. Money in **tabular figures**, always, so columns align.
- Currency symbol subdued relative to the digits; the digits are the content.
- Grouping separators per locale. Pakistani lakh/crore grouping is a real consideration and
  worth a decision rather than a default.
- Dates relative when recent ("today", "Tuesday"), absolute beyond a week. Never both in one list.

## Layout and navigation

Five destinations, because six is where a bottom bar stops being scannable.

```
  Today      Review      Ledger      Plan      Insight
   (•)        (3)
```

- **Today** -- balances, what happened, what needs you. Opens here.
- **Review** -- the queue. Badged with a count, and the count is the honesty mechanism.
- **Ledger** -- accounts, records, search.
- **Plan** -- budgets, schedules, debts, goals.
- **Insight** -- reports, forecasts, anomalies.

Settings is not a destination; it is reached from the profile affordance on Today.

## The three screens that carry the product

**Review card.** The most important screen in the app. Merchant, amount, account, date, and the
proposal. One tap reveals the raw message and the rule that matched. Swipe to approve, swipe to
reject, tap to edit. When it is an *enrich* rather than a *create*, the diff against the existing
record is the content -- what will change, and what will not.

**Record detail.** Everything, plus provenance: which observation, which rule, which confidence,
what was proposed and what the user changed. This is the audit surface and it is what makes the
capture claim checkable rather than a promise.

**Today.** Balances with their age, the day's activity, and at most one thing that needs
attention. Not a dashboard of twelve widgets; a page that answers "am I fine" and "is anything
waiting".

## Widgets

For this app widgets are load-bearing, not decoration.

- **Pending review count.** The one that keeps the pipeline honest. Build first.
- **The sheet** -- recent records and chosen balances, in the user's own layout.
- **Quick add** tiles.
- **Forecast** -- month-end projection as a range with its assumptions, never a single confident
  number.

Glance, refreshed from the periodic worker only.

## Method: draw it before building it

Usman asked for HTML or Figma-style components so the flows, states and data movement are visible
before they are code. That is right, and it is cheap.

**The artefact is a static HTML design canvas** in `docs/design/`, opened in a browser:

- A **component sheet**: money row, account card, review card, evidence panel, budget bar, the
  certainty states, empty states, error states.
- **Screen mockups** for the five destinations plus the three critical screens.
- **Flow diagrams**: alert to record; review to teach; conflict to resolution; import and export;
  where a permission grant sits.
- A **data and trust map**: what enters the device, what is stored, what is dropped, what may
  leave, and what can never leave.

HTML rather than Figma, for a specific reason: it is diffable, it lives in the repo next to the
decisions, it costs no account or licence, and the tokens defined in it -- colour, spacing, type
scale -- are the same tokens the Compose theme will use. A Figma file is a picture of an
interface; this is the interface's vocabulary written down once.

**It is a design tool, not a prototype.** No build step, no framework, no attempt to be the app.

## Implementation

Compose with Material 3 Expressive as the substrate and a project theme on top -- not Material's
defaults wearing a brand colour, and not a parallel design system either.

- **Theme generated, not hand-written.** Material Theme Builder turns one seed colour into the
  full tonal palette and the Compose theme file. Forty colour roles is not a thing to pick by
  hand.
- Design tokens in one file, mirroring the canvas.
- A component layer (`ui/components`) so a money row is written once.
- `LazyColumn` plus `SwipeToDismissBox` for the review queue: the gesture already exists.
- Vico for charts, Glance for widgets, `material-icons-extended` referenced individually.
- **Build custom only where the product is genuinely different**: the review card, the certainty
  marks, the evidence panel, the enrich diff, the gap notice, the teaching card. Six components
  out of sixty; everything else is Material 3 themed.
- Every component built for light, dark, large text, and long strings, because a merchant name
  from a POS terminal is not a designed string.

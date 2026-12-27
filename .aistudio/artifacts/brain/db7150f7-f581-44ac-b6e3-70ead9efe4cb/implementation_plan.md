# WuxiaLife UI Layout Restructuring Plan

This plan restructures only the presentation layer (`ui/`) of WuxiaLife—leaving game engines, ViewModels, and Room persistence untouched—so every screen stays uncluttered, uses progressive disclosure, and dedicates at least 55% (`>= 352 dp`) of a `360 × 640 dp` phone screen to main content.

## User Review & Confirmed Decisions

> [!IMPORTANT] Confirmed Layout Choices
> - **64 dp Bottom Navigation Bar**: Keep **Life**, **Activities**, **People**, and **Cultivation** as primary tabs (icons only for unselected tabs; icon + single-line label for the selected tab) plus a **More** overflow button opening a compact sheet for **Profile**, **Settings**, **Saved Chronicles**, **Legacy Hall**, **Main Menu**, and **Style Guide**.
> - **56 dp Slim Top Bar Stat Rings**: Display **Qi**, **Health**, **Smarts**, and **Looks** as 4 mini stat rings alongside character **name**, **age**, and **realm seal**, hiding on scroll down and reappearing on scroll up.
> - **LifeScreen Stats Relocation**: Move `QuickStats` and full character status details out of `LifeScreen` and into the **tap-to-expand Full Stats Sheet** triggered from the slim top bar, keeping `LifeScreen` focused on the chronicle timeline.

---

## 1. Overview & Target Metrics (`360 × 640 dp` Budget)

Reducing persistent shell chrome from `~140.5 dp` (`60 dp` top bar + `80.5 dp` bottom bar) down to **`~120 dp`** (and **`~64 dp`** when the slim top bar hides on scroll down) immediately increases available viewport height inside the main shell to **`472–528 dp` (`73.8%–82.5%`)**. Combined with progressive disclosure inside each screen:

| Screen | Before Main Content (`360×640`) | Target After (`360×640`) | Target Gain |
|---|---|---|---|
| **Life** | `~87–183 dp` (`14%–29%`) | **`~428–484 dp` (`66.9%–75.6%`)** | Full header + stats moved to top bar sheet; compact 2-line cards + floating `72 dp` seal |
| **Activities** | `~99–151 dp` (`15%–24%`) | **`~380–436 dp` (`59.4%–68.1%`)** | Single horizontal chip row + compact 1-line rows (`name · cost · chevron`) + sheet inspector |
| **People** | `~331 dp` (`51.8%`) | **`~416–472 dp` (`65.0%–73.8%`)** | Compact 1-row NPC entries + grouped action sheet on tap |
| **Cultivation** | `~159 dp` below hero (`70.5%` scroll) | **`~384–440 dp` (`60.0%–68.8%`)** | Compact realm status strip + single segmented selector; details on tap |
| **Profile** *(via More)* | `~275 dp` (`43.0%`) | **`~440–496 dp` (`68.8%–77.5%`)** | Opened cleanly as a focused route without bloated banner overhead |
| **Event Screen** | Shared single scroll | **100% full-screen split** | Independent scrollable narrative (`>= 60%`) + fixed scrollable choices (`<= 40%` height) |

---

## 2. User Experience & Screen-by-Screen Design

### Persistent Chrome & Navigation Shell
- **Scroll-Aware 56 dp Top Bar**: A single `max 56 dp` row showing character **name**, **age badge**, **realm seal stamp**, and **4 mini circular rings (`Qi`, `Health`, `Smarts`, `Looks`)** with high-contrast tooltips/content descriptions. Scrolls smoothly out of view on downward scroll via `NestedScrollConnection` and returns immediately on upward scroll.
- **Tap-to-Expand Full Stats Sheet**: Tapping the slim top bar opens a `WuxiaBottomSheet` presenting the full hero banner, Breakthrough / Qi Deviation actions, all 8 attributes, Wealth, Reputation, Yin-Yang Karma bar, and current situation summary.
- **Compact 64 dp Bottom Bar + More Sheet**: Unselected items render crisp Material icons with accessible labels (`contentDescription`); only the active tab shows its short label (`maxLines = 1`), keeping bar height `<= 64 dp` above system navigation insets. Wide screens (`>= 600 dp`) preserve a compact `NavigationRail`. Tapping **More** opens a grouped modal sheet linking to **Profile**, **Saved Chronicles**, **Legacy Hall**, **Settings**, **Main Menu**, and **Style Guide**.

### Progressive Disclosure Across In-Game Tabs
- **Life Feed**:
  - Removes the fixed `CharacterHeader` and `QuickStatsStripCard` from the scroll stream; retains a minimal search/filter toggle or compact toolbar icon row (`12 dp` screen padding, `16 dp` section spacing).
  - Compact feed items (`2 lines` preview + chevron expand-in-place) grouped by year with sticky year headers.
  - Converts the bottom `Age Up` seal into a **`72 dp` floating circular seal** anchored over the feed corner/bottom-end (`navigationBarsPadding()` + `12 dp` margin) without an opaque gradient bar eating vertical space. Long-press continues to open Auto-Advance rules.
- **Activities**:
  - Single horizontal scrollable row of category chips (`All` + categories + Travel / Sects / Techniques entry chips, replacing multi-row `FlowRow` stacks and the extra annual/last-used banners—tucking search & filter inside a toggleable icon button).
  - Each activity renders as a **one-line compact row** (`name`, `cost icon/value`, `chevron`). Tapping opens the rich details/risk/effects/execute `WuxiaBottomSheet` on phones or updates the side detail pane on tablets (`>= 840 dp`).
  - Travel & Sects rows similarly collapse multi-button city/rank grids into compact one-line rows that expand/sheet on tap.
- **People**:
  - Compact header (`Title` + single `Actions / View` menu replacing stacked buttons and chip rows) above one-line-tall compact NPC rows (**Avatar**, **Name**, **single compact relationship meter bar**).
  - Tapping an NPC opens a **grouped Bottom Sheet** with segmented intent tabs (**Friendly**, **Romantic**, **Hostile**, **Business**, **Mentoring**) plus bio/traits/memories toggleable inside the sheet—keeping action buttons concise and scannable. On tablets/foldables (`>= 840 dp`), the right detail pane displays the same grouped inspector inline.
- **Cultivation & Profile**:
  - **Cultivation** trims the tall Hero Orb card into a compact horizontal realm summary + `Enter Breakthrough` action chip (`<= 96 dp`) above segmented tabs (`Path`, `Techniques`, `Meridians`), leaving most of the viewport to the path/grid.
  - **Profile** (accessed via **More** with a clean back header) compacts the hero header and replaces wide scrollable chips with a compact segmented tab strip.

### Full-Screen Event Screen & Result Flow
- **True Full-Screen Layout**: Replaces the inset-padded card dialog with an edge-to-edge full-screen ink-wash surface (`systemBarsPadding()`), keeping `12 dp` horizontal padding.
- **Locked Two-Zone Vertical Split**:
  - **Top Scrollable Narrative (`weight(1f)` — at least 60% of height)**: Header (`Seal`, title, category, auto-advance toggle), compact `ProceduralEventScene`, and independently scrollable narrative text with tap-to-complete / Skip action.
  - **Bottom Fixed Choices Container (`heightIn(max = screenHeight * 0.40f)`)**: Separated by a `CloudDivider` and scrolls on its own if choices exceed 40% height.
- **Compact Choice Rows**: One compact row per choice featuring the **mini success-chance ring**, choice label, risk tint, and a **single requirements icon** (`48 dp` tap target) that expands inline to show stat prerequisites when tapped—keeping choices scannable without multi-row chip clutter.

---

## 3. Key Product Decisions & Trade-Offs

- **NestedScroll Top-Bar Collapse vs Fixed Collapsible Card**
  - *Chosen Approach*: Use a shared `NestedScrollConnection` inside `WuxiaApp` so `Life`, `Activities`, `People`, and `Cultivation` all drive the 56 dp top bar hide/show smoothly on scroll.
  - *Why*: Reclaims `56 dp` of reading space during scrolling on small `360 × 640 dp` screens without adding per-screen scroll-tracking boilerplate.
- **Inline Requirement Disclosure on Event Choices**
  - *Chosen Approach*: Collapse `minQi` / `minSmarts` / `minHealth` / `minWealth` badges behind a single tappable requirement indicator icon on each choice row.
  - *Why*: Keeps 3–4 choices comfortably visible within the `<= 40%` fixed choices zone even at `200%` font scale and `320 dp` width.
- **Unified WindowInsets Discipline**
  - *Chosen Approach*: Let `Scaffold` / `ModalBottomSheet` consume system bar insets cleanly once—avoiding stacked `.windowInsetsPadding(WindowInsets.safeDrawing)` and `.navigationBarsPadding()` inside child screens.
  - *Why*: Prevents double bottom/top padding on edge-to-edge devices and keeps `320 dp` / landscape viewports tight and balanced.

---

## 4. Architecture, Spacing Rules & Verification Strategy

```
┌──────────────────────────────────────────────────────────────────────┐
│                         WuxiaApp In-Game Shell                       │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │ Slim Top Bar (<=56dp, auto-hides on scroll down)               │  │
│  │  [Name · Age] [Realm Seal] [4 Mini Rings: Qi · HP · Int · Lks] │  │
│  └──────────────────────────────┬─────────────────────────────────┘  │
│                                 │ Tap -> Full Stats BottomSheet      │
│  ┌──────────────────────────────▼─────────────────────────────────┐  │
│  │ Main Content Viewport (>=55% of 360x640dp; 12dp pad, 16dp gap) │  │
│  │  • Compact Phone (<600dp): Single-pane + BottomSheets          │  │
│  │  • Tablet/Foldable (>=840dp): Two-pane (List + Details)        │  │
│  └──────────────────────────────┬─────────────────────────────────┘  │
│  ┌──────────────────────────────▼─────────────────────────────────┐  │
│  │ Slim Bottom Bar (<=64dp): Life | Activities | People | Cultiv. │  │
│  │ + [More] -> Overflow Sheet (Profile, Saves, Legacy, Settings)  │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

### Verification Plan
- **No Logic/DB Changes**: Zero edits outside `ui/` (ViewModels, Room DAOs/Entities, and Domain Engines remain untouched).
- **Automated Responsive & Layout Tests (Robolectric + Compose UI Tests)**: Verify zero clipping/overlap and `>= 55%` main content height at `360 × 640 dp`, `320 dp` width, `200%` font scale (`fontScale = 2.0f`), landscape (`640 × 360 dp`), and tablet two-pane (`900 × 700 dp`).
- **Build & Regression Check**: Run `compile_applet` and `gradle :app:testDebugUnitTest`, then deliver the before/after changed-files summary and measured main-content height table per screen.

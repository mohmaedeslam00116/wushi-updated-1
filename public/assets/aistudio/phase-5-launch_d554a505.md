# Phase 5: Launch (الإطلاق)
## WuxiaLife — Google AI Studio Prompts

**Duration:** 1 week
**Goal:** Testing, localization, Play Store submission
**Prerequisite:** Phase 4 complete

---

## Prompt 5.1: Final Polish & Testing

```
Final polish and testing for WuxiaLife:

1. Performance optimization:
   - Profile with Android Studio profiler
   - Optimize event loading (lazy load, cache)
   - Optimize Room queries (add indexes on age, location, sect)
   - Reduce recomposition (use remember, derivedStateOf, immutable data)
   - Use LazyColumn for all lists (life feed, events, NPCs)
   - Avoid creating new objects in composable functions
   - Use Modifier.graphicsLayer for animations (not Modifier.offset)

2. Bug fixing:
   - Fix any crash reports
   - Fix UI glitches (overlapping text, missing padding)
   - Fix logic bugs (incorrect stat calculations, wrong event conditions)
   - Fix save/load issues (corruption, missing data)
   - Fix navigation issues (back button, deep links)

3. Edge cases:
   - Empty states (no events for age, no NPCs, no items)
   - Max values (stats at 100, wealth overflow)
   - Min values (health at 0 = death, wealth at 0)
   - Long text (event descriptions, NPC names)
   - Rapid tapping (debounce Age Up button)
   - Rotation (state preservation)
   - Process death (state restoration)

4. Testing checklist:
   - [ ] Create new life → age up 10 years → no crash
   - [ ] Cultivation → breakthrough → success and failure
   - [ ] Relationship → interaction → meter changes
   - [ ] Activity → execute → result correct
   - [ ] Combat → duel → result correct
   - [ ] Death → legacy screen → new life
   - [ ] Heir → continue bloodline → family reshape
   - [ ] Marriage → children → raising
   - [ ] Travel → region change → events update
   - [ ] Save → close app → reopen → state restored
   - [ ] Font scaling 200% → UI readable
   - [ ] Reduced motion → animations disabled

5. Code quality:
   - Remove debug logs
   - Remove unused imports
   - Add KDoc comments to public functions
   - Ensure consistent naming
```

**After build:** Run full testing checklist. Fix all issues found.

---

## Prompt 5.2: Localization (Arabic + Chinese)

```
Add localization support to WuxiaLife:

1. String resources:
   - Create res/values/strings.xml (English default)
   - Create res/values-ar/strings.xml (Arabic)
   - Create res/values-zh/strings.xml (Chinese Simplified)

2. RTL support:
   - Add android:supportsRtl="true" to AndroidManifest
   - Use start/end instead of left/right in layouts
   - Test Arabic layout (mirror navigation, text alignment)

3. Arabic localization:
   - Translate all UI strings to Arabic
   - Arabic numerals (٠١٢٣٤٥٦٧٨٩) or Western (0123456789) — user preference
   - Arabic date format
   - RTL text in Compose (use LocalLayoutDirection)

4. Chinese localization:
   - Simplified Chinese strings
   - Chinese numerals (optional)
   - Chinese date format

5. Content localization:
   - Events: title + titleAr + titleZh, description + descriptionAr + descriptionZh
   - Sects: name + nameAr + nameZh
   - Techniques: name + nameAr + nameZh
   - Locations: name + nameAr + nameZh

6. Language selection:
   - Settings screen: language picker (Arabic, Chinese, English)
   - Persist choice in DataStore
   - Apply on app restart

7. Testing:
   - Switch to Arabic → verify RTL layout
   - Switch to Chinese → verify characters render
   - Switch to English → verify LTR layout
   - Test all screens in each language
```

**After build:** Test all 3 languages. Verify RTL. Verify Chinese characters.

---

## Prompt 5.3: Play Store Preparation

```
Prepare WuxiaLife for Play Store submission:

1. App icon:
   - 512x512 PNG (high-res)
   - Martial arts theme: sword + ink brush + gold accent
   - Adaptive icon (foreground + background)

2. Screenshots (5-8):
   - Life screen (with stats and life feed)
   - Event dialog (with choices)
   - Cultivation screen
   - People screen (relationships)
   - Combat screen
   - Death/legacy screen
   - Dark theme showcase

3. Store listing:
   - Title: "WuxiaLife — محاكي حياة ووشيا"
   - Short description (80 chars): "عيش حياة في عالم فنون القتال الصينية"
   - Full description (4000 chars): detailed feature list
   - Category: Role Playing / Simulation
   - Content rating: 13+ (violence in martial arts context)
   - Tags: wuxia, life simulator, text-based, martial arts, cultivation

4. Privacy policy:
   - Data collection: none (offline-first)
   - Firebase: optional cloud sync (user-controlled)
   - No ads, no tracking
   - Host on GitHub Pages or similar

5. Release build:
   - Sign APK with managed keystore (AI Studio handles this)
   - Enable R8/ProGuard (minify)
   - Test release build on physical device
   - Verify no debug code remains

6. Play Console:
   - Create app listing
   - Upload screenshots
   - Set content rating
   - Configure internal testing track
   - Add testers (up to 100)

7. Final checks:
   - [ ] No crash on launch
   - [ ] No ANR (Application Not Responding)
   - [ ] All features work in release build
   - [ ] Privacy policy accessible
   - [ ] Content rating appropriate
```

**After build:** Submit to internal testing track. Test with real devices.

---

## Prompt 5.4: Firebase Cloud Sync (Optional)

```
Add Firebase cloud sync to WuxiaLife (optional, for v1.1):

1. Firebase setup:
   - Enable Firestore
   - Enable Authentication (Google Sign-In)
   - Configure security rules

2. Firestore structure:
   users/{userId}/
     ├── saves/{saveId}/
     │   ├── character (doc)
     │   ├── events (collection)
     │   ├── relationships (collection)
     │   └── metadata (doc)
     └── settings (doc)

3. Security rules:
   - Users can only read/write their own data
   - No cross-user access
   - Validate data structure

4. Sync logic:
   - On login: pull cloud saves
   - On save: push to cloud (if online)
   - Offline: queue writes, sync when online
   - Conflict resolution: last write wins (timestamp-based)

5. UI:
   - Settings screen: "Cloud Sync" toggle
   - Login screen: "Sign in with Google"
   - Sync status indicator
   - Manual sync button

6. AI Logic (optional):
   - Use Gemini for dynamic event generation
   - Use Gemini for NPC dialogue
   - Use Gemini for quest descriptions
   - Cache results locally

Note: Firebase is optional. App works fully offline without it.
```

---

## Phase 5 Checklist

- [ ] Performance optimized (no jank, no crashes)
- [ ] All bugs fixed
- [ ] Edge cases handled
- [ ] Testing checklist passed
- [ ] Arabic localization complete
- [ ] Chinese localization complete
- [ ] RTL layout verified
- [ ] Play Store listing prepared
- [ ] Privacy policy published
- [ ] Release build tested
- [ ] Internal testing submitted
- [ ] Firebase sync working (optional)

## Launch Checklist

- [ ] App launches without crash
- [ ] All features work in release build
- [ ] No ANR issues
- [ ] Performance acceptable (60fps)
- [ ] Memory usage acceptable (<200MB)
- [ ] Battery usage acceptable
- [ ] All 3 languages work
- [ ] Privacy policy accessible
- [ ] Content rating appropriate (13+)
- [ ] Internal testers can install and play

## Post-Launch (v1.1+)

- [ ] Monitor crash reports
- [ ] Gather user feedback
- [ ] Fix reported bugs
- [ ] Add more events (500+)
- [ ] Add more regions
- [ ] Add more sects
- [ ] Implement dynamic content (Gemini)
- [ ] Add achievements expansion
- [ ] Add new game modes
- [ ] Improve cloud sync

---

*Phase 5 — Launch*
*تم إعداده بواسطة وكيل البحث (Deep Research Agent) في 26 نوفمبر 2026.*
*مكمل لـ `wuxia-life-simulator-gdd.md` (v1.0) و `wuxia-life-simulator-gdd-v2.md` (v2.0).*

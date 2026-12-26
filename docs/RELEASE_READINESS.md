# Danayar release readiness

Last reviewed: 2026-12-26

This checklist tracks release blockers verified from the repository. A checked item must be backed by a passing CI run or a real-device/store test; code scaffolding alone does not count as completion.

## Addressed in this branch

- [x] Remove the universal default parent PIN.
- [x] Require a four-digit PIN to be chosen and confirmed on first use of the parent dashboard.
- [x] Reject empty, malformed, or mismatched PINs in the PIN policy.
- [x] Add unit tests for the PIN policy.

## Still required before a public release

- [ ] Confirm the final Android application ID with the publisher and verify it matches any existing store listing. Do not change it after publication.
- [ ] Confirm the Kotlin namespace and generated resource references build cleanly.
- [ ] Run the complete Android unit/Robolectric test suite on this branch.
- [ ] Run Firestore emulator security-rule tests.
- [ ] Verify Firebase production configuration, App Check enforcement, and least-privilege Firestore rules.
- [ ] Replace the local-only purchase placeholder with real Bazaar/Myket purchase flows and server-side receipt validation.
- [ ] Verify restore purchases, subscription expiry, refunds, and account/device changes.
- [ ] Integrate and test a real Iranian ad SDK; verify child-directed ad settings and ensure no ads appear during lessons/exams or for VIP users.
- [ ] Complete textbook page extraction and expert review; distinguish verified textbook material from authored practice throughout the UI.
- [ ] Verify all content references, edition years, and commercial display/republication rights.
- [ ] Test sign-in, guest mode, offline behavior, data deletion, privacy disclosures, and account deletion on physical devices.
- [ ] Build and sign release APK/AAB with the publisher's production upload key; verify the artifact and signing certificate.
- [ ] Complete closed testing in Cafe Bazaar and Myket before public rollout.

## Known implementation boundaries

- The parent PIN is a local convenience gate. It is stored through DataStore, which is not an encryption layer by itself; do not treat it as a strong credential. Consider an Android Keystore-backed encryption design before relying on it for sensitive protection.
- A first-time user who reaches the parent dashboard can create its PIN. The app currently has no independent adult identity verification.
- Firestore rules currently allow the signed-in owner to update `parentDailyLimitMinutes` and `parentSpendingBlocked` on their own profile. These fields are therefore not enforceable parental controls against a student who controls that account. A trusted parent identity/custom claim or server-mediated control flow is required before making that security claim.
- Payment and advertising abstractions are not proof of working provider integrations. Store/network credentials and end-to-end verification are required.
- Curriculum page counts are metadata, not evidence that every page has been extracted, reviewed, and licensed for display.

## Release decision

Do not publish publicly until every required item above is either completed or explicitly accepted by the product owner with a documented risk decision.

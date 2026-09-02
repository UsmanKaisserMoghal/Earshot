# 0001 -- Android only, native Kotlin, no cross-platform layer

**Status:** accepted
**Date:** 2026-09-02

## Context

The app's reason to exist is that it reads the bank alerts already arriving on the phone. Every
other feature -- accounts, budgets, debts, forecasts -- exists in a dozen apps already. The
capture is the product.

So the platform question is not "which framework" but "where does capture work at all".

**On Android it works.** `NotificationListenerService` gives an app every notification posted on
the device, bound and kept alive by the system. `READ_SMS` gives the entire message history plus
live delivery. Both are grantable by a user who wants them. Verified against 8,316 real messages.

**On iOS it does not, and will not.** There is no `NotificationListenerService` equivalent for
third-party apps, and no SMS read access at all. The one 2026 exception is notification
forwarding to *authorised wearable accessories*, EU-only, added under Digital Markets Act
pressure -- and its terms explicitly forbid using forwarded notifications for "profiling,
training models", forbid passing them to another application, and forbid storing them off the
target device. It is not a route for a finance app; it is a route for a watch.

iOS is not entirely closed to automatic capture. Since iOS 17 a Wallet personal automation in
Shortcuts fires on Apple Pay transactions and can hand details to an app -- WalletPal, Monetor
and Finny are built on it -- and screenshot or receipt OCR covers some of the rest. But that is a
**different, much narrower product**: Apple Pay only, no SMS, no bank push, no history. It also
happens to be useless in Pakistan, where Apple Pay does not operate.

The markets where alert-parsing matters most -- Pakistan, South Asia, the Middle East, Africa,
Latin America, everywhere the aggregators do not reach -- are overwhelmingly Android.

## Decision

**Build a native Android application in Kotlin. Ship no iOS app, and add no cross-platform
abstraction in anticipation of one.**

Concretely, that rules out three things that would otherwise be defensible:

- **Not Flutter.** Every hard part of this app is Android platform code: the notification
  listener, the SMS provider, WorkManager, Glance widgets, the Keystore, LiteRT. Flutter would
  mean writing all of that in Kotlin anyway and then talking to a Dart app across a platform
  channel. The framework would add a boundary and remove nothing.
- **Not Kotlin Multiplatform or Compose Multiplatform**, for now. Both are production-ready in
  2026, and Compose Multiplatform for iOS went stable in May 2025. Neither pays for itself when
  there is one target. The tax is real: expect/actual declarations, a narrower library set, and
  slower builds, for a portability we have decided not to use.
- **Not a web or PWA shell.** No notification access, no SMS, no background work.

**What is retained instead of portability: a clean domain module.** The parsing, merging, account
resolution, ledger arithmetic and reconciliation live in a pure-Kotlin module with no Android
imports. That module is unit-testable on the JVM without an emulator, which is the immediate
benefit, and it is the module KMP would need if this decision is ever revisited. **We pay nothing
now and keep the door open**, which is the correct trade for a portability requirement that does
not exist yet.

## Consequences

Good: full access to every platform API without a bridge. The hard parts are written once, in the
language the platform speaks. No framework upgrade treadmill, no abstraction leaking, no
second-class widget story. Development is markedly faster for one developer.

Costly: no iOS users, ever, unless this ADR is superseded. Given that the differentiating feature
cannot exist there, an iOS app would be a different product wearing the same name, and would
likely disappoint anyone who came to it expecting automatic capture.

Accepted: if the project ever wants iOS, the honest framing is a **separate, narrower app**
(Apple Pay via Shortcuts, OCR import, manual entry, and sync from an Android device), not a port.
That is a product decision, not a porting exercise, and the shared domain module is what would
make it cheap.

Accepted: desktop and web are equally out of scope. A read-only web view over exported data is a
possible future convenience and is explicitly not a second client.

## Minimum supported version

**minSdk 29 (Android 10), targetSdk current.** Below 29 the notification and background story
diverges enough to cost real code, and the device this is being built for runs Android 16. The
figure is revisited only with data about real users, never in the abstract.

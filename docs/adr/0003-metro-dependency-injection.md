# Metro replaces Hilt for dependency injection

Follows [ADR 0001](0001-ios-with-kotlin-multiplatform.md).

## Decision

- [Metro](https://github.com/ZacSweers/metro) 1.6.1 is the DI framework in every module.
  Hilt, Dagger, and KSP are not in the build.
- The `openpiano.metro` convention plugin applies the Metro Gradle plugin.
- Bindings use aggregation in `AppScope`:
  - An implementation class uses `@ContributesBinding`. A singleton also uses `@SingleIn(AppScope::class)`.
  - A provider is a `@ContributesTo` `@BindingContainer` object.
  - The application `Context` comes from the `AppGraph` factory, without a qualifier.
- MetroX `metrox-viewmodel-compose` supplies ViewModels.
  A ViewModel uses `@ViewModelKey` and `@ContributesIntoMap`.
  `MainActivity` provides `LocalMetroViewModelFactory`, and screens call `metroViewModel()`.
- `OpenPianoApplication` creates `AppGraph` and reads its bindings through `OpenPianoGraph`.
- Instrumented tests use `OpenPianoTestRunner` and `OpenPianoTestApplication`.
  `TestAppGraph` excludes `OboeAudioEngine` and `UserPreferencesRepositoryImpl` and provides fakes.
  A rule creates a new graph before each test.
- `build-logic` compiles with Java 21, because the Metro Gradle plugin is Java 21 bytecode.
  The app modules target Java 17.

## Reason

Hilt has no KMP support.
Metro validates the graph at compile time on Android and iOS.
`metrox-android` is not used, because it requires minSdk 28 and the app has minSdk 26.

## Consequence

- Metro reports style warnings, and `allWarningsAsErrors` turns them into errors.
  Examples: `@Inject` belongs on the class, and a provider interface must be a `@BindingContainer`.
- `MainActivity` has no constructor injection. It reads the graph from `OpenPianoApplication`.
- Metro has one primary maintainer and a compiler plugin.
  A Kotlin upgrade can wait for a Metro release.

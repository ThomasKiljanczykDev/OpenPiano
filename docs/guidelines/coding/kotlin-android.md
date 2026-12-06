# Kotlin and Android conventions

The module map and the dependency direction are in the `## Modules` section of the root `AGENTS.md`.

## Naming

- Classes, objects, and interfaces: `UpperCamelCase`.
- Functions and properties: `lowerCamelCase`.
- `const val` constants: `UPPER_SNAKE_CASE`.
- Composables use `UpperCamelCase` and a noun name.
  A composable returns `Unit` but represents UI.
- Test methods use backtick-quoted sentences.
  The tests under `core/model/src/test` show the pattern.

## Nullability

- Write no bare `!!`.
  If a non-null assertion is safe, add a one-line comment that states the invariant.
  Otherwise, handle the null case.
- Where a null value means "one of several states",
  use `?:`, `?.let`, or a sealed type or an enum instead of a nullable flag.

## Scope functions

- `let` transforms a non-null value inline, usually after `?.`.
- `run` computes a result from the members of a receiver.
- `with` groups several calls on the same receiver without a `.` chain.
- `apply` configures an object and returns the object, as a builder does.
- `also` adds a side effect, for example logging or validation, and returns the value unchanged.

## Coroutines and Flow

Do not hardcode `Dispatchers.IO` or `Dispatchers.Default` in injected code.
Inject a `CoroutineDispatcher` with the `@Dispatcher(OpenPianoDispatcher.…)` qualifier.
The qualifier is in `core/common/src/main/kotlin/dev/thomas_kiljanczyk/openpiano/core/common/di/Dispatcher.kt`.
`CoroutineModule` in the same package provides the dispatchers.
Tests can then replace the dispatchers.

This rule does not apply to the `core:audio` touch-to-sound path.
That path obeys the hot-path rules in `AGENTS.md` and the touch-to-sound section of
[`compose.md`](compose.md#touch-to-sound-path).

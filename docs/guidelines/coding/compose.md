# Compose conventions

## Stateful and stateless overloads

Give a screen-level composable two overloads:

- A stateful overload that owns or collects the state, for example from a `ViewModel`.
- A stateless overload that takes plain parameters and lambdas.

You can preview and test the stateless overload without a `ViewModel`.

## `remember` and `rememberSaveable`

- `remember` keeps a value across recomposition only.
  Use it for values that can go away on a configuration change or a process death,
  for example derived values, cached values, and animation state.
- `rememberSaveable` keeps a value across a configuration change and a process death, through the saved instance state.
  Use it for state that the user expects to keep, for example a selection, a scroll position, or a toggle.

## Side effects

- `LaunchedEffect(key)` starts a coroutine for the lifetime of the composable.
  The coroutine starts again when `key` changes, for example to collect a `Flow` into state.
- `DisposableEffect(key)` registers and unregisters a listener or a resource outside Compose.
  Release it in the `onDispose` block.
- `SideEffect` publishes Compose state to code outside Compose after each successful recomposition.
  It has no cleanup.

## Previews

Add a `@Preview` for the stateless overload with representative sample data.
Do not add a preview for the stateful overload that uses the `ViewModel`.

## Touch-to-sound path

The pointer handler in `feature:keyboard:impl` calls `AudioEngine.noteOn` and `noteOff`
directly from the touch callback.
Call them directly, not through a coroutine, a `Flow`, a `ViewModel`,
or code that causes a recomposition before the call.
The reason is in the `AGENTS.md` section "Hot path — `core:audio`".

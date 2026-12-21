# `:features:componentlibrary`

The Component Library screen: SAGE's `:common:ui:component-library` gallery as the reference
integration. A debug tool reached from the shared Settings screen's Developer section, which is
hidden until developer options are unlocked by tapping Build date five times.

See [`docs/modules/features-componentlibrary.md`](../../docs/modules/features-componentlibrary.md).

- `ComponentLibraryState` holds a `ComponentLibraryConfig` and returns the catalog plus the sample's
  form rows (SAGE's shared `TextFieldListModel`, `ButtonListModel`, `FormMessageListModel`).
- `ComponentLibraryViewModel` forwards `ComponentLibraryAction`s to SAGE's pure `reduce` and exposes
  no typed state flow: the shell's `ComponentLibraryHost(state.listItems)` reads the live style from the
  invisible carrier row SAGE appends to the list.
- Plugins mirror `:features:settings`: `sage.kmp` + `sage.kmp.js` + `metro`.

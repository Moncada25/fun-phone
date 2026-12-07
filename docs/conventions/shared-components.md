# Componentes compartidos para diálogos, sheets y botones

Las features y `:app` no llaman a `AlertDialog`, `BasicAlertDialog`, `ModalBottomSheet` ni a los
botones de Material 3 (`Button`, `TextButton`, `OutlinedButton`, `FilledTonalButton`,
`ElevatedButton`); usan `ConfirmDialog`, `MessageDialog`, `OptionsDialog`, `AppDialogSurface`,
`ButtonSheetScaffold`, `FormSheet`, `SettingsSelectionSheet` y `AppButton`. `:feature:games`
queda fuera porque conserva su identidad arcade.

**Why**: cada feature acababa con su propio marco, radio, altura y color de acento; los
componentes compartidos dan la misma forma, jerarquía y accesibilidad en toda la app
(DESIGN.md §4).

Enforced by: ktlint · `funphone:shared-components` (solo en `src/main` de `feature/*` y `app`, y
solo cuando el nombre viene de `androidx.compose.material3`)

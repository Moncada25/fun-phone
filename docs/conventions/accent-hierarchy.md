# Jerarquía neutral-first del acento

Las pantallas no construyen containers con `colorScheme.primary.copy(alpha = ...)`, tampoco a
través de un alias local (`val accentColor = MaterialTheme.colorScheme.primary`), ni leen los
roles `secondary*` o `tertiary*`. La selección y los estados activos usan `primaryContainer`, y lo
decorativo usa roles neutros de superficie.

**Why**: `ContactsAppTheme` deriva todos los roles de una sola semilla. Los containers con alpha y
los roles secundarios rompen el contraste y la coherencia entre acentos (DESIGN.md).

Enforced by: ktlint · `funphone:accent-hierarchy` (solo en `src/main`);
`scripts/verify-accent-color-contract.sh` cubre el uso de la semilla y la paleta.

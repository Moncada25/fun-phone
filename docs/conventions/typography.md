# Tamaños de texto desde la tipografía del tema

Las features no fijan `fontSize = N.sp` con un literal; eligen un estilo de
`MaterialTheme.typography` y, si hace falta, ajustan peso o color. `:feature:widgets` (Glance) y
`:feature:games` (identidad arcade) quedan fuera.

**Why**: los tamaños fijos ignoran la familia tipográfica elegida y rompen la jerarquía; los roles
del tema mantienen la escala coherente y respetan la escala de fuente del usuario (DESIGN.md §3).

Enforced by: ktlint · `funphone:no-fixed-font-size` (solo en `src/main` de `feature/*`)

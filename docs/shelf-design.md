# Estantería (Shelf)

Notas de diseño de la sección **Estantería** de Atril (Android y escritorio).

- **Tema**: usa los tokens de Material 3 (`MaterialTheme.colorScheme`,
  `typography` y `shapes`) para fondo, tarjetas, chips, badges y baldas, de
  modo que respeta el tema claro/oscuro del resto de la app. El concepto de
  balda se mantiene con `surfaceContainer*`, `outline` y `outlineVariant`.
- **Carátulas**: cada tarjeta mide las dimensiones intrínsecas de su imagen
  (Coil en Android, bitmap decodificado en escritorio) y adopta su proporción
  real ancho/alto con un clamp de seguridad (`0.5`–`1.6`). La carátula se
  muestra completa con `ContentScale.Fit`; si no hay imagen o no se conocen
  sus dimensiones se usa `0.70` (retrato ~10:14) con placeholder y nombre.
- **Filas**: cada fila agrupa las tarjetas en columnas y su altura se adapta
  a la tarjeta más alta; las tarjetas se alinean por abajo sobre la balda.
  Título y badges van fuera de la carátula para no taparla.
- **Lógica compartida**: `ShelfLayout` en `:core` concentra la normalización
  de proporciones, el cálculo de columnas/alturas y el troceado en filas, con
  tests en `core/src/test`.
- **Inspiración**: el comportamiento de estantería con carátulas a proporción
  real está inspirado en el sistema de shelf del frontend Jump (Ryan Retro).
  No se ha copiado ni reutilizado código ni assets de esa aplicación.

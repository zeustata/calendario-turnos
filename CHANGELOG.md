# Historial de Novedades — Calendario de Turnos

## v0.3.3 (2026-11-30)
- Tabla de tarifas parametrizada por año (preparada para la actualización oficial de 2027 y sábados como festivo completo).
- Nuevo panel inferior «Tarifas brutas aplicadas» al pulsar sobre el resumen económico.

## v0.3.2 (2026-11-30)
- Limpieza visual en 360px: cuando HOY coincide con un día con puntos, se muestra solo la marca de puntos (`1p`, `1.5p`, `2p`) junto al borde grueso de hoy para evitar desbordes.

## v0.3.1 (2026-11-30)
- Celda del día de HOY destacada con borde grueso brillante (`3dp`) y etiqueta `HOY` siempre visible.
- Botón superior «Hoy» mejorado: vuelve al mes actual, hace scroll suave al calendario y resalta la celda de hoy con un rebote visual.

## v0.3.0 (2026-11-30)
- Nuevo bloque económico de «Pluses brutos estimados» en el resumen Mes / Año (festivos, sábados, domingos, tardes, noches y productividad por puntos).
- Prueba ficticia de puntos en Diciembre 2026 (sábados 1p, domingos/festivos 1.5p, 24/25/31 dic 2p) con animación de «respiración» en las celdas trabajadas.
- Toque interactivo en días con puntos para desmarcar/activar y recalcular al instante el total bruto (restando solo los puntos, respetando el resto de pluses).

## v0.2.7 (2026-11-30)
- Números de Sábados (`#FF9100`) y Domingos (`#FF1744`) más vivos, ligeramente más grandes (`12.5sp`) y con sombra de contraste sobre las celdas de color.

## v0.2.6 (2026-11-30)
- Números y cabecera de Domingos en rojo vivo y Sábados en naranja vivo (en negrita) para distinguirlos al instante.

## v0.2.5 (2026-11-30)
- Colores más vivos e intensos para Mañanas (azul claro) y Tardes (verde) en celdas, tarjeta Hero y KPIs.

## v0.2.4 (2026-11-30)
- Color de Descanso actualizado a blanco real luminoso con texto oscuro de alto contraste en celdas, tarjeta Hero y KPI.

## v0.2.3 (2026-11-29)
- Nuevos botones circulares cristal con chevrones vectoriales finos y efecto táctil (*ripple*) para cambiar de mes.

## v0.2.2 (2026-11-29)
- Nueva paleta de colores de turnos unificada en tarjeta Hero, cuadrícula, leyenda y KPIs:
  - Mañanas en azul claro, Tardes en verde, Noches en azul oscuro y Descanso en blanco.
- Puntos de la leyenda inferior coloreados con el tono real de cada turno.

## v0.2.1 (2026-11-29)
- Corrección de área segura (*edge-to-edge*): la cabecera ya respeta la barra de estado y el recorte de pantalla en Android 15/16.
- Cabecera en dos filas para móviles de 360px: título limpio en 1 línea y fila secundaria con selector de grupo y botón Hoy al 50%.
- Centrado real de los números de día (`1★`, `2★`...), letras de turno (`M`, `T`, `N`, `L`) y valores de las tarjetas KPI.
- Compactación de textos en tarjeta Hero, detalle diario, título del resumen y leyenda (`★ Festivo` inseparable en 1 sola línea).

## v0.2.0 (2026-11-29)
- Nueva tarjeta Hero superior «Tu turno de hoy» con color dinámico, racha actual y próximo cambio.
- Selector de grupo en panel inferior cristal con chips (2 Turnos y 3 Turnos).
- Gesto de deslizar izquierda/derecha para cambiar de mes y leyenda compacta.
- Resúmenes en tarjetas KPI con colores propios y pestaña rápida Mes / Año.

## v0.1.0 (2026-11-29)
- Primera versión nativa Android (APK) 100 % offline.
- 10 grupos de turnos: 2 Turnos (AN, BN, AP, BP) y 3 Turnos (AN, AP, BN, BP, CN, CP).
- Festivos nacionales, de Asturias y locales de Gijón (fijos, traslados y variables por Pascua).
- Resumen automático mensual y anual de Mañanas, Tardes, Noches, Sábados y Festivos/Domingos trabajados.

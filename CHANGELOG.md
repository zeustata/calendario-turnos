# CHANGELOG — CalendarioDeTurno Gijón

## v0.7.31 (build 122) — 2026-12-31
- **Activados los grupos `GA`, `GB`, `HA` y `HB` (régimen `5×2 / 4×3`) (`ShiftCalendarEngine`, `PayAndPointsEngine`, `RefuerzoCalculator`, `MainActivity`, `AnnualPdfExporter`):**
  - Turnos `M` (`07:00–15:00`) y `T` (`15:00–23:00`) en ciclo de 4 semanas cambiando cada 2 semanas (`GA`/`HA` empiezan `4–15 ene 2027` de Mañana; `GB`/`HB` de Tarde), lunes–jueves no festivos y viernes alternos (`H`: `8 ene`, `22 ene`, ..., `24 dic`; `G`: `15 ene`, `29 ene`, ..., `31 dic`).
  - Motor oficial de puntos 2027 para `5×2 / 4×3` (`1 p` verde, `1,5 p` azul, `2 p` amarillo) verificado contra los cuadrantes oficiales `G` y `H`.
  - Jornada extraordinaria `> 4 h` (`R`/`RE`) en `GA/GB/HA/HB` = **`2 puntos`** (confirmado sobre la hoja oficial; en `6×6` sigue en `1 punto`), hora por defecto de `PR` en `15:00` / `23:00` y leyenda de horarios adaptada en el Anuario PDF.
  - **Seguridad `v0.7.30` 100 % intacta** (`AccessControlManager`, `FLAG_SECURE`, `R8` y misma firma APK).

## v0.7.30 (build 121) — 2026-12-31
- **Control de acceso por dispositivo en el ojo (`👁`) vía Firebase Firestore (`AccessControlManager.java`, `MainActivity.java`):**
  - Sustituido el antiguo PIN fijo de 4 cifras por **solicitud con `alias + grupo`** vinculada a la huella SHA-256 del móvil (sin correo, DNI ni teléfono).
  - Conexión directa por **Firestore REST API** (cero dependencias externas, cero sobrepeso en el APK), caché offline de **30 días** para dispositivos aprobados y revocación/reseteo instantáneo desde el panel privado del administrador.
- **Bloqueo dinámico de capturas (`FLAG_SECURE`):** con el ojo **`👁`** abierto, Android bloquea capturas de pantalla, grabación y vista en apps recientes; con el ojo cerrado (o al salir en `onStop()`), las capturas del calendario vuelven a permitirse.
- **Ofuscación `R8` en compilación *release*** (`app/build.gradle` + `app/proguard-rules.pro`).

## v0.7.29 (build 120) — 2026-12-30
- **Ojo (`👁`) protege TODOS los importes en `€` y los puntos (`MainActivity.java`, `activity_main.xml`):**
  - Con el ojo cerrado (por defecto y al salir de la app en `onStop()`), quedan ocultos **todos los importes en `€`** (total, barra, filas, desgloses KPI, detalle del día y `Productividades aplicadas · Ver ▾`) **y todos los puntos/productividad** (`+1 / +1.5 / +2`, `Puntos ⓘ`, `Puntos del mes`, `Productividad Lineal/Variable`).
  - Al introducir el código de 4 cifras (hash SHA-256), se desbloquea todo en la sesión actual.

## v0.7.28 (build 119) — 2026-12-30
- **Pulido visual en 360 px (`MainActivity.java`, `activity_main.xml`):**
  - Acortada la etiqueta de la fila de puntos al desbloquear a **`Puntos del mes`** | **`XX,XX € (acum.)`** para que encaje siempre en una sola línea limpia.
  - Ajustado `tv_pay_total` (`20sp`) y padding del botón **`👁`** para dar holgura al título `PLUSES BRUTOS ESTIMADOS`.

## v0.7.27 (build 118) — 2026-12-30
- **Fila de puntos visibles al desbloquear en meses no trimestrales (`MainActivity.java`):**
  - Al introducir el código en el ojo **`👁`**, en los meses de 2027+ que no son de cobro trimestral (`Ene`, `Feb`, `Mar`, `May`, `Jun`, `Ago`, `Sep`, `Nov`, `Dic`) se añade ahora la fila **`Puntos del mes (cobro trim.)`** con su importe acumulado (sin duplicarlo en el total mensual, porque se liquida en `Abr / Jul / Oct / Ene`).

## v0.7.26 (build 117) — 2026-12-30
- **Ojo (`👁`) enfocado solo en Puntos y Productividad Variable (`MainActivity.java`):**
  - Festivos, domingos, sábados, tardes, noches, refuerzos, juicios y **`Productividad Lineal`** se muestran **siempre visibles** sin código (y **`Productividades aplicadas · Ver ▾`** abre directamente mostrando esos conceptos).
  - El botón **`👁`** con código de 4 cifras (SHA-256) oculta **exclusivamente los puntos y la `Productividad Variable`** (pastillas `+1 / +1.5 / +2` del calendario, contador y ventana **`Puntos ⓘ`**, fila/barra de `Productividad Variable`, puntos en detalle del día/refuerzos y bloque `PRODUCTIVIDAD POR PUNTOS`). Al salir de la app (`onStop()`) se vuelve a ocultar solo.

## v0.7.25 (build 116) — 2026-12-30
- **Changelog interno compacto (`MainActivity.java`):** la ventana de novedades muestra ahora únicamente las **4 versiones más recientes** (eliminado el muro de texto largo y referencias antiguas; el historial completo se mantiene en `CHANGELOG.md`).
- **Auto-bloqueo del ojo (`👁`) en segundo plano (`MainActivity.java` → `onStop()`):** al salir de la app o cambiar a otra aplicación, los importes en `€` se ocultan automáticamente.

## v0.7.24 (build 115) — 2026-12-30
- **Modo discreto con botón de ojo (`👁`) y código de desbloqueo (`activity_main.xml`, `MainActivity.java`):**
  - Los importes en `€` arrancan ocultos por defecto (`•••,•• €`) en el resumen económico, barra proporcional, desgloses KPI, detalle del día y `Productividades aplicadas`.
  - Pulsar el botón **`👁`** junto al total solicita el código numérico de 4 cifras (verificado por hash SHA-256) para mostrar los importes; al volver a pulsarlo o reiniciar la app se ocultan de nuevo.

## v0.7.23 (build 114) — 2026-12-30
- **Actualización obligatoria en `AppUpdateManager.java`:**
  - Cuando el móvil tiene conexión y GitHub confirma una versión nueva en `releases/latest`, la hoja de actualización se muestra sin botón *«Más tarde»* y no se puede cerrar (`setCancelable(false)` / `setCanceledOnTouchOutside(false)`): requiere pulsar **`Actualizar ahora`** (sin conexión, la app sigue funcionando con normalidad).
- **Selector de grupos (`MainActivity.java`):**
  - Actualizada la sección atenuada **`GRUPOS G / H (5×2 · 4×3) · PRÓXIMAMENTE`** mostrando los 4 subgrupos: **`GA`**, **`GB`**, **`HA`** y **`HB`**.

## v0.7.22 (build 113) — 2026-12-30
- **Aviso visible de herramienta no oficial (`activity_main.xml`, `MainActivity.java`):**
  - Añadido descargo discreto al pie de la pantalla principal y en el panel **`Ver más`**: *«App independiente y no oficial · Importes brutos orientativos (antes de IRPF). Prevalecen siempre la nómina y el cuadrante oficiales.»*

## v0.7.21 (build 112) — 2026-12-30
- **Limpieza completa de textos y franja policial (`AnnualPdfExporter.java`, `bottom_sheet_groups.xml`, `GijonHolidaysEngine.java`):**
  - Cabecera del anuario PDF actualizada a **`CALENDARIO DE TURNO · GIJÓN`** con subtítulo de *herramienta independiente*, franja tricolor limpia (`#DC2626` / `#FFFFFF` / `#0284C7`) a juego con el icono A3 en lugar del damero policial, archivo **`Anuario_Turnos_Gijon_...`** y asunto al compartir neutro.
  - Sustituidos los textos restantes de *«Policía Local»* en la leyenda del PDF (`San Miguel (29 sep)`), el selector de grupos (`Gijón · Ciclos de 24 y 36 días`) y `GijonHolidaysEngine.java`.

## v0.7.20 (build 111) — 2026-12-30
- **Nueva identidad visual inspirada en Gijón (sin escudos oficiales):**
  - Sustituido el escudo policial anterior por un icono 100 % propio (`Propuesta A3`: calendario blanco/rojo con **`GIJÓN`**, puntos de turno y silueta de la bahía de San Lorenzo, San Pedro y Santa Catalina sobre el Cantábrico).
  - Aplicado de forma unificada en el icono de la app (`ic_launcher.xml` / `ic_launcher_round.xml`), cabecera (`activity_main.xml`), widget `4×4` (`widget_month.xml`) y anuario PDF (`AnnualPdfExporter.java`).

## v0.7.19 (build 110) — 2026-12-30
- **Horas por defecto inteligentes en Refuerzos y Prolongación (`MainActivity.java`):**
  - En **`PR` (Prolongación):** inicio en la hora de salida del turno efectivo del día (`M`: `15:10`, `T`: `23:10`, `N`: `07:00`) y fin **`+4 horas`** (mínimo por convenio).
  - En **`R` / `RE` (Refuerzos):** inicio en **`23:00`** y fin en **`07:00`** (`+8 horas`).
- **Corrección de horario de Noche (`AnnualPdfExporter.java`):**
  - Actualizada la leyenda del anuario PDF a `N = Noche (23:00–07:00)` (antes `07:10`).

## v0.7.18 (build 109) — 2026-12-30
- **Refuerzos sumados al total mensual (`MainActivity.java`):**
  - Los importes de Refuerzos y Prolongaciones (2027+) se calculan ahora antes de `grandTotalGross` en `renderStats()` y se suman automáticamente al total de **Pluses brutos estimados (`tvPayTotal`)**.
  - Añadido el segmento rojo (`#DC2626`) de Refuerzos en la barra mensual `llPayBar` cuando hay importe positivo. Se mantiene la etiqueta `(en pruebas)` en la fila `Refuerzos (N) (en pruebas)`.

## v0.7.17 (build 108) — 2026-12-29
- **Puntos de Refuerzos y Prolongaciones integrados (`MainActivity.java`):**
  - Los puntos generados por Refuerzos (`> 4 h = 1,0 p`) y Prolongaciones (`31–60 min = 0,5 p`, `> 60 min = 1,0 p`) en 2027+ se suman ahora automáticamente al KPI **`Puntos ⓘ`**, al acumulado del trimestre y al cobro de **Productividad Variable** (Abr / Jul / Oct / Ene).
  - La ventana **`Puntos ⓘ`** desglosa por separado los puntos de *Cuadrante* y los de *Refuerzos / prolong.* cuando hay alguno registrado.

## v0.7.16 (build 107) — 2026-12-29
- **Nuevo Widget 4×4 estilo cristal transparente (`MonthWidgetProvider.java`, `widget_month.xml`, `bg_widget_root*.xml`, `bg_wcell_*.xml`):**
  - Borde exterior y separador tricolor luminoso (Blanco → Azul cielo → Dorado) con fondo cristal translúcido (~30 %) dinámico según el turno de HOY (`M`, `T`, `N`, `D`), pastillas de cristal y mini-escudo de Policía Local de Gijón en cabecera.
  - Relleno de la cuadrícula 6×7 con los días reales del mes anterior y siguiente en tono tenue (`bg_wcell_adjacent.xml`) para evitar esquinas vacías.
  - Celdas con degradado diagonal y borde fino cristal, más soporte en vivo para Refuerzos (`R`, `RE`, `PR`), Juicios (`JC`, `JH`) y Patrón 29-S dorado (`MainActivity.saveRefuerzos()` y `saveJuicios()` sincronizan con `.commit()` + `refreshAll`).

## v0.7.15 (build 106) — 2026-12-29
- **Refuerzos 2027+ — Turnicidad sin festividad (`RefuerzoCalculator.java`, `RefuerzoCalculatorTest.java`, `MainActivity.java`):**
  - Eliminada la variable de festividad (`51,19 €` / `25,59 €`) en refuerzos por ir ya incluida en el multiplicador `2×` (confirmado por Adrián).
  - Añadido el **Plus de tarde (`15:00–22:00`)**: `≥ 5 h = 16,63 €`, `1 h a < 5 h = 8,32 €`, `< 1 h = 4,16 €`, manteniéndose la nocturnidad (`22:00–07:00`) y aplicando una sola turnicidad (la mayor; en empate, la de más minutos) si el refuerzo cruza ambas franjas.

## v0.7.14 (build 105) — 2026-12-29
- **Corrección de bugs en Juicios y Refuerzos (`MainActivity.java`, `RefuerzoCalculator.java`, `RefuerzoCalculatorTest.java`):**
  - Eliminado el bucle que reabría el menú del día al marcar o desmarcar `JC` / `JH`.
  - Corregido el contador `missingTime` en `Refuerzos ⓘ` cuando hay refuerzos con y sin horario en el mismo mes.
  - Bloqueada la franja con `inicio == fin` (antes se convertía en 24 h; ahora devuelve inactivo `0 min` / `0 €` y muestra aviso en los relojes).
  - El detalle del día (`renderDayDetail`) ahora muestra el horario, duración, importe y puntos del refuerzo (o `⚠ Falta horario`), y editar `Inicio:` / `Fin:` refresca también la cuadrícula y el detalle.
- **Limpieza y sincronización (`activity_main.xml`, `MonthWidgetProvider.java`, `AnnualPdfExporter.java`, `LocalBackupManager.java`, `GijonHolidaysEngine.java`):**
  - Eliminado el bloque antiguo deshabilitado *"Refuerzos · Próximamente"* en el panel desplegable `Editar Turno`, sustituido por una nota discreta indicando mantener pulsado un día para Refuerzos o Juicios.
  - Refresco automático de `HOY` y Hero al volver de segundo plano tras medianoche, y pausa/reanudación de las animaciones del Hero (`heroAnimators`) en `onPause()` / `onResume()`.
  - Aplicado el límite mínimo de `2026` también al Widget `4×4` y al Anuario en pantalla; `.commit()` antes de `MonthWidgetProvider.refreshAll()` en cambios de turno, grupo y restauración de copia; contador `Noches` visible en 2T si `nights > 0` en Anuario y PDF; evitado traslado duplicado de `1 ene` / `25 dic` cuando caen en domingo.

## v0.7.13 (build 104) — 2026-12-29
- **Motor de Refuerzos 2027+ (en pruebas) (`RefuerzoCalculator.java`, `RefuerzoCalculatorTest.java`):** cálculo al minuto exacto (`17,17 €/h` base: `PR 1×`, `R` laborable `1,5×` / S-D-F `2×` con cruce de medianoche, `RE 2×`), protocolo de nocturnidad (`22:00–07:00`: `< 1 h = 8,32 €`, `1–5 h = 16,63 €`, `≥ 5 h = 33,27 €`) y festivo (`1–5 h = 25,59 €`, `≥ 5 h = 51,19 €`), y puntos (`PR`: `≤ 30 m = 0`, `31–60 m = 0,5`, `> 60 m = 1,0`; `R/RE`: `> 4 h = 1,0 p` en `6×6`).
- **Selector simplificado y flujo directo de relojes (`MainActivity.java`):** unificados `RN`/`RF` en un único botón **`R · Refuerzo (RN / RF auto)`** + **`RE`** y **`PR`** debajo; al elegir un refuerzo salta automáticamente el reloj de **Hora de inicio** y luego **Hora de fin**, guardando y volviendo directo a la pantalla principal (sin horario inventado por defecto).
- **4 desgloses KPI unificados con colores (`MainActivity.java`):** `Festivos ⓘ`, `Puntos ⓘ`, `Refuerzos ⓘ` (desglose detallado día por día) y `Juicios ⓘ` siguen ahora el mismo formato por bloques y colores que «Ver más». En el resumen inferior, `Refuerzos (N) (en pruebas)` muestra el importe limpio sin mezclar puntos.

## v0.7.12 (build 103) — 2026-12-29
- **Panel «Ver más» ordenado y con colores (`MainActivity.java`):** reestructurado en 4 bloques con cabecera y precios en negrita a color (**Turnos y festivos**, **Productividad por puntos**, **Refuerzos (2027)** y **Juicios fuera de turno**), con ajuste para que todas las filas queden en una sola línea en móvil.

## v0.7.11 (build 102) — 2026-12-28
- **Bloqueo de Juicios en turno de Mañana (`M`) (`MainActivity.java`):** cuando el turno efectivo es `M` y no hay ausencia (`V`, `AP`, `BL`, `B`, `L`), los botones `JC` y `JH` se deshabilitan y atenúan en `showDayEditBottomSheet()`. Si cambias manualmente un día a `M` o quitas una ausencia dejando el día en `M`, el juicio se borra automáticamente en `applyDayEditTool()`.
- **Scroll en menú de edición:** envuelto `showDayEditBottomSheet()` en un `ScrollView` para evitar recortes en pantallas pequeñas u horizontales.

## v0.7.10 (build 101) — 2026-12-28
- **Tarifas oficiales de Juicios (`MainActivity.java`):** activado el cálculo automático para **`JC`** (Juicio a cobrar: **`46,51 €`** en 2026 y **`48,84 €`** a partir de 2027) y **`JH`** (Juicio horas: **`+8 h`** de compensación).
- **Integración económica y desglose:** los importes de `JC` se suman al total bruto y a la barra del mes (`#0284C7`), se muestran por separado en el resumen inferior (`Juicios a cobrar` / `Juicios en horas`), en el detalle del día y en la ventana de **`Juicios ⓘ`** con nota de cobro al mes siguiente.

## v0.7.9 (build 100) — 2026-12-28
- **Fix del widget mensual `4×4` (`MonthWidgetProvider.java`, `MainActivity.java`):** las ausencias (`V`, `AP`, `BL`, `B`, `L`) ahora **sustituyen directamente la letra del turno (`wcell_shift`)** con su color y ocultan `wcell_abs` para no recortarse en celdas pequeñas. Además, `saveAbsences()` usa `.commit()` antes de llamar a `MonthWidgetProvider.refreshAll(this)` para garantizar la actualización inmediata.

## v0.7.8 (build 99) — 2026-12-28
- **Juicios fuera de turno (`MainActivity.java`):** nueva sección **`JUICIOS (FUERA DE TURNO)`** en el editor del día en azul **`#0284C7`**: **`JC · A cobrar`** y **`JH · Horas`**. Se muestran como pastilla compacta junto al turno base (`M`/`T`/`N`/`L`) y se respaldan automáticamente en `day_juicios_<grupo>`.
- **KPI `Juicios ⓘ` y resumen:** la fila de KPIs queda en **`Festivos ⓘ | Puntos ⓘ | Refuerzos ⓘ | Juicios ⓘ`** (desglose por tipo y días al pulsar) y el resumen inferior añade **`Juicios (N)` | `Próximamente`**.

## v0.7.7 (build 98) — 2026-12-28
- **Bloque KPI unificado también en 2026 (`MainActivity.java`):** `buildTriColorHolidayTile()` muestra siempre las 3 columnas **`Festivos ⓘ | Puntos ⓘ | Refuerzos ⓘ`**. En **2026**, la portada muestra el equivalente real (`sábados × 0,5 + domingos + festivos`) y al pulsar conserva el desglose y las tarifas de 2026.
- **Límite inferior en enero de 2026:** `MIN_MONTH = YearMonth.of(2026, 1)` bloquea retroceder antes de enero de 2026 (tanto botón `‹` como gesto *swipe*) y atenúa/deshabilita `‹` al llegar al límite.

## v0.7.6 (build 97) — 2026-12-28
- **Contador KPI `Refuerzos ⓘ` con desglose interactivo (`MainActivity.java`):** añadido junto a `Festivos ⓘ` y `Puntos ⓘ` (en `2026` como `Ref. ⓘ`) mostrando solo el total del mes en rojo `#F87171`; al pulsarlo abre `showRefuerzosBreakdownSheet()` con el desglose por tipo (`RN`, `RF`, `RE`, `PR`) y los días marcados.
- **Fila económica simplificada:** en el resumen inferior (`llPayRows`), la fila pasa a mostrar **`Refuerzos (N)`** | **`Próximamente`**.

## v0.7.5 (build 96) — 2026-12-28
- **Refuerzos activados (`MainActivity.java`):** ya puedes marcar los 4 tipos de refuerzo en el editor del día en rojo **`#DC2626`**: **`RN`** (Normal), **`RF`** (Festivo), **`RE`** (Especial Trascendencia) y **`PR`** (Prolongación), sin importes de momento.
- **Visualización limpia en calendario, detalle y resumen:** `RN`, `RF` y `RE` sustituyen la letra del turno con pastilla roja; **`PR`** convive junto a tu turno (`M`/`T`/`N`) con etiqueta roja pequeña. Se muestran en el detalle del día y en una nueva fila roja de conteo en el resumen del mes, y quedan respaldados automáticamente en la copia `.json` (`day_refuerzos_<grupo>`).

## v0.7.4 (build 95) — 2026-12-27
- **Guía rápida interactiva en el primer arranque (`OnboardingSpotlightOverlay.java`, `MainActivity.java`):** tour nativo 100 % offline en 5 pasos que ilumina tus botones reales (`2T · AN ▾`, cuadrante + `HOY` magenta, `Editar Turno`, `Anuario`, `Guardar copia`) con botón **`Saltar introducción`** y scroll automático, añadiendo solo `+7 KB` al APK.
- **Fila discreta de ayuda al pie (`activity_main.xml`, `MainActivity.java`):** debajo de `Guardar copia | Restaurar copia`, nuevos botones `50 % / 50 %` **`🧭 Guía rápida`** (repetir tour offline) y **`🎬 Videotutorial`** (abre el vídeo `720p` de 45 s alojado en `zeustata.github.io`, sin engordar el APK y actualizable sin recompilar).

## v0.7.3 (build 94) — 2026-12-26
- **Día `HOY` en Magenta Neón con suspiro luminoso (`MainActivity.java`, `bg_wcell_border_today.xml`):** el borde de `HOY` pasa de rojo a Magenta Neón (`#D946EF` ↔ `#F5D0FE`) con animación suave de respiración luminosa en la app (pausada en segundo plano para cero gasto de batería) y borde Magenta a juego en el widget, dejando el rojo 100 % reservado para futuros Refuerzos.
- **Copia de seguridad 100 % local extensible (`LocalBackupManager.java`, `activity_main.xml`, `MainActivity.java`, `file_paths.xml`):** nuevos botones discretos al pie (`📤 Guardar copia` | `📥 Restaurar copia`, 50 %/50 %) con formato `.json` versionado (`schemaVersion: 1`) que respalda el grupo activo y todas las claves `day_*` (ausencias, cambios de turno y preparado automáticamente para futuros refuerzos, prolongaciones y juicios), con guardado en el teléfono o envío por compartir y confirmación previa al restaurar.
- **Anuario interactivo en pantalla con ausencias (`MainActivity.java`):** el visor de 12 meses ahora pinta también `V`, `AP`, `BL`, `B` y `L` con sus colores, igual que el PDF exportado.

## v0.7.2 (build 93) — 2026-12-26
- **Hero sincronizado con cambios manuales de turno (`MainActivity.java`):** la tarjeta superior y el fondo dinámico ahora leen `getEffectiveShift(targetDate)` en lugar del cuadrante teórico base.
- **Widget mensual blindado (`MonthWidgetProvider.java`, `widget_month.xml`, `bg_widget_nav_btn.xml`, `AndroidManifest.xml`):**
  - Al volver al mes actual (o pulsar el título), se libera la clave fija de mes para que avance automáticamente al cambiar de mes natural.
  - Sombra nítida en el título y cabecera `L–D` + pastillas semitransparentes oscuras (`#660F172A`) en `‹`, `›` y grupo para garantizar lectura perfecta sobre fondos claros.
  - Refresco automático del widget al abrir la app (`onResume`) y ante cambios de fecha/hora/zona horaria.
- **Changelog interno al día (Ley 13) + armonía visual:** incorporadas `v0.7.0`, `v0.7.1` y `v0.7.2` en el modal de novedades (`CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.2"`), corregido el fondo dinámico de Baja Laboral (`BL`) a turquesa `#0D9488` y actualizados los textos de tarifas y puntos 2027.

## v0.7.1 (build 92) — 2026-12-26
- **Widget mensual con fondo transparente:** eliminado el fondo oscuro sólido de `bg_widget_root.xml` para que el calendario flote limpiamente sobre el fondo de pantalla del móvil.

## v0.7.0 (build 91) — 2026-12-26
- **Widget mensual local (`4×4`, redimensionable):** mes completo `L–D` en el escritorio sin tocar la interfaz de la app. Incluye botones `‹` y `›` para cambiar de mes, toque en el título para volver a hoy, toque en la cuadrícula para abrir la app, sin productividades/puntos, y sincronizado en vivo con el grupo activo, cambios manuales de turno y ausencias (`V`, `AP`, `BL`, `B`, `L`).

## v0.6.11 (build 90) — 2026-12-26
- **Vibración táctil real (`VIBRATE`):** añadido el permiso en `AndroidManifest.xml` y mejorados `hapticTick` (`18 ms`), `hapticTap` (`28 ms`) y `hapticConfirm` (doble pulso `22 / 32 ms`) usando `Vibrator` / `VibrationEffect` con fallback a `performHapticFeedback`.
- **Detección OTA en caliente:** tocar `tv_version` lanza ahora una comprobación silenciosa en GitHub aunque no estuviera marcada como pendiente, y `RESUME_UPDATE_CHECK_INTERVAL_MS` baja de 5 min a 2 min.

## v0.6.10 (build 89) — 2026-12-26
- El grupo de turno activo se muestra ahora directamente en el botón selector superior (`3T · AN ▾`, `2T · BN ▾`, etc.) en blanco limpio para verlo al instante, y la cabecera `tv_version` queda despejada (`v0.6.10 · Fase Beta · Gijón`).

## v0.6.9 (build 88) — 2026-12-26
- Afinado el parpadeo provisional 2027 según turno efectivo (incluidas las peculiaridades de turno de noche en 3T): dejan de parpadear los días con puntuación fija garantizada (`7–8 ago` M/T, `14–16 ago` M/T, noches `6` y `13 ago`, `30 oct–1 nov` y `4–6 dic` M/T) y se incorporan el puente del Pilar (`9–12 oct` + noche `8 oct`) y las noches límite (`8` y `16 ago` N, `6 dic` N, `26 dic` N).

## v0.6.8 (build 87) — 2026-12-26
- Avisos provisionales 2027 diferenciados en línea propia debajo de los puntos y en color amarillo ámbar (`#FACC15`) en negrita: **`⚠ Pendiente de BOPA`** para los tramos dependientes del calendario escolar 2027–2028 (`1–12 sep`, `30 oct–1 nov`, `4–8 dic`, `27–30 dic`) y **`⚠ Pendiente de programa`** para Semana Grande (`6–16 ago`).

## v0.6.7 (build 86) — 2026-12-25
- **Puntos oficiales 2027 para los 10 grupos (2T y 3T completos):** Generados e integrados con el motor del Punto 3.1 (verificado 1.095/1.095 contra `AN_2T`, `CN_3T` y `AP_3T`) para **`AN`, `BN`, `AP`, `BP` (2 Turnos)** y **`AN`, `AP`, `BN`, `BP`, `CN`, `CP` (3 Turnos)**.
- **Corrección `AP_3TURNOS · 2027`:** Domingo `29 ago` (turno Noche) corregido de `0` a **`1,0` punto** por la regla del domingo inmediatamente anterior a semana completa no lectiva (`30 ago – 3 sep`).
- **Cambios de turno manuales:** El cálculo de puntos ahora tiene en cuenta el turno real trabajado (`effectiveShift`) si el agente realiza un cambio de turno.

## v0.6.6 (build 85) — 2026-12-25
- **Puntos provisionales 2027 (Semana Grande y curso escolar 27/28):** En los tramos pendientes de confirmación oficial (`6–16 ago`, `1–12 sep`, `30 oct–1 nov`, `4–8 dic` y `27–30 dic`), la pastilla amarilla de puntos late pasando de amarillo a transparente y el detalle inferior indica **«Por determinar»**.

## v0.6.5 (build 84) — 2026-12-22
- Añadido el apartado **`GRUPOS G / H (M/T) · PRÓXIMAMENTE`** (`Grupo G` y `Grupo H`, desactivados y atenuados) en el selector de turnos (`Turno ▾`).

## v0.6.4 (build 83) — 2026-12-22
- Añadido `ScrollView` a `bottom_sheet_rates.xml` para que el Changelog y el botón de buscar actualizaciones sean siempre accesibles y desplazables en cualquier pantalla.

## v0.6.3 (build 82) — 2026-12-22
- Si hay actualización disponible (`● Actualización disponible`), tocar la línea de versión lanza la actualización directamente en lugar del changelog.

## v0.6.2 (build 81) — 2026-12-22
- **Corrección `AP_3TURNOS · 2027`:** `25 dic` (Navidad tarde) pasa de `2,0` a **`1,5 puntos`** (azul).

## v0.6.1 (build 80) — 2026-12-22
- **Corrección `AP_3TURNOS · 2027`:** Sábado `9 ene` y domingo `10 ene` pasan de `1,0` a **`1,5 puntos`** (fin de semana en periodo no lectivo, antes del inicio escolar del lunes 11).
- **Changelog integrado en la app:** Modal de novedades automático al actualizar (con retardo de cortesía de `800 ms`) y accesible en cualquier momento tocando la línea de versión. Incluye acceso directo para buscar actualizaciones.

## v0.6.0 (build 79) — 2026-12-22
- Cargados los 12 meses de puntos oficiales **2027** para **`Grupo AP (3T)`**.
- Añadida etiqueta **`Fase Beta`** en la cabecera (`vX.Y.Z · Fase Beta · Gijón · Grupo`).

## v0.5.9 (build 78) — 2026-12-22
- Cargados los 12 meses de puntos oficiales **2027** para **`Grupo CN (3T)`**.
- Horarios reales en la leyenda del anuario PDF (`M: 06:50–15:10`, `T: 14:50–23:10`, `N: 23:00–07:10`).

## v0.5.8 (build 77) — 2026-12-22
- Añadidas etiquetas cortas debajo de cada sigla en **Marcar Ausencia** (`V · Vacac.`, `AP · A. Propio`, `BL · B. Laboral`, `B · B. No Lab.`, `L · Licencia`).

## v0.5.7 (build 76) — 2026-12-22
- Cargados los 12 meses de puntos oficiales **2027** para **`Grupo AN (2T)`** con pastillas `+1`, `+1.5`, `+2`.
- Estrella de festivo colocada en la misma fila superior que el número (`6★`, `25★★`) para que quepan los puntos.
- Añadidas las reglas de *Prolongación* y *Jornada extra* al bloque de reglas de puntos.

## v0.5.6 (build 75) — 2026-12-22
- Blindaje de ciberseguridad (`allowBackup="false"`, `usesCleartextTraffic="false"` y lista blanca HTTPS en `AppUpdateManager`).

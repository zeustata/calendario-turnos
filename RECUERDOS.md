# MEMORIA Y RECUERDOS DEL PROYECTO (CALENDARIO DE TURNOS)

## 📌 Pendiente para Otra Sesión — Régimen `5×2` (Jefes, Oficinas y Notificadores) — 2026-12-31
- **Estado:** Anotado para implementar otro día (sin empezar aún).
- **Perfiles incluidos:**
  - **Jefes y Oficinas:** solo **Mañana (`M`)**.
  - **Notificadores:** **Mañana (`M`) y Tarde (`T`)**.
- **Referencia de puntos ya guardada** (`captura_20261230_142512.jpg`):
  - **Verde (`1 p`):** viernes (todos) y días laborables de periodos no lectivos.
  - **Amarillo (`2 p`):** Cabalgata de Reyes, Desfile de Carnaval, Semana Grande y jornadas extraordinarias `> 4 h` (`2 p`).
- **Confirmación cerrada de `v0.7.31`:** Lendo confirmó el `2026-12-31` que `GA / GB / HA / HB` (`5×2 / 4×3`) cuadran correctamente.

## ⭐ v0.7.31 (build 122) — Activados Grupos `GA`, `GB`, `HA` y `HB` (`5×2 / 4×3`) — 2026-12-31
- **Seguridad 100 % intacta:** cero modificaciones en `AccessControlManager.java`, `FLAG_SECURE`, reglas de Firestore, `panel_admin/`, `R8` ni firma APK (`SHA-256: 9d999d...`).
- **`ShiftCalendarEngine.java`:** añadidos `GA_5243`, `GB_5243`, `HA_5243`, `HB_5243` (`isFiveTwoFourThree = true`, ancla lunes `2027-01-04`). Lunes–jueves no festivos (respetando San Miguel `29 sep`, Nochebuena `24 dic` para `H` y Nochevieja `31 dic` para `G`), sábados/domingos/festivos libres, viernes alternos (`H` semanas pares `8 ene`, `22 ene`, ...; `G` impares `15 ene`, `29 ene`, ...). Alternancia `M`/`T` cada 2 semanas (Opción 1: `4–15 ene` `GA/HA = M`, `GB/HB = T`; `18–29 ene` invertido; hacia atrás `31 dic 2026` confirma `GB = M`).
- **`PayAndPointsEngine.java` (`getPointsForDate5243`):** motor oficial 2027 verificado fecha a fecha contra `GRUPO G · 2027` y `GRUPO H · 2027` (`2,0 p`: `5 ene`, `8 feb`, `28 jun`, `11 oct`, `7 dic`, `9–13 ago`, `24/31 dic` y viernes `24 jun–7 sep`; `1,5 p`: viernes lectivos incl. `8 ene` y `22–24 mar`; `1,0 p`: L–J de `4–7 ene`, `24 jun–7 sep`, `22–30 dic`).
- **`RefuerzoCalculator.java` + `MainActivity.java` + `AnnualPdfExporter.java`:** `R`/`RE` `> 4 h` = **`2,0 p`** en `5×2/4×3` (`1,0 p` en `6×6`), `PR` con salida `15:00` (`M`) / `23:00` (`T`), selector de grupos activado (`GRUPOS G / H (5×2 · 4×3)`) y horarios `07:00–15:00` / `15:00–23:00` en el Anuario PDF.
- **Versión:** `app/build.gradle` (`versionCode 122`, `versionName "0.7.31"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.31"`, `CHANGELOG.md`.

## ⭐ v0.7.30 (build 121) — Control de Acceso Remoto (Firebase) en el Ojo (`👁`) + `FLAG_SECURE` Dinámico + `R8` — 2026-12-31
- **Proyecto Firebase (`calendario-turnos-gijon`, plan gratuito Spark `0 $/mes`):**
  - Firestore **`(default)`** en **`eur3`** (Modo de producción) con reglas publicadas y verificadas (`isAdmin()` exclusivo para `zeustata@gmail.com` verificado; en `solicitudes/{deviceId}`: `allow list: if isAdmin()`, `allow get: if true`, `allow create` solo `estado == 'pendiente'` con `alias`/`grupo`/`createdAt == request.time`, y `allow update, delete: if isAdmin()`).
  - Authentication con **Google** habilitado (`zeustata@gmail.com`). App Web **`Panel Admin Turnos`** y App Android **`com.zeustata.calendarioturnos`** registradas (`google-services.json` descargado en local).
- **Mini-panel privado de administración (`panel_admin/index.html`):**
  - Publicado gratis en **Firebase Hosting**: **`https://calendario-turnos-gijon.web.app`** (con `firebase.json` + `.firebaserc` y cabeceras `noindex, nofollow`, `nosniff`, `DENY`).
  - Panel web responsive (`360 px`) con login Google exclusivo de `zeustata@gmail.com`, escucha en tiempo real, contadores (`Pendientes`/`Activos`/`Bloqueados`), pestañas, buscador y botones **`✓ Aprobar`**, **`✕ Rechazar` / `🚫 Bloquear`** y **`↻ Resetear`**.
- **App Android (`AccessControlManager.java` + `MainActivity.java`):**
  - Eliminado el antiguo PIN compartido (`MONEY_PIN_SHA256`).
  - Integración ligera vía **Firestore REST API** (`HttpURLConnection`, 0 librerías nuevas, 0 sobrepeso APK) con huella SHA-256 del `ANDROID_ID` (32 hex), caché offline de **30 días** y revocación/reseteo remoto instantáneo.
  - **`FLAG_SECURE` dinámico** en `updateMoneyEyeIcon()`: se activa únicamente mientras `moneyUnlocked == true` y se limpia al cerrar el ojo o en `onStop()`.
  - Verificado extremo a extremo en **tablet real** (solicitud → aprobación en `panel_admin` → desbloqueo → bloqueo de capturas OK).
- **Endurecimiento *release* (`R8`):** activado `minifyEnabled true` + `shrinkResources true` en `app/build.gradle` con `app/proguard-rules.pro`.
- **Infografía compartible:** `infografia_proteccion_euros_puntos.html` / `.png` (vertical, sin datos privados, enviada a Telegram).
- **Versión:** `app/build.gradle` (`versionCode 121`, `versionName "0.7.30"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.30"`, `CHANGELOG.md`.

## ⭐ v0.7.29 (build 120) — Ojo (`👁`) Protege TODOS los Euros y Puntos (Opción A) — 2026-12-30
- **`MainActivity.java` + `activity_main.xml`:**
  - `fmtMoney(double)` y `fmtPointMoney(double)` devuelven `"•••,•• €"` cuando `!moneyUnlocked`.
  - Con el ojo **`👁`** cerrado (por defecto y auto-bloqueado en `onStop()`): se ocultan **todos los `€`**, la barra `llPayBar`, `Productividades aplicadas · Ver ▾` (pide PIN), las pastillas **`+1 / +1.5 / +2`**, **`Puntos ⓘ`** (`•••` + pide PIN), `Puntos del mes` y los puntos en detalle/refuerzos. Con el código SHA-256 se muestra todo completo.
- **Versión:** `app/build.gradle` (`versionCode 120`, `versionName "0.7.29"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.29"`, `CHANGELOG.md`.

## ⭐ v0.7.28 (build 119) — Pulido Visual 360 px en Fila «Puntos del mes» y Cabecera de Pluses — 2026-12-30
- **`MainActivity.java`:** fila al desbloquear acortada a **`Puntos del mes`** | **`XX,XX € (acum.)`** (antes `Puntos del mes (cobro trim.)`, que saltaba a 2 líneas en 360 px).
- **`activity_main.xml`:** `tv_pay_total` de `22sp` a `20sp` y padding/tamaño del botón `btn_toggle_money_eye` compactado para evitar saltos innecesarios en `PLUSES BRUTOS ESTIMADOS`.
- **Versión:** `app/build.gradle` (`versionCode 119`, `versionName "0.7.28"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.28"`, `CHANGELOG.md`.

## ⭐ v0.7.27 (build 118) — Fila «Puntos del mes (cobro trim.)» al Desbloquear el Ojo — 2026-12-30
- **`MainActivity.java` (`renderStats()`):** en meses 2027+ sin cobro trimestral (`!pay.isPayoutMonth`), cuando `moneyUnlocked == true` y `pay.activePoints > 0`, se añade en `llPayRows` la fila **`Puntos del mes (cobro trim.)`** | `fmtPointMoney(pay.pointsAmount) + " (acum.)"` en `#FDE047` (sin sumarla al total del mes `tvPayTotal` para no duplicar con `Abr/Jul/Oct/Ene`).
- **Versión:** `app/build.gradle` (`versionCode 118`, `versionName "0.7.27"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.27"`, `CHANGELOG.md`.

## ⭐ v0.7.26 (build 117) — Ojo (`👁`) Exclusivo para Puntos y Productividad Variable — 2026-12-30
- **Decisión de Lendo / Adrián (Opción B):** todos los conceptos ordinarios (festivos, domingos, sábados, tardes, noches, refuerzos, juicios y **`Productividad Lineal`**) se ven **sin código**.
- **`MainActivity.java`:**
  - `fmtMoney(double)` muestra siempre `PayAndPointsEngine.formatEuros(amount)`; `fmtPointMoney(double)` oculta euros de puntos/`Productividad Variable` cuando `!moneyUnlocked`.
  - Tras el ojo **`👁`** (mismo hash SHA-256 + auto-bloqueo en `onStop()`) quedan ocultos únicamente: pastillas **`+1 / +1.5 / +2`** del calendario, contador **`Puntos ⓘ`** (`•••`) y su desglose, **`Productividad Variable`** (restada del total y barra visible mientras esté bloqueado), bloque `PRODUCTIVIDAD POR PUNTOS` en `showRatesBottomSheet()`, línea de puntos en `renderDayDetail()` / `showFestivesBreakdownSheet()` y puntos de refuerzos en `renderDayDetail()`.
  - Al bloquear/desbloquear se refresca también `renderCalendarGrid()`.
- **Versión:** `app/build.gradle` (`versionCode 117`, `versionName "0.7.26"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.26"`, `CHANGELOG.md`.

## ⭐ v0.7.25 (build 116) — Changelog Interno Compacto + Auto-bloqueo del Ojo en `onStop()` — 2026-12-30
- **`MainActivity.java`:**
  - `showChangelogBottomSheet()` recortado a las **últimas 4 versiones** (`v0.7.25` → `v0.7.22`) para lectura ágil en móvil (y eliminada la mención antigua a *mini-escudo* que quedaba en `v0.7.16`). El historial completo sigue en `CHANGELOG.md`.
  - Añadido `onStop()` para bloquear automáticamente `moneyUnlocked = false` al pasar la app a segundo plano.
- **Versión:** `app/build.gradle` (`versionCode 116`, `versionName "0.7.25"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.25"`, `CHANGELOG.md`.

## ⭐ v0.7.24 (build 115) — Modo Discreto de Euros con Botón de Ojo (`👁`) y Código SHA-256 — 2026-12-30
- **`activity_main.xml` (`btn_toggle_money_eye`) + `MainActivity.java`:**
  - Los importes en `€` arrancan ocultos por defecto (`moneyUnlocked = false` en memoria; se vuelve a bloquear al reiniciar la app), mostrándose como `•••,•• €` en `tvPayTotal`, `llPayRows`, `renderDayDetail()`, `showPointsBreakdownSheet()`, `showRefuerzosBreakdownSheet()`, `showJuiciosBreakdownSheet()` y ocultando `llPayBar` mientras esté bloqueado.
  - Al pulsar **`👁`** o **`Productividades aplicadas · Ver ▾`** bloqueado, se solicita el código numérico de 4 cifras validado contra su hash **SHA-256** (`MONEY_PIN_SHA256`, sin texto plano en el código). Al volver a pulsar el ojo abierto se bloquea de nuevo.
- **Versión:** `app/build.gradle` (`versionCode 115`, `versionName "0.7.24"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.24"`, `CHANGELOG.md`.

## ⭐ v0.7.23 (build 114) — Actualización Obligatoria + Subgrupos `GA/GB/HA/HB` en «Próximamente» — 2026-12-30
- **`AppUpdateManager.java`:** Si hay conexión y GitHub `releases/latest` confirma una versión superior, el aviso de actualización es obligatorio (`btnLater` oculto, `setCancelable(false)`, `setCanceledOnTouchOutside(false)`, ignora el enfriamiento de 24 h y no se cierra al abrir el instalador). Sin conexión, la app sigue abriendo normal. *(Aplica a partir de `v0.7.23`; versiones anteriores ya instaladas no se pueden bloquear en remoto).*
- **`MainActivity.java`:** Sección atenuada actualizada a **`GRUPOS G / H (5×2 · 4×3) · PRÓXIMAMENTE`** con **`GA`**, **`GB`**, **`HA`** y **`HB`**.
- **Versión:** `app/build.gradle` (`versionCode 114`, `versionName "0.7.23"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.23"`, `CHANGELOG.md`.

## ⭐ v0.7.22 (build 113) — Aviso Visible «App Independiente y No Oficial» — 2026-12-30
- **`activity_main.xml` (`tv_unofficial_disclaimer`) + `MainActivity.java` (`showRatesBottomSheet()`):**
  - Añadido el aviso *«App independiente y no oficial · Importes brutos orientativos (antes de IRPF). Prevalecen siempre la nómina y el cuadrante oficiales.»* tanto en el pie de la pantalla principal como al pie de **`Ver más`** (Ley 15/16).
- **Versión:** `app/build.gradle` (`versionCode 113`, `versionName "0.7.22"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.22"`, `CHANGELOG.md`.

## ⭐ v0.7.21 (build 112) — Limpieza Completa de Textos y Damero Policial en PDF y UI — 2026-12-30
- **`AnnualPdfExporter.java`:** Cabecera actualizada a **`CALENDARIO DE TURNO · GIJÓN`**, subtítulo *«Herramienta independiente · Cuadrante anual orientativo para imprimir»*, sustituido el damero policial por una franja tricolor (`#DC2626` / `#FFFFFF` / `#0284C7`) a juego con el icono A3, leyenda `San Miguel (29 sep)` y `29-S / Festivos`, archivo `Anuario_Turnos_Gijon_...` y asunto al compartir neutro.
- **`bottom_sheet_groups.xml`:** Subtítulo actualizado a `Gijón · Ciclos de 24 y 36 días`.
- **`GijonHolidaysEngine.java`:** `isPatronDay` devuelve `San Miguel (29 sep)`.
- **Versión:** `app/build.gradle` (`versionCode 112`, `versionName "0.7.21"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.21"`, `CHANGELOG.md`.

## ⭐ v0.7.20 (build 111) — Nueva Identidad Visual Propia de Gijón (Sin Escudos Oficiales) — 2026-12-30
- **Motivo (blindaje legal / Ley 15):** eliminado el uso del escudo de la Policía Local de toda la interfaz, widget, launcher y PDF, evitando cualquier presunción de suplantación de organismo público o difusión malintencionada del APK. Tampoco se utiliza el escudo oficial del Ayuntamiento de Gijón.
- **Nuevo icono 100 % propio (`Propuesta A3`):** calendario blanco/rojo con **`GIJÓN`**, cuadrícula de puntos de turno y silueta costera de la bahía de San Lorenzo, Santa Catalina y San Pedro al amanecer sobre el Cantábrico.
- **Archivos actualizados:** nuevos PNGs `ic_launcher_calendario_gijon.png` y `icono_calendario_gijon.png` en `drawable-nodpi/`; referencias actualizadas en `ic_launcher.xml`, `ic_launcher_round.xml`, `activity_main.xml`, `widget_month.xml` y `AnnualPdfExporter.java` (`drawAppIcon`).
- **Versión:** `app/build.gradle` (`versionCode 111`, `versionName "0.7.20"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.20"`, `CHANGELOG.md`.

## 📋 Especificación Guardada (sin implementar aún) — Grupos G y H (`5×2 / 4×3`) y `5×2` — 2026-12-30
*Objetivo: preparar en cuanto Adrián confirme los 2 datos pendientes (sin prisa, pero sin pausa).*
- **Imágenes recibidas en `Buzon_Telegram` (2026-12-30):**
  - `captura_20261230_142436.jpg`: **Grupo G · 2027**
  - `captura_20261230_142454.jpg`: **Grupo H · 2027**
  - `captura_20261230_142512.jpg`: **Hoja oficial del algoritmo (`5×2-4×3` y `5×2`)**
- **Horarios exactos (confirmados por Lendo, 2026-12-30) — para Anuario PDF y `PR` (Prolongación):**
  - Solo tienen **Mañana (`M`)** y **Tarde (`T`)** (sin Noches).
  - **Mañana (`M`):** **`07:00 – 15:00`** (salida `PR`: `15:00`, fin por defecto `+4 h`: `19:00`).
  - **Tarde (`T`):** **`15:00 – 23:00`** (salida `PR`: `23:00`, fin por defecto `+4 h`: `03:00`).
- **Ciclo `5×2 / 4×3` (Grupos G y H):**
  - **Lunes a jueves no festivos:** trabajan ambos (`G` y `H`).
  - **Sábados, domingos y festivos:** libran ambos (no están a turno, no trabajan festivos).
  - **Viernes alternos (ciclo de 14 días, ancla `2027-01-08`):**
    - **Grupo H:** trabaja viernes `8 ene 2027`, `22 ene`, `5 feb`, `19 feb`, ... (`floor(daysBetween(2027-01-08, date) / 7) % 2 == 0`).
    - **Grupo G:** trabaja viernes `15 ene 2027`, `29 ene`, `12 feb`, `26 feb`, ... (`% 2 == 1`).
  - **Nochebuena (`24 dic 2027`, viernes):** en el cuadrante la trabaja **H** (amarillo **`2 p`**, `M/T` sobre rojo).
  - **Nochevieja (`31 dic 2027`, viernes):** en el cuadrante la trabaja **G** (amarillo **`2 p`**, `M/T` sobre rojo).
- **Algoritmo oficial de puntos (`captura_20261230_142512.jpg`):**
  - **Régimen `5×2 - 4×3` (Grupos G y H):**
    - **Verde (`1 p` · mayor actividad):** Días laborables de periodos no lectivos, excepto viernes.
    - **Azul (`1,5 p` · gran actividad):** Viernes (excepto periodos no lectivos) y días laborales de la Semana Santa (`22–24 mar` en 2027).
    - **Amarillo (`2 p` · extraordinaria actividad):** Viernes de periodos no lectivos; Cabalgata de Reyes (`5 ene`), Desfile de Carnaval (`8 feb`) y puentes festivos (`11 oct`, `7 dic`); Semana Grande (`9–13 ago`), Nochebuena (`24 dic`, H) y Nochevieja (`31 dic`, G); **jornadas extraordinarias superiores a 4 horas (`2 p`)**.
  - **Régimen `5×2` (para cuando toque):**
    - **Verde (`1 p`):** Viernes (todos) y días laborables de periodos no lectivos.
    - **Amarillo (`2 p`):** Cabalgata de Reyes y Desfile de Carnaval; Semana Grande; **jornadas extraordinarias superiores a 4 horas (`2 p`)**.
- **Subdivisión oficial en 4 subgrupos (confirmada por Lendo, 2026-12-30):**
  - **Grupo `G`:** **`GA`** y **`GB`** (mismos días laborables que `G`, alternando viernes desde `15 ene 2027`).
  - **Grupo `H`:** **`HA`** y **`HB`** (mismos días laborables que `H`, alternando viernes desde `8 ene 2027`).
- **Pendiente de confirmar con Adrián antes de programar:**
  1. **Reparto de `M` / `T`:** cómo se reparten o alternan `Mañana` (`07:00–15:00`) y `Tarde` (`15:00–23:00`) entre `GA`/`GB` y `HA`/`HB`.
  2. **Errata al pie de las imágenes `G` / `H`:** el pie dice *"Jornada extra de + de 4 horas = 1 punto"* (heredado de la plantilla `6×6`), mientras que la **hoja oficial** y Adrián indican **`2 puntos`** (amarillo) para `5×2-4×3` y `5×2`. *(Nota técnica: en `RefuerzoCalculator.java`, `PR` sigue igual `0 / 0,5 / 1,0 p` en todos los regímenes; en `R`/`RE` `> 4 h` habrá que parametrizar `1 p` para `6×6` y `2 p` para `5×2-4×3` / `5×2`).*

## ⭐ v0.7.19 (build 110) — Hora por Defecto en Prolongación (`PR`) + Horario Noche `23:00–07:00` — 2026-12-30
- **Corrección oficial de horario (Lendo, 2026-12-30):** el turno de Noche (`N`) es **`23:00 – 07:00`** (no `07:10`). Actualizados `AnnualPdfExporter.java` y la referencia en `RECUERDOS.md`.
- **`MainActivity.java`:** Añadidos `getDefaultRefuerzoStart(date, code)` y `getDefaultRefuerzoDurationHours(code)`:
  - En **`PR` (Prolongación)**, el reloj de inicio arranca en la hora de salida real del turno efectivo (`M`: `15:10`, `T`: `23:10`, `N`: `07:00`; fallback `23:00`) y el reloj de fin propone **`+4 h`** por defecto (mínimo por convenio; los mandos no pueden sacar solo 2 h).
  - En **`R` y `RE`**, el reloj arranca por defecto en **`23:00`** y termina en **`07:00`** (`+8 h`).
- **Versión:** `app/build.gradle` (`versionCode 110`, `versionName "0.7.19"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.19"`, `CHANGELOG.md`.

## ⭐ v0.7.18 (build 109) — Euros de Refuerzos Sumados a «Pluses brutos estimados» — 2026-12-30
- **Confirmación de Adrián (2026-12-30):** el cálculo de refuerzos está bien; lo único que faltaba era sumarlo al total de **Pluses brutos estimados**.
- **`MainActivity.java` (`renderStats()`):**
  - Movido el cálculo de `totalRef`, `refEuros`, `refWithTime` y `refMissingTime` antes de `grandTotalGross`.
  - `grandTotalGross = pay.totalGross + juiciosAmount + refEuros` (solo 2027+, donde `RefuerzoCalculator` está activo).
  - Añadido segmento rojo (`#DC2626`) en `llPayBar` cuando `refEuros > 0`.
  - Mantenida la etiqueta **`(en pruebas)`** en `Refuerzos (N) (en pruebas)` por indicación de Lendo.
- **Versión:** `app/build.gradle` (`versionCode 109`, `versionName "0.7.18"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.18"`, `CHANGELOG.md`.

## ⭐ v0.7.17 (build 108) — Puntos de Refuerzos y Prolongaciones Conectados a `Puntos ⓘ` y Trimestre — 2026-12-29
- **`MainActivity.java`:**
  - Añadido `sumRefuerzoPointsRange(start, end)` para sumar los puntos activos (`RefuerzoCalculator`) de refuerzos (`> 4 h = 1,0 p`) y prolongaciones (`31–60 min = 0,5 p`, `> 60 min = 1,0 p`) en 2027+.
  - Integrados en `renderStats()` dentro de `pay.activePoints`, `pay.pointsAmount`, `pay.quarterAccumulatedPoints`/`Amount` y `pay.payoutPoints`/`Amount`/`totalGross` en meses de cobro (Abr/Jul/Oct/Ene).
  - En `showPointsBreakdownSheet()`, desglosados en líneas propias `Cuadrante` vs. `Refuerzos / prolong.` cuando `monthRefPts > 0`.
  - Actualizado `app/build.gradle` (`versionCode 108`, `versionName "0.7.17"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.17"` y `CHANGELOG.md`.
- **Estado y pendientes al cierre de sesión (2026-12-29 · `v0.7.17`):**
  - **Resuelto hoy:** bugs técnicos (`v0.7.14`), turnicidad Noche/Tarde sin festividad en refuerzos (`v0.7.15`), widget `4×4` cristal transparente tricolor + relleno `6×7` (`v0.7.16`) y suma de puntos de refuerzos/prolongaciones en `Puntos ⓘ` y trimestre (`v0.7.17`).
  - **Pendiente de confirmación/decisión:** (1) feedback de Zapico y Adrián sobre euros de Prolongación (`PR`) y activar suma de euros de refuerzos al total mensual (`tvPayTotal`); (2) reglas de compatibilidad (`PR` en Descanso/Ausencia y `R`/`RE` con Ausencias o turno ordinario).

## ⭐ v0.7.16 (build 107) — Widget 4×4 Cristal Transparente Tricolor + Relleno 6×7 + Refuerzos/Juicios — 2026-12-29
- **Estética hermana de MeteoAstur Lode (`widget_month.xml`, `bg_widget_root*.xml`, `bg_widget_divider_tricolor.xml`, `bg_widget_nav_btn.xml`):**
  - Borde exterior tricolor luminoso (`1,5 dp`: Blanco → `#38BDF8` → `#FACC15`), separador tricolor (`1 dp`), fondo cristal translúcido (~30 %) teñido dinámicamente según el turno efectivo de `HOY` (`M`/`T`/`N`/`D`), mini-escudo de Policía Local de Gijón en cabecera y pastillas cristal.
- **Cuadrícula 6×7 completa y celdas mejoradas (`MonthWidgetProvider.java`, `bg_wcell_*.xml`, `MainActivity.java`):**
  - Las casillas antes del día 1 y después del fin de mes muestran los días reales del mes anterior y siguiente con su turno en tono tenue (`bg_wcell_adjacent.xml`).
  - Celdas con degradado diagonal + borde fino cristal, soporte para **Refuerzos (`R`, `RE`, `PR`)**, **Juicios (`JC`, `JH`)** y **Patrón 29-S dorado (`bg_wcell_patron.xml`)**, sincronizados al instante desde `saveRefuerzos()` y `saveJuicios()` con `.commit()` + `MonthWidgetProvider.refreshAll()`.
- **Nota de investigación — Feedback Rubén Zapico (2026-12-29, sin tocar aún):**
  - Zapico señaló: *"Creo q hace mal el cálculo d horas extras o prolongación. Y debería añadirte un punto más en ambos casos."*
  - Causas identificadas: (1) probó antes de `v0.7.15` (cuando aún sumaba festivo encima del `2×`), (2) los puntos de `RefuerzoCalculator` (`rc.points`) y sus euros todavía no se suman al KPI superior `Puntos ⓘ`, ni al acumulado trimestral ni al total bruto mensual (`tvPayTotal`), y (3) pendiente confirmar con Zapico qué ejemplo concreto probó en `PR` (prolongación `1×` = `17,17 €/h` vs. horas extra `1,5×`/`2×`).

## ⭐ v0.7.15 (build 106) — Refuerzos 2027+: Solo Turnicidad (Noche / Tarde), Sin Festividad — 2026-12-29
- **Confirmación oficial de Adrián (2026-12-29):** en servicios extraordinarios (refuerzos) **NO se cobra la variable de festivo** (ya va aplicada en el `2×`), sí se cobra la **turnicidad (noche o tarde)**.
- **`RefuerzoCalculator.java` + `RefuerzoCalculatorTest.java` + `MainActivity.java`:**
  - Eliminada `festiveVariableAmount` (`0 €` siempre en refuerzos; ejemplo sábado `23:00–07:00`: `16 h × 17,17 € = 274,72 € + 33,27 € = 307,99 €`).
  - Añadido **Plus de tarde (`15:00–22:00`)**: `≥ 5 h = 16,63 €`, `1 h a < 5 h = 8,32 €`, `< 1 h = 4,16 €`; si pisa tarde y noche, se aplica una sola turnicidad (la de mayor importe; en empate, la de más minutos). Mostrado en el editor y en `Refuerzos ⓘ` en verde `#4ADE80`.
  - Actualizado `app/build.gradle` (`versionCode 106`, `versionName "0.7.15"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.15"`, `CHANGELOG.md` y tests unitarios.

## ⭐ v0.7.14 (build 105) — Auditoría Técnica y Corrección de Bugs (sin tocar reglas de negocio) — 2026-12-29
- **Bugs de Juicios y Refuerzos (`MainActivity.java`, `RefuerzoCalculator.java`, `RefuerzoCalculatorTest.java`):**
  - Eliminado el bucle de reapertura del bottom sheet en `JC` / `JH` (comparaba erróneamente contra `dayRefuerzos`).
  - Incrementado `missingTime++` en `showRefuerzosBreakdownSheet()` cuando `rng == null`.
  - Bloqueado `start == end` en `RefuerzoCalculator.calculate()` (devuelve inactivo `0 min` en vez de `1440 min`, cubierto por `testEqualStartAndEndReturnsInactiveZero`) y en los `TimePickerDialog` con `Toast`.
  - Enriquecido `renderDayDetail()` con horario, duración, importe y puntos del refuerzo (o `⚠ Falta horario`), y añadido refresco de cuadrícula y detalle al editar `Inicio:` / `Fin:`.
- **Limpieza de UI, Widget, Anuario/PDF y Festivos (`activity_main.xml`, `MonthWidgetProvider.java`, `AnnualPdfExporter.java`, `LocalBackupManager.java`, `GijonHolidaysEngine.java`):**
  - Retirado el bloque obsoleto *"Refuerzos · Próximamente"* (4 botones desactivados) de `ll_absence_editor` (`Editar Turno`) y sustituido por nota de 1 línea.
  - Refresco automático de `HOY` al cruzar medianoche en `onResume()` (`lastKnownToday`) y pausa/reanudación de `heroAnimators` en `onPause()` / `onResume()`.
  - Límite mínimo `2026` aplicado también a `MonthWidgetProvider` (`MIN_MONTH`) y `showAnnualCalendarDialog()`.
  - Uso de `.commit()` antes de `MonthWidgetProvider.refreshAll()` en `saveShiftOverrides()`, cambio de grupo y `LocalBackupManager.applyToPreferences()`.
  - Conteo de `Noches` visible en grupos 2T con `ys.nights > 0` en `AnnualPdfExporter` y Anuario en pantalla; evitado traslado duplicado de lunes tras `1 ene` / `25 dic` en domingo en `GijonHolidaysEngine`.
- **Versión y auto-prompt (Ley 13):** `versionCode 105`, `versionName "0.7.14"`, `CURRENT_CHANGELOG_PROMPT_VERSION` mantenido en `"0.7.13"` (auto-prompt silencioso por ser paquete de correcciones).
- **Pendiente para siguiente iteración (decisiones de reglas de negocio, sin bugs técnicos activos en `v0.7.14`):**
  1. **Prolongación (`PR`) en Descanso (`D`) o con Ausencia (`V`/`BL`/`B`/`AP`/`L`):** decidir bloqueo y auto-limpieza (actualmente permite marcar `PR` sin jornada trabajada).
  2. **Refuerzo (`R` / `RE`) + Ausencia el mismo día (y convivencia sobre turno ordinario `M`/`T`/`N`):** decidir si `R`/`RE` es incompatible con ausencias y si en día laborable debe convivir junto a la letra del turno en vez de ocultarla.
  3. **Motor de Refuerzos 2027 (confirmación oficial con Adrián):** cerrar criterio definitivo de variables (festivo vs. tarde/noche) y activar la suma de euros y puntos de refuerzos al total mensual, barra económica y KPI `Puntos ⓘ` / trimestre.

## ⭐ v0.7.13 (build 104) — Motor de Refuerzos (2027+, en pruebas) + 4 Desgloses KPI con Colores — 2026-12-29
- **Protocolo de variables en refuerzos (captura oficial + criterio Lendo 2026-12-29, desglosado para fácil corrección):**
  - **Nocturnidad (`22:00–07:00`):** `≥ 5 h` = `33,27 €` (completa), `1 h` a `< 5 h` = `16,63 €` (media), `< 1 h` = `8,32 €` (`1/4`).
  - **Festivo (S/D/Festivo):** `≥ 5 h` = `51,19 €` (festivo completo), `1 h` a `< 5 h` = `25,59 €` (medio festivo), `< 1 h` = `0 €`.
- **`RefuerzoCalculator.java` + `RefuerzoCalculatorTest.java`:** Motor puro Java al minuto exacto, activo solo para `2027+` (`17,17 €/h` base: `PR 1×`, `R/RN/RF` por día natural cruzando medianoche `1,5×`/`2×`, `RE 2×`), desglosando minutos a `1×`/`1,5×`/`2×`, nocturnidad, festivo y puntos (`PR`: `≤ 30 min = 0`, `31–60 = 0,5`, `> 60 = 1,0`; `R/RE`: `> 240 min = 1,0 p` en `6×6`).
- **`MainActivity.java`:** Añadido `day_refuerzo_times_<grupo>` (respaldado automáticamente por `LocalBackupManager`), simplificado el selector de refuerzos a **3 botones** (**`R · Refuerzo (RN / RF auto)`** al 100 % en fila 1 + **`RE · Esp. Trasc.` | `PR · Prolongación`** al 50 % en fila 2), flujo directo de relojes (`promptRefuerzoTimePickers`: Inicio → Fin → cierra y refresca la principal), etiqueta `Refuerzos (N) (en pruebas)` sin puntos en `llPayRows`, y unificados los **4 paneles KPI** (`Festivos ⓘ`, `Puntos ⓘ`, `Refuerzos ⓘ`, `Juicios ⓘ`) al estilo por bloques con cabeceras y cifras en negrita a color (`SpannableStringBuilder`).

## ⭐ Panel «Ver más» con Refuerzos (2027), Juicios y Formato por Bloques — 2026-12-29
- **`MainActivity.java` (`showRatesBottomSheet()`):** Reestructurado el texto de tarifas brutas en 4 bloques con cabecera y precios en negrita a color (`SpannableStringBuilder` + `appendRateRow()`): **Turnos y festivos** (`#38BDF8`), **Productividad por puntos** (`#FACC15`), **Refuerzos (2027)** (`#F87171`: `RN 25,75 €/h`, `RF/RE 34,34 €/h`, `PR 17,17 €/h`) y **Juicios fuera de turno** (`#60A5FA`: `JC 46,51 €` en 2026 / `48,84 €` en 2027+, `JH +8 h`). Ajustadas `Prolong.` y `Esp. trascendencia (RE)` para que todas las filas queden en una sola línea en móvil.

## ⭐ v0.7.11 (build 102) — Bloqueo de Juicios en Turno `M` + Auto-limpieza + `ScrollView` — 2026-12-28
- **`MainActivity.java`:** Deshabilitados y atenuados `JC`/`JH` cuando `getEffectiveShift(date) == ShiftType.M && dayAbsences.get(key) == null`. Auto-limpieza de `dayJuicios` al cambiar a `M` o al quitar una ausencia en un día de mañana (`applyDayEditTool()`). Añadido `ScrollView` en `showDayEditBottomSheet()`.

## ⭐ v0.7.10 (build 101) — Tarifas Oficiales de Juicios (`46,51 €` / `48,84 €` / `+8 h`) — 2026-12-28
- **`MainActivity.java`:** Activado el cálculo automático de **`JC`** (`46,51 €` en 2026, `48,84 €` en 2027+) y **`JH`** (`+8 h`). Integrado en el detalle del día, total bruto y barra mensual (`#0284C7`), filas de `llPayRows` y ventana `showJuiciosBreakdownSheet()`.

## 📌 Notas para Futuro Cálculo de Nómina Descargable y Motor de Refuerzos (sin implementar aún) — 2026-12-28
- **Desfase de cobro en nómina:** las **tardes, noches, festivos y juicios** se devengan en el mes en curso pero **se cobran al mes siguiente** (por falta de tiempo para cerrar/actualizar la nómina del mismo mes).
- **Actualización anual de tarifas (2028+):** a partir de **2028** los importes de festivos y demás conceptos volverán a cambiar (por inflación/acuerdos/IPC), por lo que las tarifas deben quedar parametrizadas por año.
- **Reglas oficiales de Refuerzos y Prolongaciones (info Adrián, 2026-12-28) — diseño futuro con selector `Hora inicio → Hora fin` (con minutos, cálculo al minuto exacto; solo activo para 2027+, bloqueado/sin cálculo en 2026):**
  - **Tarifa base hora extra 2027:** **`17,17 €/h`**.
    - **Prolongación (`PR`, obligada al acabar la jornada):** `1×` (**`17,17 €/h`**). *(Nota: hacer una jornada de horas extra a continuación de la jornada ordinaria NO cuenta como prolongación a efectos de cobro, solo a efectos de prioridad de convocatoria).*
    - **Refuerzo Normal / Ordinario (`RN`):** `1,5×` (**`25,75 €/h`**).
    - **Refuerzo Festivo (`RF`) y Especial Trascendencia (`RE`):** `2×` (**`34,34 €/h`**).
  - **Cálculo por franja real (`Hora inicio → Hora fin`) cruzando medianoche (2027):** cada hora se valora según el día natural en que cae (`1,5×` laborable vs. `2×` sábado/domingo/festivo; o todo `2×` si es `RE`):
    - Viernes noche `23:00–07:00`: `1 h × 1,5 + 7 h × 2 = 15,5 h equiv.`
    - Sábado noche `23:00–07:00`: `8 h × 2 = 16,0 h equiv.`
    - Domingo noche `23:00–07:00`: `1 h × 2 + 7 h × 1,5 = 12,5 h equiv.`
  - **Variables en horas extra:** si el refuerzo es de **Tarde o Noche**, **sí se cobra la variable de turno** correspondiente; **NO se cobra la variable de festivo** (ya va incorporada en el `2×`).
  - **Puntos generados (independiente del día de la semana):**
    - **Prolongación (`PR`):** `≤ 30 min` = `0 p`; `31–60 min` = **`0,5 p`**; `> 60 min` = **`1,0 p`** (igual en `6×6`, `5×2` y `5×2-4×3`).
    - **Jornada extraordinaria (`RN`/`RF`/`RE`, `> 4 h`):** **`1 p`** en **`6×6`** (confirmado en Punto 3.1) y **`2 p`** en `5×2-4×3` / `5×2` (pendientes de crear).
  - **Única duda pendiente de confirmar con Adrián antes de programar euros/puntos de Refuerzos:**
    1. Si la **variable de turno (Plus de Tarde `16,63 €` / Noche `33,27 €`)** en horas extra se cobra **completa** (ej. haciendo un refuerzo de 4 h de tarde se cobran los `16,63 €` enteros) o **proporcional** a las horas trabajadas (`8,31 €`).

## ⭐ v0.7.9 (build 100) — Fix Widget `4×4` (Ausencias en `wcell_shift` + `.commit()`) — 2026-12-28
- **`MonthWidgetProvider.java`:** Las ausencias (`V`, `AP`, `BL`, `B`, `L`) ahora sustituyen directamente la letra del turno (`wcell_shift`) con su color y ocultan `wcell_abs` para evitar recortes en el widget `4×4`.
- **`MainActivity.java`:** Cambiado `.apply()` por `.commit()` en `saveAbsences()` antes de `MonthWidgetProvider.refreshAll(this)`.

## ⭐ v0.7.8 (build 99) — Juicios Fuera de Turno (`JC` / `JH`) + KPI `Juicios ⓘ` — 2026-12-28
- **`MainActivity.java`:** Añadida sección `JUICIOS (FUERA DE TURNO)` en azul `#0284C7` (`JC · A cobrar`, `JH · Horas`), almacenamiento independiente `day_juicios_<grupo>` (auto-respaldado por `LocalBackupManager`), pastilla compacta junto al turno base en el calendario y detalle del día.
- Fila KPI `llKpiRow2` actualizada a **`Festivos ⓘ | Puntos ⓘ | Refuerzos ⓘ | Juicios ⓘ`** (`showJuiciosBreakdownSheet()`), y fila económica `Juicios (N)` | `Próximamente` en `llPayRows`.

## ⭐ v0.7.7 (build 98) — Bloque KPI Unificado en 2026 + Límite Enero 2026 — 2026-12-28
- **`MainActivity.java`:** Unificada la fila `llKpiRow2` a **`Festivos ⓘ | Puntos ⓘ | Refuerzos ⓘ`** también en 2026 (`sábados × 0,5 + domingos + festivos` en portada, manteniendo desglose y tarifas de 2026).
- Añadido `MIN_MONTH = YearMonth.of(2026, 1)` en `changeMonth()` (bloquea flecha `‹` y *swipe*, y atenúa/deshabilita `‹` en enero de 2026).

## ⭐ v0.7.6 (build 97) — KPI `Refuerzos ⓘ` + Desglose + Fila `Próximamente` — 2026-12-28
- **`MainActivity.java`:** Añadido contador `Refuerzos ⓘ` (`Ref. ⓘ` en 2026) en `llKpiRow2` en rojo `#F87171` mostrando solo el total del mes; al pulsarlo abre `showRefuerzosBreakdownSheet()` con el desglose `RN / RF / RE / PR` y los días marcados.
- Simplificada la fila en `llPayRows` a `Refuerzos (N)` | `Próximamente`.

## ⭐ v0.7.5 (build 96) — Refuerzos (RN, RF, RE, PR) en Rojo `#DC2626` — 2026-12-28
- **Activados los 4 tipos de Refuerzo en `MainActivity.java` (sin importes todavía):**
  - **`RN`** (Refuerzo Normal), **`RF`** (Refuerzo Festivo), **`RE`** (Especial Trascendencia) y **`PR`** (Prolongación), en rojo **`#DC2626`**.
  - En el calendario: `RN`, `RF` y `RE` sustituyen la letra del turno con pastilla roja; **`PR`** convive junto al turno base (`M`/`T`/`N`) con etiqueta roja pequeña para no perder de vista el turno.
  - Almacenamiento independiente en `day_refuerzos_<grupo>` (respaldado automáticamente por `LocalBackupManager` al usar el prefijo `day_`).
  - Detalle del día (`renderDayDetail`): muestra `● Refuerzo: <nombre> (<code>)`.
  - Resumen del mes (`renderStats`): añade fila roja con el desglose y total de días de refuerzo (`RN · RF · RE · PR`).
- **Verificación local:** `.\gradlew.bat testDebugUnitTest assembleDebug` OK (exit 0, 38 s).

## ⭐ v0.7.4 (build 95) — Guía Rápida Interactiva (Spotlight) + Botón Videotutorial Web 720p (2026-12-27)
- **Tour interactivo nativo 100 % offline (`OnboardingSpotlightOverlay.java`, `MainActivity.java`):**
  - En instalaciones nuevas (`has_seen_onboarding_v1 == false` y sin changelog previo), salta un tour de **5 pasos** sobre los botones reales (`2T · AN ▾`, `card_calendar` / `HOY` magenta, `Editar Turno`, `Anuario`, `Guardar copia`), con recorte luminoso, scroll automático suave, tarjeta compacta blindada para `360px` y botón **`Saltar introducción`** (marca también `CURRENT_CHANGELOG_PROMPT_VERSION` para evitar solapar dos ventanas en el primer arranque).
  - Cero librerías externas: el APK pasa de `6,991,097 B` a `6,998,173 B` (`+7 KB` totales).
- **Fila discreta de ayuda al pie (`activity_main.xml`, `MainActivity.java`):**
  - Debajo de `Guardar copia | Restaurar copia`, nueva fila `50 % / 50 %`: **`🧭 Guía rápida`** (repite el tour nativo offline en cualquier momento) | **`🎬 Videotutorial`** (abre `https://zeustata.github.io/calendario-turnos/tutorial.html` con el MP4 comprimido a `720×1280`, `2,59 MB`, `faststart`, actualizable sin recompilar la app).
- **Versión y pruebas:** `app/build.gradle` (`versionCode 95`, `versionName "0.7.4"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.4"`, `CHANGELOG.md`, `testDebugUnitTest` + `assembleDebug` OK en local.

## ⭐ v0.7.3 (build 94) — Día HOY Magenta con Suspiro Luminoso + Copia Local Extensible + Ausencias en Anuario (2026-12-26)
- **Día `HOY` en Magenta Neón + Suspiro Luminoso (`MainActivity.java`, `bg_wcell_border_today.xml`):**
  - Movido `HOY` de rojo coral (`#F43F5E`) a **Magenta Neón (`#D946EF` ↔ `#F5D0FE`)** para dejar el rojo (`#DC2626`) 100 % libre para futuros Refuerzos.
  - Añadido `ValueAnimator` (`1750 ms`, `ArgbEvaluator` + elevación suave y alfa de etiqueta `HOY`) exclusivo para el día actual (distinto al pulso de escala de los puntos y pausado en `onPause()` / reanudado en `onResume()`).
  - Sincronizado `bg_wcell_border_today.xml` en el widget a `#D946EF` (Ley 14).
- **Copia de Seguridad 100 % Local Extensible (`LocalBackupManager.java`, `LocalBackupManagerTest.java`, `activity_main.xml`, `MainActivity.java`, `file_paths.xml`):**
  - Formato `.json` (`schemaVersion: 1`) que respalda `selected_group` y cualquier clave bajo prefijo `day_*` (hoy `day_absences_map_*` y `day_shift_overrides_*`, y automáticamente futuros `day_refuerzos_*`, `day_prolongaciones_*`, `day_juicios_*`), excluyendo claves de UI/sesión (`last_changelog_prompt_version`, `widget_month_*`).
  - Botones discretos 50 %/50 % al pie (`📤 Guardar copia` | `📥 Restaurar copia`, 0 permisos nuevos): guardar vía `ACTION_CREATE_DOCUMENT`, compartir vía `FileProvider` (`backups/`), y restaurar vía `ACTION_OPEN_DOCUMENT` con validación estricta (<= 2 MB, fechas/códigos válidos) y confirmación previa con recuento antes de sustituir y refrescar app + widget.
- **Anuario en pantalla con ausencias (`MainActivity.java`):** `showAnnualCalendarDialog()` ahora colorea también `V`, `AP`, `BL`, `B` y `L` igual que el PDF.
- **Versión y Changelog:** `app/build.gradle` (`versionCode 94`, `versionName "0.7.3"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.3"`, `CHANGELOG.md` y tests JUnit (`PayAndPointsEngineTest` + `LocalBackupManagerTest`).

## ⭐ v0.7.2 (build 93) — Hero con Cambios de Turno + Widget Blindado + Changelog v0.7.x (2026-12-26)
- **`MainActivity.java`:**
  - `renderHeroToday()` pasa a usar `getEffectiveShift(targetDate)` para que los cambios manuales de turno se reflejen también en la tarjeta Hero superior y el fondo dinámico.
  - Corregido el fondo dinámico de Baja Laboral (`BL`) en `applyDynamicScreenBackground()` de rojo a turquesa sanitario (`#115E59` / `#0D9488`).
  - Incorporadas `v0.7.0`, `v0.7.1` y `v0.7.2` en `showChangelogBottomSheet()`, actualizado `CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.2"` (Ley 13), añadida llamada `MonthWidgetProvider.refreshAll(this)` en `onResume()` y actualizados los textos obsoletos de `showRatesBottomSheet()` y `showPointsBreakdownSheet()`.
- **`MonthWidgetProvider.java` + `widget_month.xml` + `bg_widget_nav_btn.xml` + `AndroidManifest.xml`:**
  - Si el mes mostrado vuelve a `YearMonth.now()` (o se pulsa `ACTION_GO_TODAY`), se borra `widget_month_<id>` para evitar que el widget quede congelado en un mes antiguo al cambiar de mes natural.
  - Añadidos `DATE_CHANGED` / `TIME_SET` / `TIMEZONE_CHANGED` para refresco de `HOY`, sombra nítida (`shadowColor`/`shadowRadius`) en título y días `L–D`, y pastillas `#660F172A` en `‹`, `›` y grupo para leerse bien sobre fondos de pantalla claros.
- **Versión:** `app/build.gradle` actualizado a `versionCode 93`, `versionName "0.7.2"`.

## ⭐ v0.7.1 (build 92) — Widget Mensual con Fondo Transparente (2026-12-26)
- **`bg_widget_root.xml`:** Cambiado a `@android:color/transparent` sin borde para que el widget mensual flote directamente sobre el fondo de pantalla del móvil.
- **Versión:** `app/build.gradle` actualizado a `versionCode 92`, `versionName "0.7.1"`.

## ⭐ v0.7.0 (build 91) — Widget Mensual Local `4×4` sin Tocar la App (2026-12-26)
- **Nuevos archivos (widget 100 % local):**
  - `MonthWidgetProvider.java`: `AppWidgetProvider` con navegación `‹` / `›` entre meses (`ACTION_PREV_MONTH`, `ACTION_NEXT_MONTH`), vuelta a hoy al tocar el título (`ACTION_GO_TODAY`), apertura de la app al tocar la cuadrícula, sin productividades ni puntos.
  - Sincronizado con `selected_group`, `day_shift_overrides_<grupo>` y `day_absences_map_<grupo>` (`V`, `AP`, `BL`, `B`, `L`) + festivos/domingos/sábados y borde coral de `HOY`.
  - Layouts y recursos: `widget_month.xml`, `widget_month_cell.xml`, `month_widget_info.xml`, `strings.xml`, `bg_widget_root.xml`, `bg_widget_nav_btn.xml`, `bg_wcell_*.xml`.
- **Integración mínima en `MainActivity.java`:** solo 3 llamadas `MonthWidgetProvider.refreshAll(this);` al guardar ausencias, guardar cambios de turno y cambiar de grupo (**cero cambios visuales en la app**).
- **Versión:** `app/build.gradle` actualizado a `versionCode 91`, `versionName "0.7.0"`.

## ⭐ v0.6.11 (build 90) — Vibración Táctil Real (`VIBRATE`) + Chequeo OTA al Tocar Versión (2026-12-26)
- **`AndroidManifest.xml`:** Añadido `<uses-permission android:name="android.permission.VIBRATE" />`.
- **`MainActivity.java`:**
  - `hapticTick` (`18 ms`), `hapticTap` (`28 ms`) y `hapticConfirm` (doble pulso `22 / 32 ms`) usan ahora `Vibrator` / `VibrationEffect` (compatible con `VibratorManager` en Android 12+) con fallback a `performHapticFeedback`.
  - Tocar `tv_version` lanza también una comprobación silenciosa en GitHub cuando `hasPendingUpdate` es `false`, y `RESUME_UPDATE_CHECK_INTERVAL_MS` baja de 5 min a 2 min.
- **Versión y Changelog:** Actualizados `app/build.gradle` (`versionCode 90`, `versionName "0.6.11"`), `CURRENT_CHANGELOG_PROMPT_VERSION`, `showChangelogBottomSheet()` y `CHANGELOG.md`.

## ⭐ v0.6.10 (build 89) — Grupo Activo en el Botón Superior y Cabecera Limpia (2026-12-26)
- **`MainActivity.java`:** El botón `btn_group_selector` muestra ahora directamente el grupo activo en blanco limpio (`3T · AN ▾`, `2T · BN ▾`, etc.) en lugar de `Turno ▾`, y `updateVersionLine()` despeja la línea de versión (`v0.6.10 · Fase Beta · Gijón`).
- **Versión y Changelog:** Actualizados `app/build.gradle` (`versionCode 89`, `versionName "0.6.10"`), `CURRENT_CHANGELOG_PROMPT_VERSION`, `showChangelogBottomSheet()` y `CHANGELOG.md`.

## ⭐ v0.6.9 (build 88) — Parpadeo Provisional 2027 Afinado por Turno Efectivo (M/T/N 3T) (2026-12-26)
- **`PayAndPointsEngine.java`:** Sobrecarga `getProvisionalPointReason(LocalDate, ShiftType)` e `isProvisionalPointDate(LocalDate, ShiftType)` evaluando las peculiaridades del turno de noche (3T):
  - **Dejan de parpadear (fijos sí o sí):** `7 ago` (M/T/N), `8 ago` (M/T), `14–15 ago` (M/T/N), `16 ago` (M/T), `6 ago` (N) y `13 ago` (N) (ya son `2,0` en agosto); `30 oct–1 nov` (M/T/N) y `4–6 dic` (M/T) (`1,5` fijos).
  - **Parpadean (`Pendiente de programa`):** `6 ago` (M/T), `9–12 ago` (M/T/N), `13 ago` (M/T), `8 ago` (N) y `16 ago` (N).
  - **Parpadean (`Pendiente de BOPA`):** `1–12 sep`, `9–12 oct` + noche `8 oct` (N), `7–8 dic` + noche `6 dic` (N), `27–30 dic` + noche `26 dic` (N).
- **`MainActivity.java`:** Pasa el `shift` efectivo tanto en la celda del calendario como en `tv_day_detail`. Actualizados `build.gradle` (`versionCode 88`, `versionName "0.6.9"`), `CURRENT_CHANGELOG_PROMPT_VERSION` y `CHANGELOG.md`.

## ⭐ v0.6.8 (build 87) — Avisos Provisionales 2027 Diferenciados en Línea Propia (`Pendiente de BOPA` / `Pendiente de programa`) (2026-12-26)
- **`PayAndPointsEngine.java`:** Añadido `getProvisionalPointReason(LocalDate)` que devuelve `"Pendiente de programa"` para Semana Grande (`6–16 ago`) y `"Pendiente de BOPA"` para los tramos escolares 2027–2028 (`1–12 sep`, `30 oct–1 nov`, `4–8 dic`, `27–30 dic`). `isProvisionalPointDate()` delega en este método.
- **`MainActivity.java`:** En el detalle del día (`tv_day_detail`), el aviso provisional pasa de `· Por determinar` en la misma línea a una **línea propia debajo de los puntos** con `SpannableString` en **amarillo ámbar (`#FACC15`) en negrita** (`⚠ Pendiente de BOPA` / `⚠ Pendiente de programa`).
- **Versión y Changelog:** Actualizados `app/build.gradle` (`versionCode 87`, `versionName "0.6.8"`), `CURRENT_CHANGELOG_PROMPT_VERSION = "0.6.8"`, `showChangelogBottomSheet()` y `CHANGELOG.md`.

## 📊 Infografía Productividad por Puntos 2027 (2026-12-25)
- **Archivos locales:** `infografia_puntos_2027.html` e `infografia_puntos_2027.png` (`2160×3960 px` reales, formato vertical alta resolución).
- **Contenido:** Comparativa anual y trimestral (`T1–T4`) de los **10 grupos** (`2T`: `AN/BN/AP/BP` y `3T`: `AN/AP/BN/BP/CN/CP`) con desglose `1 / 1,5 / 2` puntos, totales brutos (`15 €/p`), claves de noches 3T/extras y tramos provisionales BOPA 2027. Verificada visualmente y enviada a Telegram (`sendPhoto`).

## ⭐ v0.6.7 (build 86) — Puntos Oficiales 2027 Completos (10/10 Grupos 2T y 3T) + Fix 29 Ago `AP_3T` (2026-12-25)
- **`PayAndPointsEngine.java`:** Sustituidas las 3 tablas parciales por el **motor completo del Punto 3.1 (2027)** (`getPointsForDate(date, group, effectiveShift)`), cubriendo los **10 grupos** (**2 Turnos:** `AN`, `BN`, `AP`, `BP` · **3 Turnos:** `AN`, `AP`, `BN`, `BP`, `CN`, `CP`) y recalculando los puntos según el turno efectivo si hay un cambio manual.
- **Corrección detectada y aprobada por Lendo (`AP_3TURNOS`):** Domingo `29 ago 2027` (Noche) pasa de `0` a **`1,0` punto** (regla de turno nocturno del domingo inmediatamente anterior a semana completa no lectiva `30 ago – 3 sep`, igual que `3 ene` y `4 jul` en `CN_3T`).
- **Auditoría JUnit (`PayAndPointsEngineTest.java`):** 100 % exactitud (**1.095 / 1.095 días-grupo**) frente a los 3 cuadrantes oficiales de referencia (`AN_2T`, `CN_3T`, `AP_3T` con el fix del `29 ago`), más verificación exhaustiva de noches de puentes, Semana Santa, Cabalgata/Carnaval, Semana Grande, San Miguel (`0`), Nochebuena/Navidad/Nochevieja/Año Nuevo y totales anuales de los 10 grupos:
  - `AN_2T`: `92 d · 115,0 p (1.725,00 €)` | `BN_2T`: `92 d · 115,5 p (1.732,50 €)`
  - `AP_2T`: `88 d · 109,5 p (1.642,50 €)` | `BP_2T`: `88 d · 109,0 p (1.635,00 €)`
  - `AN_3T`: `91 d · 112,5 p (1.687,50 €)` | `AP_3T`: `87 d · 109,0 p (1.635,00 €)`
  - `BN_3T`: `92 d · 116,5 p (1.747,50 €)` | `BP_3T`: `90 d · 109,0 p (1.635,00 €)`
  - `CN_3T`: `93 d · 116,5 p (1.747,50 €)` | `CP_3T`: `86 d · 108,0 p (1.620,00 €)`
- **Changelog:** Actualizados `CURRENT_CHANGELOG_PROMPT_VERSION = "0.6.7"`, `showChangelogBottomSheet()`, `CHANGELOG.md` y `app/build.gradle` (`versionCode 86`).

## ⭐ v0.6.6 (build 85) — Puntos Provisionales 2027 («Por determinar» + Latido Amarillo a Transparente) (2026-12-25)
- **`PayAndPointsEngine.java`:** Añadido `isProvisionalPointDate(LocalDate)` para los tramos pendientes de confirmación oficial en 2027 (Opción A elegida por Lendo): **Semana Grande (`6–16 ago`)**, **inicio de curso escolar (`1–12 sep`)**, **puente Todos los Santos (`30 oct–1 nov`)**, **puente Constitución (`4–8 dic`)** y **semana laborable de Navidad (`27–30 dic`)**.
- **`MainActivity.java`:** En esas fechas, la pastilla amarilla `tvPts` anima `View.ALPHA` de `1f` a `0.12f` (`1250 ms`, sincronizada con el latido de la celda y registrada en `activePulseAnimators`), y el detalle inferior del día muestra `· Por determinar` en lugar de `· Activo`.
- **Changelog:** Actualizados `CURRENT_CHANGELOG_PROMPT_VERSION = "0.6.6"`, `showChangelogBottomSheet()` y `CHANGELOG.md`.

## ⭐ v0.6.5 (build 84) — «Grupos G / H (M/T) · Próximamente» en Selector de Turnos (2026-12-22)
- **`MainActivity.java`:** Añadida en `showGroupBottomSheet()` la sección atenuada y desactivada **`GRUPOS G / H (M/T) · PRÓXIMAMENTE`** con `Grupo G` y `Grupo H`.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.6.5.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.6.5` y enviado a Telegram.

## ⭐ v0.6.4 (build 83) — ScrollView en Changelog (2026-12-22)
- **`bottom_sheet_rates.xml`:** Envuelto el contenido en un `ScrollView` para que el Changelog no se corte nunca en móviles compactos y el botón azul *«Toca aquí para buscar actualizaciones ahora»* sea siempre visible al desplazar.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.6.4.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.6.4` y enviado a Telegram.

## ⭐ v0.6.3 (build 82) — Acceso Directo a Actualización desde la Versión (2026-12-22)
- **`MainActivity.java`:** Cuando `hasPendingUpdate` es `true` (`● Actualización disponible`), tocar `tvVersion` lanza directamente `AppUpdateManager.checkForUpdates(...)`. En caso contrario, abre el changelog con el botón manual de búsqueda de actualizaciones.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.6.3.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.6.3` y enviado a Telegram.

## ⭐ v0.6.2 (build 81) — Fix 25 Dic `AP_3TURNOS` a 1,5 Puntos (2026-12-22)
- **`PayAndPointsEngine.java`:** Corregido `25 dic 2027 (T)` en **`AP_3TURNOS`** de `2,0` a **`1,5 puntos`** (azul, error de lectura de color en la imagen anterior). Los 3 cuadrantes cargados (`AN_2T`, `CN_3T`, `AP_3T`) quedan 100 % sin conflictos.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.6.2.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.6.2` y enviado a Telegram.

## ⭐ v0.6.1 (build 80) — Fix 9–10 Ene `AP_3TURNOS` + Changelog Integrado (2026-12-22)
- **`PayAndPointsEngine.java`:** Corregidos sábado `9 ene` y domingo `10 ene 2027` en **`AP_3TURNOS`** de `1,0` a **`1,5 puntos`** (fin de semana en periodo no lectivo, antes del inicio del cole el lunes 11). `AN_2TURNOS` y `CN_3TURNOS` libraban esos días.
- **`MainActivity.java` + `CHANGELOG.md` (Ley 13):** Añadido modal interactivo de novedades (`showChangelogBottomSheet()`, reutilizando `bottom_sheet_rates.xml`) con disparo automático al actualizar (`CURRENT_CHANGELOG_PROMPT_VERSION = "0.6.1"`, retardo `800 ms`), accesible tocando la versión en cabecera, y con acción directa *"Toca aquí para buscar actualizaciones ahora"*.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.6.1.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.6.1` y enviado a Telegram.

## ⭐ v0.6.0 (build 79) — Puntos Oficiales Grupo AP (3T) 2027 + «Fase Beta» en Cabecera (2026-12-22)
- **`PayAndPointsEngine.java`:** Cargados los 12 meses de puntos oficiales **2027** para **`AP_3TURNOS`** (`1`, `1,5` y `2` puntos, incluyendo los festivos con puntos: `1 ene (T)`, `25–26 mar (M)`, `29 jun (T)`, `12 oct (T)` = `1,5 p`; `1 may (M)`, `8 sep (T)` = `1 p`; `16 ago (M)`, `24–25 dic (T)` = `2 p`). *Aviso de auditoría para revisar con Adrián:* `25 dic (T)` aparece en amarillo (`2 p`) en el cuadrante, aunque el punto 3.1 cita *Año Nuevo y Navidad (mañana)*.
- **`MainActivity.java`:** Añadida la etiqueta **`Fase Beta`** en la cabecera entre la versión y `Gijón` (`vX.Y.Z · Fase Beta · Gijón · Grupo`).
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.6.0.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.6.0` y enviado a Telegram.

## ⭐ v0.5.9 (build 78) — Puntos Oficiales Grupo CN (3T) 2027 + Horarios Reales en PDF (2026-12-22)
- **`PayAndPointsEngine.java`:** Cargados los 12 meses de puntos oficiales **2027** para **`CN_3TURNOS`** (`1`, `1,5` y `2` puntos, auditados contra las reglas de 3 Turnos y el criterio de Adrián). Incluye los festivos con puntos: `6 ene (N)` `1 p`, `1 nov (T)` / `6 dic (T)` / `8 dic (T)` `1,5 p`, y `31 dic (N)` `2 p`.
- **`AnnualPdfExporter.java`:** Actualizada la leyenda horaria del anuario PDF a los horarios reales de los turnos (`M: 06:50–15:10`, `T: 14:50–23:10`, `N: 23:00–07:10`).
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.5.9.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.5.9` y enviado a Telegram.

## 🏷️ v0.5.8 (build 77) — Etiquetas Cortas en «Marcar Ausencia» (2026-12-22)
- **`MainActivity.java`:** Añadidas etiquetas cortas en texto pequeño (`0.62×`, peso normal) debajo de cada sigla en los botones de **`MARCAR AUSENCIA`** (`V · Vacac.`, `AP · A. Propio`, `BL · B. Laboral`, `B · B. No Lab.`, `L · Licencia`) manteniendo altura uniforme y cabida en `360px`.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.5.8.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.5.8` y enviado a Telegram.

## 📋 Reglas Oficiales de Clasificación de Jornadas por Puntos (Punto 3.1 · 2026-12-22)
*Referencia guardada para validar todos los cuadrantes de 2 Turnos y 3 Turnos que vaya pasando Lendo (sin tocar código todavía):*
- **Verde — Días de mayor actividad (`1 punto`):**
  - **2 Turnos (6×6):** Sábados, domingos y festivos de periodos lectivos; días laborables de semanas completas integradas en periodos no lectivos; jornadas extraordinarias superiores a 4 horas.
  - **3 Turnos (6×6):** En periodos lectivos: viernes y víspera de festivo (turno de noche), sábados (todos los turnos), domingos y festivos (mañana y tarde). Además: días laborables de semanas completas integradas en periodos no lectivos **incluyendo el turno nocturno del domingo inmediatamente anterior a cada una de estas semanas**; y jornadas extraordinarias superiores a 4 horas.
- **Azul — Días de gran actividad (`1,5 puntos`):**
  - **2 Turnos (6×6):** Sábados, domingos y festivos de periodos no lectivos (excepto julio y agosto); puentes festivos; Nochebuena y Nochevieja (turno mañana); Cabalgata de Reyes y Desfile de Carnaval.
  - **3 Turnos (6×6):** En periodos no lectivos (excepto julio y agosto): viernes y víspera de festivo (noche), sábados (todos los turnos), domingos y festivos (mañana y tarde). Además: puentes festivos (todos los turnos **excepto la última noche**); Nochebuena y Nochevieja (mañana); Cabalgata de Reyes y Desfile de Carnaval (**tarde**).
- **Amarillo — Días de extraordinaria actividad (`2 puntos`):**
  - **2 Turnos (6×6):** Sábados, domingos y festivos de julio y agosto; Semana Grande; Año Nuevo y Navidad (turno mañana); Nochebuena y Nochevieja (turno tarde).
  - **3 Turnos (6×6):** En julio y agosto: viernes y víspera de festivo (noches), sábados (todos los turnos), domingos y festivos (mañana y tarde). Además: Semana Grande (todos los turnos); Año Nuevo y Navidad (mañana); Nochebuena y Nochevieja (**tarde y noche**).
- **Extras al pie del cuadrante:** Prolongación `30 a 60 min = 0,5 puntos`, `+60 min = 1 punto`; jornada extra de `+4 horas = 1 punto`.
- **Precisiones confirmadas por Adrián (2026-12-22):**
  - **2 Turnos (AN/BN, AP/BP):** Mismos puntos en la misma fecha, **salvo** Nochebuena (`24 dic`), Navidad (`25 dic`), Nochevieja (`31 dic`) y Año Nuevo (`1 ene`).
  - **3 Turnos (noches):** Puntúa el turno de noche de viernes o víspera de festivo, y se excluye la propia noche del domingo o festivo.
  - **Provisionalidad 2027:** La **Semana Grande 2027** aún está sin fijar en el programa oficial (duda concreta con el **viernes 6 de agosto**) y el **curso escolar 2027–2028** tampoco está publicado; en los cuadrantes va lo esperado pero puede bailar algún día.
  - **Método de carga:** Trabajar por cuadrantes (los irá pasando Lendo) y usar estas reglas como auditoría interna por si salta alguna errata.
- **Horarios reales de los turnos (Lendo, 2026-12-22):**
  - **Mañana (`M`):** `06:50 – 15:10`
  - **Tarde (`T`):** `14:50 – 23:10`
  - **Noche (`N`):** `23:00 – 07:00`

## ⭐ v0.5.7 (build 76) — Puntos Oficiales Grupo AN (2T) 2027 + Estrella en Fila Superior (2026-12-22)
- **`PayAndPointsEngine.java`:** Cargados los 12 meses de puntos oficiales **2027** para **`AN_2TURNOS`** (`1`, `1,5` y `2` puntos, incluyendo los días festivos con puntos: `6 ene`, `9 feb`, `1 nov`, `6`, `8` y `31 dic` con `1,5`). Añadidos `getPointsForDate(date, group)` y `formatPointPill(pts)` (`+1`, `+1.5`, `+2`).
- **`MainActivity.java`:**
  - Pastilla de puntos bajo el turno con formato `+1`, `+1.5`, `+2` sin alterar el color de las celdas.
  - En festivos, la estrella (`★` / `★★`) pasa a la **misma fila superior que el número del día** (`6★`, con `★★` en `6.5sp` y margen mínimo `0.5dp` para que `25★★` no desborde) evitando que la pastilla de puntos se recorte.
  - Añadidas al bloque de reglas de puntos en `showRatesBottomSheet()`: *Prolongación: 30 a 60 m = 0,5 puntos · +60 m = 1 punto* y *Jornada extra de +4 horas = 1 punto*.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.5.7.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.5.7` y enviado a Telegram.

## 🛡️ v0.5.6 (build 75) — Blindaje de Ciberseguridad (2026-12-22)
- **`AndroidManifest.xml`:** Desactivado `android:allowBackup="false"`, añadido `android:fullBackupContent="false"` y `android:usesCleartextTraffic="false"`.
- **`AppUpdateManager.java`:** Validación estricta HTTPS + lista blanca de dominios oficiales de GitHub (`isTrustedGithubApkUrl`) tanto en la URL inicial como en cada salto de redirección antes de descargar el APK.
- **Verificado y publicado:** `gradlew assembleDebug` OK (`CalendarioDeTurno_Gijon_v0.5.6.apk`), subido a `zeustata/calendario-turnos`, publicada GitHub Release `v0.5.6` y enviado a Telegram.

## 🔔 Norma Obligatoria de Despliegue (GitHub + Release + Buzón de Telegram)
- **Regla específica de este proyecto (`Calendario_Turnos`):** mientras los únicos testers sean Lendo y Adrián, cada vez que Lendo dé el visto bueno («písale») a un cambio, compilar, hacer `git push origin main`, **publicar la GitHub Release OTA (`vX.Y.Z`)** con el APK adjunto y enviarlo a Telegram directamente en el mismo flujo.
- Cada vez que Lendo ordene subir una nueva versión de **CalendarioDeTurno Gijón** a GitHub (`zeustata/calendario-turnos`), además de `git push origin main` es **OBLIGATORIO**:
  1. **Publicar la GitHub Release** con el tag `vX.Y.Z` y el APK compilado adjunto (`CalendarioDeTurno_Gijon_vX.Y.Z.apk`), ya que `AppUpdateManager` consulta `releases/latest` para avisar y actualizar automáticamente al abrir la app.
  - **Nota técnica obligatoria (Windows):** `gh` CLI no guarda sesión propia en este PC; para publicar la Release sin error de login, extraer siempre el token de `git credential fill` (`protocol=https`, `host=github.com`) y pasarlo a `$env:GH_TOKEN` en memoria (sin imprimirlo nunca) antes de ejecutar `gh release create`.
  2. **Enviar el APK al buzón de Telegram de Lendo** usando la configuración de `C:\Users\NUC\Downloads\IA\Buzon_Telegram\notificar_lendo.py` (`sendDocument`, sin imprimir nunca el token).
- **Revisión anual (cada otoño/enero):** al actualizar las tarifas brutas y los días con puntos del nuevo año, revisar también los **14 festivos oficiales del BOPA / Ayuntamiento de Gijón** por si algún festivo que caiga en domingo se sustituye por otra fecha distinta al lunes siguiente.

## 💰 Hoja de Ruta 2027 — Módulo Económico de Pluses y Productividad por Puntos (Especificación de Lendo, 2026-11-30)
*Objetivo principal de la app: que los compañeros puedan ver de un vistazo qué festivos, sábados y domingos trabajan y el **importe bruto estimado** de todos sus pluses mensuales (y anuales), con soporte para el nuevo régimen retributivo que entra en vigor el **1 de enero de 2027**.*

### 1. Conceptos retributivos (importes brutos)
1. **Festivos, Domingos y Sábados:**
   - **Tarifa actual (2026):** `48,74 €` brutos por festivo/domingo completo. Los **sábados** se cobran como **medio festivo** (`24,37 €`).
   - **Cambio el 01/01/2027:** Los **sábados pasan a contar como festivo completo** (igual que domingos y festivos). El importe exacto del festivo para 2027 subirá ligeramente respecto a `48,74 €` (pendiente de confirmar cifra oficial → diseñar la tarifa como constante/parámetro fácilmente actualizable).
2. **Plus de Turnicidad (Tardes y Noches):**
   - **Tarde (`T`):** `15,84 €` brutos por turno trabajado.
   - **Noche (`N`):** el **doble** que la tarde (`31,68 €` brutos por turno trabajado).
   - **Mañana (`M`):** `0 €` (sin plus de tarde/noche).
3. **Nueva Productividad por Puntos (desde 01/01/2027 — solo por asistencia efectiva):**
   - **Valor fijo por punto:** `15,00 €` brutos/punto.
   - **Tramos de días puntuables:** días de **`1` punto (`15 €`)**, **`1,5` puntos (`22,50 €`)** y **`2` puntos (`30 €`)** para incentivar la asistencia y evitar asuntos propios en fechas clave.
   - **Calendario de puntos:** todavía no se conocen oficialmente qué fechas exactas llevarán `1`, `1,5` o `2` puntos (diseñar tabla configurable por fecha).
   - **Condición clave (asistencia efectiva / desmarcado interactivo):** Solo se cobra si el agente **acude a trabajar**. Si un compañero pide un día (asunto propio / ausencia) en un día puntuado, debe poder **deseleccionar ese día** en el calendario para que el resumen mensual/anual **recalcule al instante** el importe bruto real que va a percibir.

### 2. Reglas de cálculo confirmadas por Lendo (2026-11-30)
1. **Desmarcar un día (asunto propio / ausencia):** Los **únicos días desmarcables** son los días con puntos (por defecto vienen todos **marcados**). Al desmarcar un día puntuado (ej. un domingo de `1,5` puntos), resta **únicamente el dinero de los puntos** de ese día. Por sentencia judicial, los pluses de festivo, sábado, domingo, tarde y noche asignados al turno se cobran igualmente aunque el agente no acuda.
2. **Acumulación total:** Todos los conceptos son acumulables en un mismo día (ej. domingo de noche con 2 puntos suma festivo + plus noche + 2 puntos).
3. **Domingos y festivos trasladados al lunes:** Un festivo en domingo cuenta como 1 festivo (no doble), y si el festivo se traslada al lunes (`GijonHolidaysEngine` ya lo calcula), ese lunes también se cobra como festivo si se trabaja.
4. **Tarifas parametrizadas por año:** Todos los años suben tanto los festivos como los pluses de tarde/noche. Al desconocerse todavía la subida exacta de 2027, las tarifas se almacenan en una tabla/configuración por año y la prueba ficticia de Diciembre usará las tarifas actuales (`48,74 €` festivo/domingo, `24,37 €` sábado en 2026, `15,84 €` tarde, `31,68 €` noche y `15,00 €`/punto).

### 3. Siguiente paso acordado (Prueba ficticia en Diciembre)
- Antes de disponer del listado oficial de días con puntos de 2027 y de la subida exacta del festivo, realizar una **prueba ficticia sobre el mes de Diciembre** combinando:
  - Festivos, sábados y domingos trabajados.
  - Pluses de tardes (`15,84 €`) y noches (`31,68 €`).
  - Días ficticios de `1`, `1,5` y `2` puntos (`15 €`/punto) con capacidad de **deseleccionar/marcar ausencia** para comprobar el recálculo en vivo en el resumen del mes.

---

## v0.4.9 (build 56) — 2026-12-08
- **Refuerzos · Próximamente también en edición por pulsación larga (`MainActivity.java` → `showDayEditBottomSheet`):**
  - Añadido el bloque **`REFUERZOS · PRÓXIMAMENTE`** en rojo atenuado (desactivado, rejilla 2×2 con *Normales*, *Festivos*, *Esp. Trascendencia* y *Prolongación*) entre *Marcar Ausencia* y *Restaurar cuadrante original* para mantener armonía total entre ambos editores.

## v0.4.8 (build 55) — 2026-12-08
- **Preparación de Refuerzos (Próximamente) + nuevo color de Baja Laboral (`activity_main.xml`, `bg_refuerzo_soon.xml`, `MainActivity.java`):**
  - Cambiado el color de **Baja Laboral (`BL`)** de rojo (`#DC2626`) a **Turquesa Sanitario (`#0D9488`)** para reservar el rojo exclusivamente a los Refuerzos.
  - Añadido debajo de *Marcar Ausencia* el bloque **`Refuerzos · Próximamente`** en rejilla 2×2 con 4 botones rojos atenuados y desactivados (*Normales*, *Festivos*, *Esp. Trascendencia* y *Prolongación*).
  - Añadido el apartado **`Refuerzos (Próximamente)`** con los 4 conceptos en el desplegable de **Productividades aplicadas** (`showRatesBottomSheet()`), listo para enchufar importes oficiales de 2027.

## v0.4.7 (build 54) — 2026-12-08
- **Armonía visual en insignia de cabecera (`activity_main.xml`):**
  - Sincronizada la insignia circular junto al título `CalendarioDeTurno` para usar el nuevo icono luminoso `@drawable/ic_launcher_gijon` con fondo `#0EA5E9` en lugar del antiguo `@drawable/ic_gijon_badge`.

## v0.4.6 (build 53) — 2026-12-08
- **Nuevo icono luminoso de la app (`ic_launcher_gijon.png`, `bg_launcher_sky.xml`, `ic_launcher.xml`, `ic_launcher_round.xml`):**
  - Rediseñado el icono del escudo de Policía Local de Gijón (borde dorado, damero azul/blanco, Elogio del Horizonte, olas del Cantábrico y franja roja/blanca) con interior en azul real vivo y fondo degradado azul cielo/turquesa luminoso con halo de luz para destacar al máximo en el escritorio del móvil.
  - Sustituido el fondo adaptativo oscuro (`@color/bg_deep`) por el degradado cielo `@drawable/bg_launcher_sky`.

## v0.4.5 (build 52) — 2026-12-08
- **Noches en grupos de 2 turnos y soporte de cambios en cálculo anual (`MainActivity.java`, `ShiftCalendarEngine.java`, `PayAndPointsEngine.java`):**
  - En `buildMultiColorShiftsTile()`, la columna **`Noches`** aparece automáticamente también en grupos de 2 turnos en cuanto haya al menos 1 noche añadida (`isThreeShifts || nights > 0`).
  - Añadidas sobrecargas con `overrides` en `ShiftCalendarEngine.computeYearStats()` y `PayAndPointsEngine.computeYearPay()` para incluir los cambios puntuales de turno en el cómputo anual.

## v0.4.4 (build 51) — 2026-12-08
- **Aislamiento total de ausencias y cambios de turno por grupo (`MainActivity.java`):**
  - Las claves de persistencia pasan a ser independientes por grupo (`day_absences_map_<grupo>` y `day_shift_overrides_<grupo>`), de modo que editar un `AP`, `V`, `BL`, `B`, `L` o un cambio puntual de turno (`M`, `T`, `N`, `D`) en `AN` no afecta al consultar ningún otro turno (`BN`, `CN`, `A`, `B`, `C`, etc.).
  - Al cambiar de turno en el selector de grupos se recargan automáticamente únicamente las anotaciones de ese grupo.
  - Migración única y automática de los datos globales anteriores (`<= v0.4.3`) al turno activo para no perder ninguna anotación previa y limpiar las claves globales antiguas.

## v0.4.3 (build 50) — 2026-12-03
- **Fix recorte del círculo de respiración en la tarjeta Hero (`activity_main.xml`):**
  - Añadidos `clipChildren="false"` y `clipToPadding="false"` al `LinearLayout` interior de `card_hero_today` y `layout_marginEnd="2dp"` a `tv_hero_badge` para que el círculo de turno (`M`, `T`, `N`, `D`...) no se recorte por el borde derecho al agrandarse con la animación de respiración.

## v0.4.2 (build 49) — 2026-12-03
- **Armonía dinámica en barra «Productividades aplicadas» (`bg_pay_dropdown.xml`, `activity_main.xml`):**
  - Sustituido el tinte verde fijo por cristal neutro *Liquid Glass* (`#20FFFFFF` con borde `#66E2E8F0`) y textos en blanco puro (`#F8FAFC` / `#FFFFFF`) para integrarse sin choques de color con cualquier fondo dinámico de turno o ausencia.

## v0.4.1 (build 48) — 2026-12-03
- **Barra desplegable «Productividades aplicadas» (`activity_main.xml`, `bg_pay_dropdown.xml`, `MainActivity.java`, `bottom_sheet_rates.xml`):**
  - Renombrado «Tarifas aplicadas» / «Tarifas brutas» a **«Productividades aplicadas»** y **«Productividades brutas»** en toda la interfaz económica.
  - Sustituida la pastilla pequeña de la esquina inferior por una barra desplegable táctil a ancho completo (`bg_pay_dropdown.xml`, cristal esmeralda `#224ADE80` con borde `#804ADE80`) con **`Productividades aplicadas`** a la izquierda y **`Ver ▾`** en verde esmeralda a la derecha para que se identifique al instante como menú desplegable.

## v0.4.0 (build 47) — 2026-12-03
- **Editor de Turno + Cambios puntuales entre compañeros + Pulsación larga en cualquier día (`activity_main.xml`, `MainActivity.java`, `ShiftCalendarEngine.java`, `PayAndPointsEngine.java`):**
  - Renombrado el botón superior a **`Editar Turno`** (y `✓ Guardar Turno`), incorporando la fila de cambio de turno (**`Mañana`**, **`Tarde`**, **`Noche`**, **`Descanso`**) encima de las ausencias (`V`, `AP`, `BL`, `B`, `L`, `Quitar`).
  - **Pulsación larga (`dejar calcado`) en cualquier día del calendario:** abre un `BottomSheetDialog` cristal directo para ese día concreto con cambio de turno, ausencias y botón **«Restaurar cuadrante original»** en 1 toque.
  - Persistencia en `SharedPreferences` (`day_shift_overrides`) integrada en el calendario, tarjeta Hero, racha, Resumen mensual y cálculo en vivo de Pluses Brutos Estimados.

## v0.3.36 (build 46) — 2026-12-03
- **Columna fija de `Puntos` en la tarjeta del Resumen (`MainActivity.java`):**
  - Añadida la 4.ª columna **`Puntos`** (`PayAndPointsEngine.formatPoints(pay.activePoints)`) siempre visible junto a `Sábados`, `Domingos` y `Festivos`, con ajuste tipográfico (`17sp` / `9.5sp`) para 360px y recálculo instantáneo al marcar o desmarcar ausencias.

## v0.3.35 (build 45) — 2026-12-03
- **Coherencia estética y laboral en festivos trasladados de domingo a lunes (`GijonHolidaysEngine.java`):**
  - Cuando un festivo fijo cae en domingo (como el 6 de diciembre de 2026) y se traslada al lunes siguiente, el domingo se muestra y cuenta como **Domingo** (rojo) y el lunes como **Festivo (traslado)** (dorado `★`), cuadrando la columna de domingos, el Resumen (`2 · 3 · 2`) y el importe exacto de pluses sin duplicar.

## v0.3.34 (build 44) — 2026-12-03
- **Armonía visual en el bloque económico (`activity_main.xml`, `MainActivity.java`):**
  - Unificado el fondo de `Pluses Brutos Estimados` al mismo cristal neutro *Liquid Glass* (`#301E293B` → `#200F172A`, borde `#4D94A3B8`) de las tarjetas superiores para adaptarse de forma natural al color dinámico de cualquier turno o ausencia, con textos en `#CBD5E1` / `#E2E8F0` y el total destacado en `#4ADE80`.

## v0.3.33 (build 43) — 2026-12-03
- **Rediseño premium del Resumen y bloque económico (`activity_main.xml`, `MainActivity.java`):**
  - Pastillas KPI convertidas en columnas equitativas a ancho completo con números grandes (`19sp`), separadores verticales tenues y degradado cristal (`Mañanas | Tardes | [Noches |] Descanso` y `Sábados | Domingos | Festivos`).
  - Bloque económico estilo tarjeta bancaria *Liquid Glass*: degradado esmeralda profundo, total protagonista (`22sp`), mini-barra proporcional de reparto de colores (`5dp`), desglose alineado en 2 columnas con importes en negrita a la derecha y pastilla `Tarifas aplicadas ⓘ`.

## v0.3.32 (build 42) — 2026-12-03
- **Dos pastillas a ancho completo en el Resumen (`MainActivity.java`):**
  - Fila 1 (100 % ancho): **`Mañanas · Tardes · [Noches ·] Descanso`** con cifras y palabras completas en sus colores del calendario.
  - Fila 2 (100 % ancho, debajo): **`Sábados · Domingos · Festivos`** con cifras y palabras completas en naranja, rojo y dorado.

## v0.3.31 (build 41) — 2026-12-03
- **Resumen ultra-compacto en 1 sola fila de 2 tarjetas (`MainActivity.java`):**
  - Fusionadas `Mañanas`, `Tardes`, *(Noches en 3T)* y `Descanso` en una única tarjeta multicolor (`M · T · [N ·] D`) al 50 % junto a la tarjeta tricolor `Sáb · Dom · Fest`, eliminando la segunda fila KPI para que el bloque económico de Pluses Brutos suba y sea visible al instante.

## v0.3.30 (build 40) — 2026-12-03
- **Resumen unificado, tarjeta tricolor `Sáb · Dom · Fest` y sábado como festivo completo en la prueba de Diciembre (`activity_main.xml`, `MainActivity.java`, `ShiftCalendarEngine.java`, `PayAndPointsEngine.java`):**
  - Eliminadas las pastillas `Mes` y `Año` en el encabezado del resumen (siempre sincronizado con el mes visible).
  - Fusionadas las tarjetas de `Sábados` y `Fest./Dom.` en una única tarjeta tricolor `Sáb · Dom · Fest` con los 3 colores del calendario (`#FF9100` Sábado, `#FF1744` Domingo, `#FDE047` Festivo).
  - En la prueba de **Diciembre 2026** (y a partir de 2027), el sábado se calcula y muestra como **festivo completo** (`48,74 €` provisional a la espera de las cuantías oficiales de 2027), reflejado también en el panel de **Tarifas aplicadas ⓘ**.

## v0.3.29 (build 39) — 2026-12-03
- **Limpieza bajo el calendario (`activity_main.xml`, `MainActivity.java`):**
  - Eliminada la línea amarilla `tv_points_hint` (`✦ Días dorados con puntos...`) que se recortaba en pantallas móviles, dando más aire vertical y dejando visible la tarjeta de detalle del día seleccionado.

## v0.3.28 (build 38) — 2026-12-02
- **Unificación de color en botón `Hoy` (`activity_main.xml`):**
  - Cambiado `btn_today` de `@color/accent_sky` a `@color/text_primary` (blanco), quedando totalmente armonizado con `Turno ▾` y `Editar Ausencias` y con máximo contraste sobre cualquier fondo dinámico.

## v0.3.27 (build 37) — 2026-12-02
- **Cabecera refinada: subtítulo en blanco limpio e insignia circular dorada (`activity_main.xml`):**
  - Cambiado el color de la línea de versión/turno (`tv_version`) de gris apagado a blanco limpio (`#F1F5F9`) para máxima legibilidad sobre el fondo atmosférico.
  - Integrado el escudo de la cabecera en una insignia circular *Liquid Glass* (`MaterialCardView` `32dp × 32dp`, `cardCornerRadius="16dp"`, `scaleType="centerCrop"`) con borde fino dorado (`#B3FACC15`, `1.2dp`), eliminando el aspecto de cuadrado plano.

## v0.3.26 (build 36) — 2026-12-02
- **Colores de números unificados en Sábados, Domingos y Festivos (`MainActivity.java`):**
  - Unificada la paleta de números en toda la cuadrícula (tanto en días de trabajo `M`/`T`/`N` como en días de descanso `D` con fondo blanco): Sábados `#FF9100`, Domingos `#FF1744` y Festivos `★` `#FDE047` (con sombra oscura sutil sobre blanco para garantizar máxima legibilidad).

## v0.3.25 (build 35) — 2026-12-02
- **Festivos respetan el color de fondo del turno trabajado (`MainActivity.java`):**
  - Eliminada la sobrescritura ámbar (`#3DFACC15`) en `getShiftBgColor()` para que los festivos trabajados (`M`, `T`, `N`) conserven íntegro el color de fondo de su turno y no desorienten visualmente, manteniéndose destacados con el número + estrella dorada (`★` en `#FDE047` con sombra) y el borde dorado (`#FACC15`).

## v0.3.24 (build 34) — 2026-12-02
- **Icono oficial definitivo de Gijón y su Policía Local con el Elogio del Horizonte (`ic_launcher_gijon.png`, `ic_gijon_badge.png`, `activity_main.xml`):**
  - Escudo policial *Liquid Glass* azul marino con borde metálico dorado, franja ajedrezada azul cielo/blanca, detalle rojo y blanco de Gijón y el **Elogio del Horizonte** sobre el Cantábrico, aplicado tanto en el icono del lanzador (`512×512` con zona segura adaptativa) como en el emblema junto al título `CalendarioDeTurno Gijón`.

## v0.3.23 (build 33) — 2026-12-02
- **Identidad 100 % Cuadrante Policía Local de Gijón (`ic_launcher_fg.xml`, `ic_police_badge.xml`, `activity_main.xml`):**
  - Nuevo icono vectorial afilado de **Cuadrante de Turnos de Gijón**: calendario *Liquid Glass* con cabecera de la **bandera de Gijón** (blanco con bordura roja carmesí `#E11D48`), cuadrícula con los colores reales de vuestros turnos (`M` azul cielo, `T` verde, `N` azul marino, `D` blanco) y placa policial dorada/azul en la esquina inferior derecha.
  - Mini-bandera de Gijón (`24dp × 16dp`) junto al título `CalendarioDeTurno Gijón`.

## v0.3.22 (build 32) — 2026-12-02
- **Nuevo icono ilustrado policial de Gijón con Don Pelayo y la Cruz de la Victoria (`ic_launcher_pelayo.png`, `mipmap-anydpi-v26`):**
  - Generado icono adaptativo de alta definición (`512×512`) con escudo heráldico policial azul marino, borde metálico dorado, franja ajedrezada azul cielo y emblema dorado de **Don Pelayo alzando la Cruz de la Victoria** en el centro.

## v0.3.21 (build 31) — 2026-12-02
- **Escudo policial junto al título y nuevo icono policial de la app (`ic_police_badge.xml`, `ic_launcher_fg.xml`, `activity_main.xml`):**
  - Añadido escudo policial vectorial propio (`22dp`, azul policial + borde dorado + estrella dorada) a la derecha de `CalendarioDeTurno Gijón`.
  - Rediseñado el icono del lanzador (`ic_launcher_fg.xml`) con escudo policial estilizado de borde dorado, detalle ajedrezado azul cielo y mini-calendario con estrella dorada sobre fondo marino profundo.

## v0.3.20 (build 30) — 2026-12-02
- **Borde coral vivo en `HOY` y ausencias integradas en la ecuación de racha/cuenta atrás (`MainActivity.java`):**
  - Borde de la celda **`HOY`** unificado a **coral/fucsia vivo (`#F43F5E`, `3dp`)** sobre todos los turnos para que jamás se confunda con las celdas blancas de Descanso (`D`) adyacentes.
  - Nueva ecuación real de racha (`computeEffectiveStreakText`): cualquier ausencia (`V`, `AP`, `BL`, `B`, `L`) cuenta como día libre efectivo, calculando los días reales hasta volver a trabajar (saltando descansos + vacaciones/ausencias encadenadas) o hasta el próximo día libre/ausencia.

## v0.3.19 (build 29) — 2026-12-02
- **Aurora Líquida viva y visible + color propio de cada ausencia en fondo y tarjeta Hero (`AmbientParticlesView.java`, `MainActivity.java`):**
  - Incrementada la luminosidad (`alpha 120–145`), amplitud de barrido y fluidez de movimiento de los 3 halos de la **Aurora Líquida** para que el fondo vivo se aprecie al instante.
  - Al seleccionar un día con ausencia (`V` dorado, `AP` naranja, `BL` rojo, `B` rosa/fucsia, `L` morado), tanto la tarjeta Hero como el degradado del fondo y la aurora adoptan el color propio de esa ausencia.

## v0.3.18 (build 28) — 2026-12-02
- **Aurora Líquida de fondo, KPIs más compactos y textos naturales en tarjeta Hero (`AmbientParticlesView.java`, `MainActivity.java`):**
  - Sustituidas las motas flotantes por una animación propia de **Aurora / Nebulosa Líquida** (3 halos difusos en movimiento lento tipo *mesh gradient* vivo, tintados en 2 tonos según el turno activo `M`, `T`, `N`, `D`), bien diferenciada de MeteoAstur Lode.
  - Compactadas las tarjetas KPI del Resumen (`paddingVertical 6dp`, número `16sp`, etiqueta `10sp`) para ganar limpieza y subir el bloque económico.
  - Textos naturales en la tarjeta Hero encima del calendario: **`De mañanas`**, **`De tardes`**, **`De noches`** y **`De descanso`**.

## v0.3.17 (build 27) — 2026-12-02
- **Botón `Hoy` sin scroll, título `CalendarioDeTurno Gijón` y partículas flotantes atmosféricas (`AmbientParticlesView.java`, `activity_main.xml`, `MainActivity.java`):**
  - Eliminado el desplazamiento automático hacia abajo al pulsar **`Hoy`** (se mantiene arriba del todo con el punto verde y el destello en la celda de hoy).
  - Título actualizado a **`CalendarioDeTurno Gijón`**: `CalendarioDeTurno` en degradado Policía Local (azul `#38BDF8` → blanco → dorado `#FACC15`) y **`Gijón`** en colores de la bandera de Gijón (rojo `#FF1744` y blanco `#FFFFFF`).
  - Añadida capa ligera **`AmbientParticlesView`** detrás del contenido con motas de luz flotantes tintadas según el turno activo (`M`, `T`, `N`, `D`), pausada automáticamente en `onPause()`.

## v0.3.16 (build 26) — 2026-12-02
- **Tarjeta Hero reactiva al día seleccionado y fondo de Descanso más claro (`MainActivity.java`):**
  - Al pulsar cualquier día del calendario, la tarjeta Hero y el fondo atmosférico se actualizan en vivo con ese día (fecha, turno, ausencia y racha) cambiando el punto indicador de **verde** (Hoy) a **rojo (`#FF1744`)** (otro día); pulsar **`Hoy`** devuelve al día actual con punto verde.
  - Aclarado el degradado atmosférico de **Descanso (`D`)** (`#64748B` → `#334155` → `#1E293B`) para una sensación más despejada y luminosa sin perder contraste.

## v0.3.15 (build 25) — 2026-12-02
- **Táctil corregido, botón `Turno ▾`, título Policía Local de Gijón y fondo dinámico (`activity_main.xml`, `MainActivity.java`):**
  - **Háptica corregida en todos los botones:** Uso de `VIRTUAL_KEY` / `KEYBOARD_TAP` / `CONFIRM` con `FLAG_IGNORE_VIEW_SETTING` para garantizar respuesta táctil nítida también en `Turno` y `Hoy`.
  - **Botón `Turno ▾` limpio:** El botón superior muestra únicamente `Turno ▾` y el grupo activo (`3T · AN`, etc.) aparece discretamente en la línea de versión (`v0.3.15 · Gijón · 3T AN`).
  - **Título identidad Policía Local de Gijón:** Degradado elegante azul policial (`#38BDF8`) → blanco cristal (`#F8FAFC`) → dorado insignia (`#FACC15`) sobre `Calendario de Turnos`.
  - **Fondo atmosférico dinámico según turno de hoy:** El fondo de la pantalla se adapta suavemente al turno actual (`M` azul cielo profundo, `T` esmeralda profundo, `N` azul marino nocturno, `D` pizarra perla luminoso) preservando el contraste de las tarjetas.

## v0.3.14 (build 24) — 2026-12-02
- **Respuesta háptica nativa (`HapticFeedbackConstants`) en toda la interfaz (`MainActivity.java`):**
  - *Tick* sutil (`CLOCK_TICK`) al pulsar botones superiores, flechas de mes, pestañas `Mes / Año`, selector de grupo, clases de ausencia y días en vista normal.
  - Toque táctil nítido (`KEYBOARD_TAP`) al marcar o retirar ausencias (`V`, `AP`, `BL`, `B`, `L`) sobre los días en modo edición.
  - Toque de confirmación (`CONFIRM`) al pulsar **`✓ Guardar Ausencias`**.
  - Cero permisos adicionales y respeto automático a la configuración de vibración del sistema Android.

## v0.3.13 (build 23) — 2026-12-02
- **Efecto `GyroGlass` nativo reactivo al movimiento del móvil (`GyroGlassController.java`, `MainActivity.java`, `activity_main.xml`):**
  - Eliminado el barrido automático (`hero_shimmer_view`) de `v0.3.12`.
  - Implementado **`GyroGlassController`** usando `SensorManager` (`TYPE_GRAVITY` / `TYPE_ACCELEROMETER`, suavizado *lerp* y pausa automática en `onPause()`), que desplaza un reflejo especular y matiz cromático *Liquid Glass* (cielo ↔ lavanda) al inclinar el teléfono, inspirado directamente en `gyroGlass.js` de **MeteoAstur Lode**.
  - Aplicado al unísono sobre la tarjeta Hero de hoy (`card_hero_today`), los botones superiores (`Turnos`, `Hoy`, `Editar Ausencias`) y la tarjeta de detalle del día seleccionado (`tv_day_detail`).

## v0.3.12 (build 22) — 2026-12-02
- **Tarjeta Hero compacta estilo MeteoAstur Lode (`activity_main.xml`, `MainActivity.java`):**
  - Compactación ergonómica (~35 % menos de altura): `paddingVertical 9dp`, turno `19sp`, racha `11sp` y círculo `38dp`, liberando espacio vertical para el calendario.
  - **Efecto Marea Shimmer** (reflejo diagonal cristalino suave cada ~4,5 s) + **punto luminoso *live*** junto a `HOY · ...` + **respiración sutil** en el círculo del turno (`M`/`T`/`N`/`D`).
  - Integración de ausencias en la tarjeta de hoy: si hoy tiene ausencia marcada (`V`, `AP`, `BL`, `B`, `L`), la refleja en el título y en el círculo con su color propio.

## v0.3.11 (build 21) — 2026-12-02
- **Paleta refinada para Vacaciones (`V`) y Licencias (`L`) (`MainActivity.java`):**
  - **`V` (Vacaciones):** Amarillo dorado (`#F59E0B`) con texto oscuro (`#0F172A`) para máximo contraste y lectura nítida.
  - **`L` (Licencia):** Morado vivo (`#9333EA`) con texto blanco, evitando cualquier solapamiento visual con el azul de Mañanas (`M`).

## v0.3.10 (build 20) — 2026-12-02
- **Descanso pasa a `D` y nueva clase de ausencia `L` (Licencia) (`ShiftCalendarEngine.java`, `activity_main.xml`, `MainActivity.java`):**
  - Actualizado el código de turno de Descanso de `L` a **`D`** (`Descanso`) en cuadrícula, tarjeta Hero, detalle diario y leyenda (`● D Descanso`).
  - Añadida la clase **`L` (Licencia)** en la barra del editor de ausencias (`V` · `AP` · `BL` · `B` · `L` · `✕`) con color turquesa (`#0891B2`), manteniendo el descuento automático de puntos y tachado rojo en días puntuables.

## v0.3.9 (build 19) — 2026-12-02
- **Editor interactivo de Ausencias (`V`, `AP`, `BL`, `B`) y bloqueo de toques accidentales (`activity_main.xml`, `MainActivity.java`):**
  - Añadido botón de ancho completo **`Editar Ausencias`** justo debajo de los botones de grupo de turnos y `Hoy`, que al activarse despliega la barra compacta de clases de ausencia (`V` Vacaciones, `AP` Asunto Propio, `BL` Baja Laboral, `B` Baja No Laboral y `✕` Quitar) y cambia el botón a **`✓ Guardar Ausencias`** (verde esmeralda).
  - Eliminado el desmarcado accidental al tocar días con puntos fuera del modo edición: en vista normal, tocar cualquier día solo muestra su detalle diario.
  - En modo edición, tocar cualquier día del calendario asigna o retira la ausencia seleccionada (persistida en `SharedPreferences` bajo `day_absences_map`, con migración automática de antiguos puntos desmarcados a `AP`), pintando una micro-pastilla con color distintivo por tipo sobre el fondo del turno original.
  - Los días con puntos marcados con cualquier ausencia detienen su latido, muestran su pastilla de puntos tachada en rojo vivo (`#FF1744`) y restan automáticamente esos puntos en el cálculo mensual/anual, manteniendo intactos los pluses de turno/festivo.

## v0.3.8 (build 18) — 2026-12-01
- **Días con puntos más visibles e interactivos (Opción A, `MainActivity.java`, `activity_main.xml`):**
  - Sustituido el texto plano diminuto (`8.5sp`) por una **mini-pastilla táctil** (`GradientDrawable`, esquinas `6dp`): dorada sólida (`#FACC15`) con texto oscuro en negrita (`#0F172A`) en días activos, y pastilla oscura translúcida (`#660F172A`) con texto gris claro y línea de tachado en rojo vivo (`#FF1744`) al desmarcar.
  - Añadido relieve táctil (`elevation 4dp`), borde dorado más nítido (`2.2dp`) y respiración suavizada (`scale 1.035`, `alpha 0.86`) en días puntuables activos.
  - Incorporada pista contextual compacta en 1 línea (`tv_points_hint`: *"👆 Toca un día dorado para marcar o desmarcar ausencia"*) visible únicamente en meses con días puntuables.

## v0.3.7 (build 17) — 2026-11-30
- **Contraste bicolor en puntos desmarcados (`MainActivity.java`):**
  - Al desmarcar un día puntuable, el texto (`1p` / `1.5p` / `2p`) pasa a gris claro (`#CBD5E1`) con sombra sutil y se dibuja encima una línea de tachado horizontal en **rojo vivo (`#FF1744`, `1.5dp`)** mediante `onDraw` personalizado, logrando máximo contraste sobre cualquier color de turno.

## v0.3.6 (build 16) — 2026-11-30
- **Aviso visible de actualización pendiente + puntos desmarcados tachados en rojo (`AppUpdateManager.java`, `MainActivity.java`):**
  - Cuando existe una nueva versión en GitHub (incluso tras pulsar *«Más tarde»*), la línea de versión bajo *«Calendario de Turnos»* muestra en rojo **`● Actualización disponible`** (`#FF5252`) para que el usuario sepa al instante dónde pulsar para actualizar.
  - Días con puntos desmarcados: restaurado el diseño limpio sin `✕` ni pastilla, manteniendo el texto (`1p` / `1.5p` / `2p`) **tachado en rojo vivo (`#FF5252`)** con sombra oscura para máximo contraste sobre verde y azul.

## v0.3.5 (build 15) — 2026-11-30
- **Micro-pastilla roja de ausencia en días con puntos desmarcados (`MainActivity.java`):**
  - Sustituido el texto gris tachado (poco legible sobre verde/azul) por una micro-pastilla roja (`#DC2626`) con texto blanco nítido `✕1p` / `✕1.5p` / `✕2p` (`7.5sp`, `maxLines = 1`, `paddingH = 3dp`), borde rojo coral (`#F87171`) y ligera atenuación (`alpha 0.78`) en la celda para distinguir de un vistazo los días descartados frente a los activos (dorados).

## v0.3.4 (build 14) — 2026-11-30
- **Auto-actualizador desde GitHub Releases (`AppUpdateManager.java`, `bottom_sheet_update.xml`, `AndroidManifest.xml`, `file_paths.xml`, `MainActivity.java`):**
  - Añadidos permisos `INTERNET` y `REQUEST_INSTALL_PACKAGES` + `FileProvider` (`${applicationId}.fileprovider`) para distribución directa por APK a los compañeros de Gijón.
  - Chequeo automático en segundo plano al abrir la app contra `https://api.github.com/repos/zeustata/calendario-turnos/releases/latest` (comparación semántica contra `BuildConfig.VERSION_NAME`, con enfriamiento de 24 h si el usuario pulsa *«Más tarde»*).
  - Chequeo manual disponible pulsando directamente sobre el texto de versión (`v0.3.4 · Gijón`).
  - Diálogo *Liquid Glass* con notas del Release, barra de progreso real de descarga en caché interna (`updates/calendario-turnos-update.apk`) y apertura directa del instalador nativo de Android (gestionando el permiso de *orígenes desconocidos* en Android 8+).
  - **Regla de prueba previa:** Antes de subir cualquier mejora a GitHub/Release, Lendo prueba primero el APK en su teléfono mediante su buzón de Telegram.

## v0.3.3 (build 13) — 2026-11-30
- **Infraestructura de tarifas por año + panel transparente «Tarifas aplicadas» (`PayAndPointsEngine.java`, `bottom_sheet_rates.xml`, `MainActivity.java`):**
  - Centralizada la tabla `YearRates` por año (`getRatesForYear`), lista para actualizar en 1 línea las cifras oficiales de 2027 (ya incluye sábado como festivo completo desde 01/01/2027).
  - Al pulsar la tarjeta de «Pluses brutos estimados», se abre un `BottomSheetDialog` cristal mostrando las tarifas exactas aplicadas al año en pantalla y la nota legal/provisional correspondiente.

## v0.3.2 (build 12) — 2026-11-30
- **Micro-ajuste anti-desborde en 360px (`MainActivity.java`):**
  - Cuando **Hoy** coincide con un día con puntos, la etiqueta inferior muestra limpiamente `1p` / `1.5p` / `2p` (sin el prefijo `HOY·`), dejando el protagonismo de hoy al borde grueso `3dp` blanco para evitar cualquier apriete horizontal en pantallas estrechas.

## v0.3.1 (build 11) — 2026-11-30
- **Celda HOY destacada y botón «Hoy» con respuesta visual (`MainActivity.java`):**
  - Prioridad máxima de borde para `isToday` (`3dp` blanco puro en celdas de color y `#F43F5E` en Descanso blanco) + etiqueta `HOY` visible dentro de la celda.
  - Botón superior `Hoy` ahora hace scroll suave al calendario y dispara un rebote/destello rápido (`ObjectAnimator` 420ms) sobre la celda de hoy para confirmar visualmente la acción incluso estando ya en el mes actual.

## v0.3.0 (build 10) — 2026-11-30
- **Módulo económico de pluses brutos + prueba ficticia de puntos en Diciembre 2026 (`PayAndPointsEngine.java`, `MainActivity.java`, `activity_main.xml`):**
  - **Cálculo de pluses brutos (`Mes / Año`):** Festivos/Domingos (`48,74 €`), Sábados (`24,37 €` en 2026 · `48,74 €` desde 2027), Tardes (`15,84 €`), Noches (`31,68 €`) y Productividad por puntos (`15,00 €`/pto).
  - **Prueba ficticia Diciembre 2026:** `2p` (24, 25, 31 dic), `1.5p` (domingos y festivos dic) y `1p` (sábados dic) únicamente en días trabajados por el grupo activo.
  - **Animación de respiración y toque interactivo:** Las celdas con puntos activos muestran borde dorado, etiqueta (`1p`, `1.5p`, `2p`) y pulso suave (`ObjectAnimator` escala/alpha). Al pulsar un día con puntos se desmarca/reactiva (persistido en `SharedPreferences`), deteniendo la respiración, tachando los puntos y restando **únicamente** el importe de puntos en el resumen mensual/anual.

## v0.2.7 (build 9) — 2026-11-30
- **Máxima viveza y recorte en números de Sábados y Domingos (`MainActivity.java`):**
  - Saturación máxima en celdas de color y cabecera: Domingos `#FF1744` y Sábados `#FF9100`.
  - Tamaño subido a `12.5sp` en negrita y sombra sutil de contraste (`setShadowLayer`) sobre las celdas de color para que no se apaguen sobre el azul claro y el verde.

## v0.2.6 (build 8) — 2026-11-30
- **Contraste de sábados y domingos en el calendario (`MainActivity.java`):**
  - **Domingos (`D` + números):** rojo vivo (`#FF5252` sobre celdas de color y `#DC2626` sobre Descanso blanco) en negrita.
  - **Sábados (`S` + números):** naranja vivo (`#FB923C` sobre celdas de color y `#EA580C` sobre Descanso blanco) en negrita.
  - **Festivos:** conservados con amarillo y estrella `★`.

## v0.2.5 (build 7) — 2026-11-30
- **Colores más vivos para Mañanas y Tardes:**
  - **Mañanas (M):** Subida de intensidad en celdas (`#B30EA5E9`, 70 % opacidad con letra blanca `#FFFFFF`), Hero (`bg_hero_sky.xml` con `#BF0284C7`) y KPI (`#590EA5E9`).
  - **Tardes (T):** Subida de intensidad en celdas (`#B316A34A`, 70 % opacidad con letra blanca `#FFFFFF`), Hero (`bg_hero_emerald.xml` con `#BF15803D`) y KPI (`#5916A34A`).
  - **Noches (N) y Descanso (L):** Conservados sin cambios.

## v0.2.4 (build 6) — 2026-11-30
- **Blanco real de alto contraste para Descanso (`L`):**
  - Sustituido el blanco semitransparente (`#2EFFFFFF`, que se veía gris oscuro sobre el fondo marino) por blanco sólido luminoso (`#F1F5F9` en celdas, `#E2E8F0` en KPI y degradado `#F8FAFC` → `#CBD5E1` en `bg_hero_white.xml`).
  - Texto oscuro de alto contraste (`#0F172A` / `#334155`) sobre las superficies blancas de Descanso (domingos `#DC2626` y festivos `#B45309`).

## v0.2.3 (build 5) — 2026-11-29
- **Navegación mensual armoniosa (`activity_main.xml`):**
  - Sustituidos los antiguos triángulos de texto `◀` / `▶` por botones circulares *Liquid Glass* (`bg_nav_circle.xml`, `36dp × 36dp` con efecto *ripple* circular) e iconos vectoriales finos con extremos redondeados (`ic_chevron_left.xml` e `ic_chevron_right.xml`).

## v0.2.2 (build 4) — 2026-11-29
- **Nueva paleta de colores de turnos unificada en toda la app (Ley 14):**
  - **Mañana (M):** Azul claro (`#38BDF8` / `#7DD3FC`, fondo `bg_hero_sky`).
  - **Tarde (T):** Verde (`#22C55E` / `#4ADE80`, fondo `bg_hero_emerald`).
  - **Noche (N):** Azul oscuro (`#1E3A8A` / `#2563EB` / `#60A5FA`, nuevo fondo `bg_hero_navy`).
  - **Descanso (L):** Blanco (`#FFFFFF` / cristal blanco `#2EFFFFFF`, nuevo fondo `bg_hero_white`).
  - Aplicado de forma coherente en tarjeta Hero, celdas del calendario, tarjetas KPI (etiqueta actualizada a *Descanso*) y puntos de color de la leyenda (`SpannableString` en `tv_legend`).

## v0.2.1 (build 3) — 2026-11-29
- **Corrección visual en dispositivo real (Android 15/16 · `targetSdk 36`):**
  - **Safe Area (`WindowInsetsCompat`):** Habilitado `WindowCompat.setDecorFitsSystemWindows(getWindow(), false)`, iconos claros en barras del sistema (`WindowInsetsControllerCompat`) y listener de `systemBars | displayCutout` sobre `ScrollView#root_scroll` con `android:clipToPadding="false"`, eliminando el solapamiento del título con la barra de estado.
  - **Cabecera anti-desborde en 360px (`activity_main.xml`):** Título principal `"Calendario de Turnos"` en una línea superior con `autoSizeTextType="uniform"` y fila secundaria dedicada 50%/50% para `btn_group_selector` y `btn_today`.
  - **Centrado en celdas y KPIs (`MainActivity.java`):** Asignado `LayoutParams(WRAP_CONTENT, WRAP_CONTENT)` y `Gravity.CENTER` a `tvDay`, `tvShift`, `tvVal` y `tvLbl` para evitar alineación pegada al borde izquierdo.
  - **Anti-viudas y 1 línea:** Compactado el texto de racha (`"Día X/Y · Turno en N días"`), detalle diario (`"EEEE, d MMM yyyy · Turno"`), leyenda inferior con `★&#160;Festivo` y `autoSizeTextType="uniform"` (`8sp..10sp`) en 1 fila, y `tv_stats_title` (`11sp..14sp`, `maxLines="1"`).

## v0.2.0 (build 2) — 2026-11-29
- **Rediseño Premium Liquid Glass:**
  - **Tarjeta Hero «Tu turno de hoy»:** degradado cristal con color dinámico según el turno (ámbar Mañana, cielo Tarde, índigo Noche, esmeralda Libre), badge circular, indicador de racha (*«Día X de 6»*) y cuenta atrás al próximo cambio (`ShiftCalendarEngine.getStreakInfo`).
  - **Selector de grupo en `BottomSheetDialog` cristal** (`bottom_sheet_groups.xml`) con chips agrupados en *2 Turnos* y *3 Turnos* (reemplaza el `AlertDialog` nativo).
  - **Calendario táctil:** gesto deslizar izquierda/derecha para pasar de mes (`GestureDetector`), festivos marcados con `★` dorada y leyenda compacta en 1 fila.
  - **Tarjetas KPI de métricas con selector `Mes / Año`:** pastillas individuales con número grande y color propio (Mañanas, Tardes, Noches, Libres, Sábados, Festivos/Dom).

## v0.1.0 (build 1) — 2026-11-29
- **Nacimiento de la app nativa independiente (`com.zeustata.calendarioturnos`):** Rescatado el módulo de Calendario de Turnos desde `Portal_Policia_Gijon` como proyecto Android nativo 100 % offline, preparado para recibir las novedades del próximo año.
- **Motores portados:**
  - `GijonHolidaysEngine.java`: festivos fijos nacionales, Asturias y Gijón + traslados de domingo a lunes + Pascua (Jueves Santo, Viernes Santo, Martes de Carnaval / Antroxu).
  - `ShiftCalendarEngine.java`: 10 grupos completos (`2 Turnos AN/BN/AP/BP` ciclo 24 días y `3 Turnos AN/BN/CN/AP/BP/CP` ciclo 36 días) con contadores mensuales y anuales (Mañanas, Tardes, Noches, Sábados trabajados, Festivos/Domingos trabajados).
- **Interfaz inicial (`MainActivity`):** Acabado oscuro *Liquid Glass*, selector de grupo guardado en `SharedPreferences`, navegación mensual + botón «Hoy», cuadrícula mensual con colores diferenciados por turno y festivos marcados, y tarjetas de resumen mensual y anual.


## Hito v0.4.10 (build 57 · 2026-12-13) — Eliminación de Puntos Ficticios de Diciembre 2026
- **Motor de puntos (`PayAndPointsEngine.java`):** eliminados los puntos ficticios de prueba de diciembre de 2026 (`getPointsForDate` devuelve `0.0` hasta incorporar el calendario oficial de puntos con resolución legible).
- **Entrega OTA + Telegram:** compilado `CalendarioDeTurno_Gijon_v0.4.10.apk`, publicado en GitHub Release `v0.4.10` y enviado al buzón de Telegram.


## Hito v0.4.11 (build 58 · 2026-12-13) — Tarifas 2027 y Regla Oficial de Medios Festivos en Noches (3 Turnos)
- **Tarifas brutas 2027 activadas (`PayAndPointsEngine.java`):**
  - Festivo completo (Sábado, Domingo y Festivo): **`51,19 €`** *(antes 48,74 €)*
  - Medio festivo (noches con solo 1 h festiva): **`25,59 €`** *(antes 24,37 €)*
  - Plus de Tarde: **`16,63 €`** *(antes 15,84 €)*
  - Plus de Noche: **`33,27 €`** *(antes 31,68 €)*
  - Año 2026 conservado con sus tarifas originales (`48,74 €` / `24,37 €` / `15,84 €` / `31,68 €`).
- **Regla exacta de Noches en 3 turnos (desde 01/01/2027, confirmada por Adrián):**
  - *«El medio festivo es cuando haces solo 1 hora festiva y las otras siete son normales»* (turno 23:00–07:00).
  - Si el día siguiente (`00:00–07:00`, 7 horas) es Sábado, Domingo o Festivo (ej. Noche de Viernes, víspera de festivo, Noche de Sábado) → **Festivo completo (`51,19 €`)** + Plus Noche (`33,27 €`).
  - Si solo el día de entrada (`23:00–00:00`, 1 hora) es Sábado, Domingo o Festivo y el día siguiente es laborable (ej. Noche de Domingo → Lunes laborable, o Noche de Festivo → laborable) → **Medio festivo (`25,59 €`)** + Plus Noche (`33,27 €`).
  - En **2 turnos (Mañana / Tarde)**, Sábados, Domingos y Festivos computan siempre como **Festivo completo (`51,19 €`)**.
- **Panel de Productividades aplicadas (`MainActivity.java`):** actualizado para mostrar las tarifas reales de 2027, la línea de *Medio festivo (noches 1 h festiva)* y la nota explicativa correspondiente.
- **Entrega OTA + Telegram:** compilado `CalendarioDeTurno_Gijon_v0.4.11.apk`, publicado en GitHub Release `v0.4.11` y enviado al buzón de Telegram (versión enviada al mando para revisión).
- **Nota técnica sobre contadores vs importe en 3 turnos (2027):**
  - El bloque económico (`Pluses Brutos Estimados`) calcula al céntimo la regla de horas de noches partidas (viernes noche / víspera = `+51,19 €`; domingo noche / festivo → laborable = `+25,59 €`; incluso 31 dic noche → 1 ene = `+51,19 €`).
  - La tarjeta superior (`Sábados | Domingos | Festivos`) cuenta días naturales trabajados; por tanto, si el mando revisa cuentas a mano en 3 turnos, el importe exacto de referencia es el de `Pluses Brutos Estimados`.
  - **Mejora visual opcional (en espera de feedback del mando):** mostrar `· ½ Festivo (25,59 €)` en el detalle del día seleccionado y una línea propia `Medios festivos (N)` en el desglose económico cuando haya al menos 1 medio festivo en el mes.
- **Pendiente:** incorporar el cuadro oficial definitivo de **puntos** de 2027 (con resolución legible) y los importes oficiales de **Refuerzos** cuando se confirmen.


## Hito v0.4.11 (build 58 · 2026-12-13) — Tarifas Oficiales 2027 y Regla Exacta de Noches / Medios Festivos (2026 y 2027+)
- **Motor económico (`PayAndPointsEngine.java`):**
  - Tarifas 2027 confirmadas: Festivo completo `51,19 €`, Medio festivo `25,59 €`, Tarde `16,63 €`, Noche `33,27 €`.
  - Regla exacta de noches (23:00–07:00) aplicada tanto a **2026** como a **2027+**:
    - En **2027+**: viernes noche, sábado noche y víspera de festivo noche = festivo completo (`51,19 €`); domingo noche y festivo noche (si el día siguiente es laborable) = medio festivo (`25,59 €`).
    - En **2026**: viernes noche = medio festivo (`24,37 €`), sábado noche / víspera festivo = festivo completo (`48,74 €`), domingo/festivo noche = medio festivo (`24,37 €`).
- **Entrega OTA + Telegram:** compilado `CalendarioDeTurno_Gijon_v0.4.11.apk`, publicado en GitHub Release `v0.4.11` y enviado al buzón de Telegram.


## Hito v0.4.13 (build 60 · 2026-12-13) — Contadores Decimales de Medios Festivos (ej. 3,5 Domingos) en Tarjeta KPI
- **Desglose real en `PayAndPointsEngine.java` + `MainActivity.java`:** añadidos `effectiveSaturdays`, `effectiveSundays` y `effectiveHolidays` (y `formatCount`) para que la tarjeta KPI muestre exactamente los medios festivos de 3 turnos (ej. `3,5` domingos en enero, `2,5` en febrero, más viernes noche como sábado).
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.13` y enviado `CalendarioDeTurno_Gijon_v0.4.13.apk` a Telegram.


## Hito v0.4.14 (build 61 · 2026-12-14) — Patrón 29-S (Marco Dorado), Dobles Festivos (★★) y Distinción Visual de Noches
- **Calendario de festivos (`GijonHolidaysEngine.java`):**
  - Añadidos **29 de septiembre (San Miguel — Patrón Policía Local)**, **24 de diciembre (Nochebuena)** y **31 de diciembre (Nochevieja)** como festivos oficiales.
  - Añadido `isDoubleHoliday(LocalDate)` para **25 de diciembre (Navidad)** y **1 de enero (Año Nuevo)**.
- **Motor económico (`PayAndPointsEngine.java`):**
  - **25 dic y 1 ene (M/T)** y **noches víspera (24 dic y 31 dic)** computan como **doble festivo (`2,0` = `102,38 €` en 2027)**.
  - **Noches salientes (25 dic noche y 1 ene noche)** computan como mitad de doble festivo = **`1,0` festivo (`51,19 €` en 2027)**.
- **Distinción visual en cuadrante sin alterar geometría (`MainActivity.java`):**
  - **29 sep (Patrón):** marco dorado brillante (`2.4dp`, `#FACC15`).
  - **Dobles festivos (25 dic, 1 ene y noches 24/31 dic):** dos estrellitas **`★★`**.
  - **Viernes noche / víspera de festivo noche (1,0):** número y borde en **naranja ámbar (`#FF9100`)**.
  - **Domingo noche / festivo noche (0,5):** indicador **`½`** y borde en **coral suave (`#FB7185`)**.


## Hito v0.4.15 (build 62 · 2026-12-14) — Festivos Unificados 2027, Insignias Bajo el Número (★/★★/★½/🛡️) y Patrón 29-S Destacado
- **Tarjeta KPI unificada en 2027+ (`MainActivity.java`):** en años >= 2027 (donde sábados, domingos y festivos valen todos `51,19 €`), la fila inferior se simplifica a 2 columnas limpias al 50 %: **`Festivos`** (suma total, ej. `4,5`) y **`Puntos`**. En 2026 se mantiene el desglose de 4 columnas.
- **Cero desborde en celdas (`MainActivity.java`):** el número del día se muestra limpio arriba y las insignias (`★`, `★★`, `★½`, `½`, `🛡️`) pasan a una micro-línea intermedia (`8.5sp`) entre el número y la letra del turno (`M/T/N/D`), evitando saltos de línea como el `25★★`.
- **Día del Patrón (29-S):** degradado dorado-policial en el fondo de la celda, marco dorado grueso (`2.8dp`) e insignia `🛡️`.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.15` y enviado `CalendarioDeTurno_Gijon_v0.4.15.apk` a Telegram.


## Hito v0.4.16 (build 63 · 2026-12-14) — Desglose Táctil Día a Día en Tarjeta «Festivos ⓘ | Puntos»
- **Tarjeta táctil (`MainActivity.java` + `PayAndPointsEngine.java`):** al tocar la tarjeta `Festivos ⓘ | Puntos`, se abre un BottomSheet *Liquid Glass* con el resumen de Sábados efectivos, Domingos efectivos, Festivos/Dobles/Patrón, Puntos y el listado exacto **día a día** de cada jornada que suma (`1,0`, `0,5` o `2,0`, incluyendo viernes noche y vísperas).
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.16` y enviado `CalendarioDeTurno_Gijon_v0.4.16.apk` a Telegram.


## Hito v0.4.17 (build 64 · 2026-12-14) — Zonas Táctiles Independientes («Festivos ⓘ» y «Puntos ⓘ»)
- **Separación táctil por columna (`MainActivity.java`):** `buildSegmentedKpiRow` admite listeners independientes por columna: pulsar **`Festivos ⓘ`** abre el desglose de festivos día a día y pulsar **`Puntos ⓘ`** abre su propio BottomSheet (`showPointsBreakdownSheet`) ya preparado para el futuro calendario oficial de puntos.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.17` y enviado `CalendarioDeTurno_Gijon_v0.4.17.apk` a Telegram.


## Hito v0.4.18 (build 65 · 2026-12-14) — Productividad Lineal (766,75 €), Variable Trimestral, Difuminado Pre-2027 y Toque Exacto en «Productividades aplicadas»
- **Productividad Lineal fija trimestral (`PayAndPointsEngine.java`, `MainActivity.java`):** `766,75 €` brutos en **Enero, Abril, Julio y Octubre desde el 01/01/2027** (incluido enero 2027).
- **Productividad Variable trimestral (maquinaria lista):** en vigor desde el `01/01/2027`, con cobro en **Abril (T1), Julio (T2), Octubre (T3)** desde 2027 y **Enero (T4)** desde 2028 (sin cobro en enero 2027). Etiqueta limpia `Productividad Variable` y desglose trimestral en `Puntos ⓘ`.
- **Blindaje visual pre-2027:** meses anteriores al `01/01/2027` muestran la tarjeta de pluses difuminada (`alpha = 0.45f`) con el aviso `⚠️ Cálculo oficial activo desde 01/01/2027`.
- **Toque limpio en `tvPayBreakdown`:** el diálogo de *Productividades aplicadas* se abre ahora únicamente al pulsar en **«Productividades aplicadas · Ver»** y no en toda la tarjeta.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.18` y enviado `CalendarioDeTurno_Gijon_v0.4.18.apk` a Telegram.


## Hito v0.4.19 (build 66 · 2026-12-14) — Fix Clic Exacto en Pastilla «Productividades aplicadas · Ver ▾»
- **Fix XML + Listener (`activity_main.xml`, `MainActivity.java`):** asignado `android:id="@+id/btn_pay_rates_dropdown"` a la pastilla real «Productividades aplicadas · Ver ▾» (en lugar del `tv_pay_breakdown` oculto) para que solo esa pastilla abra el diálogo de tarifas.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.19` y enviado `CalendarioDeTurno_Gijon_v0.4.19.apk` a Telegram.


## Hito v0.4.20 (build 67 · 2026-12-14) — Diciembre 2026 Nítido (Tarifas 2026) y Aviso Histórico Orientativo
- **Visibilidad de tarjeta económica (`MainActivity.java`):** diciembre 2026 se muestra al 100 % nítido (con sus tarifas de 2026), y el difuminado (`alpha = 0.45f`) pasa a aplicarse únicamente de **noviembre 2026 hacia atrás** con el texto prudente **`ℹ️ Estimación orientativa · Histórico anterior`**.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.20` y enviado `CalendarioDeTurno_Gijon_v0.4.20.apk` a Telegram.


## Hito v0.4.21 (build 68 · 2026-12-14) — Verificador Automático de Actualizaciones OTA en `onResume()`
- **Chequeo al volver del segundo plano (`MainActivity.java`):** añadido `lastResumeUpdateCheckMs` con enfriamiento de 5 minutos en `onResume()` para que, aunque la app lleve horas o días abierta en segundo plano, compruebe automáticamente GitHub Releases y muestre el aviso OTA al volver a abrirla.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.4.21` y enviado `CalendarioDeTurno_Gijon_v0.4.21.apk` a Telegram.


## Hito v0.5.0 (build 69 · 2026-12-14) — Anuario Completo de 12 Meses y Exportación PDF A4 para Imprimir
- **Cabecera 50/50 (`activity_main.xml`):** dividido el botón inferior en **`✏️ Editar Turno`** y **`📆 Anuario`** (al 50 % cada uno, cero desborde en 360px).
- **Visor interactivo del Anuario (`MainActivity.java`):** vista a pantalla completa *Liquid Glass* con los 12 meses coloreados (`M/T/N/D`), festivos, 29-S Patrón dorado, totales anuales y selector **`◀ YYYY ▶`**.
- **Exportación PDF A4 vectorial (`AnnualPdfExporter.java`):** genera un PDF A4 en 1 sola hoja (cabecera policial azul marino/dorado, rejilla 3×4 meses, leyenda y totales anuales) y abre el selector nativo de compartir/imprimir mediante `FileProvider` (100 % offline, 0 permisos).
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.5.0` y enviado `CalendarioDeTurno_Gijon_v0.5.0.apk` a Telegram.


## Hito v0.5.1 (build 70 · 2026-12-14) — Anuario PDF Institucional Policía Local de Gijón
- **Diseño oficial de imprenta (`AnnualPdfExporter.java`):**
  - Cabecera azul marino con **franja de damero policial azul/blanco**, **escudo policial vectorial con estrella de 8 puntas dorada** y **pastilla dorada protagonista** con el Grupo de turno.
  - **Columnas de Sábado y Domingo sombreadas suavemente** dentro de cada mes + sombras sutiles en tarjetas y marco exterior A4.
  - Pie con totales anuales, **festivos clave de Gijón del año** (Antroxu, San Pedro, Día de Asturias, Patrón 29-S y Dobles) y leyenda visual con cuadritos de color.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.5.1` y enviado `CalendarioDeTurno_Gijon_v0.5.1.apk` a Telegram.


## Hito v0.5.2 (build 71 · 2026-12-14) — Escudo Real Policía Local de Gijón y Colores Exactos en Festivos/Sábados/Domingos del PDF
- **Escudo oficial (`res/drawable/escudo_policia_gijon.png`, `AnnualPdfExporter.java`):** incrustada la placa oficial real de la Policía Local de Gijón (Don Pelayo y corona) en medallón dorado en la cabecera del PDF.
- **Colores exactos de números en PDF:** festivos (dorado), domingos (rojo) y sábados (naranja) muestran siempre su color correcto tanto en días trabajados (`M/T/N`) como en descansos (`D`).
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.5.2` y enviado `CalendarioDeTurno_Gijon_v0.5.2.apk` a Telegram.


## Hito v0.5.3 (build 72 · 2026-12-14) — Icono Oficial con Escudo de la Policía Local de Gijón (Uso Interno OTA)
- **Icono adaptativo (`ic_launcher.xml`, `ic_launcher_round.xml`, `ic_launcher_escudo_fg.png`):** sustituido el icono del lanzador por el escudo oficial de la Policía Local de Gijón (Don Pelayo y corona) sobre azul policial `#1A5296` dentro de la zona segura adaptativa (`352px` en `512px`). *(Uso interno OTA; si algún día se publica en Play Store se sustituirá).*
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.5.3` y enviado `CalendarioDeTurno_Gijon_v0.5.3.apk` a Telegram.


## Hito v0.5.4 (build 73 · 2026-12-14) — Escudo Oficial Unificado en Cabecera de la App
- **Cabecera (`activity_main.xml`):** actualizado el medallón circular junto a «CalendarioDeTurno Gijón» para mostrar también `@drawable/escudo_policia_gijon` sobre `#1A5296`, unificando el escudo en el icono del escritorio, la cabecera interna y el PDF del Anuario.
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.5.4` y enviado `CalendarioDeTurno_Gijon_v0.5.4.apk` a Telegram.


## Hito v0.5.5 (build 74 · 2026-12-15) — Subida de Productividad Lineal a 785,50 € desde 2028
- **Motor económico (`PayAndPointsEngine.java`):** la Productividad Lineal fija trimestral (Ene, Abr, Jul, Oct) se mantiene en **`766,75 €`** en **2027** y sube automáticamente a **`785,50 €`** a partir del **`01/01/2028`** (`year >= 2028`).
- **Entrega OTA + Telegram:** publicada GitHub Release `v0.5.5` y enviado `CalendarioDeTurno_Gijon_v0.5.5.apk` a Telegram.

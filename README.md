# Presupuesto (Android + iOS)

App nativa de presupuesto con reparto por porcentaje y detección automática de gastos
leyendo las notificaciones de tu app del banco **(solo en Android — ver nota de iOS
más abajo)**.

Desde la versión 1.5 el proyecto es multiplataforma (Kotlin Multiplatform): toda la
lógica de negocio (categorías, gastos, deudas, metas, recurrentes, cuentas, el parser
de notificaciones, el CSV) vive una sola vez en el módulo `shared/` y la usan tanto la
app de Android (`app/`, Jetpack Compose) como la de iOS (`iosApp/`, SwiftUI).

```
presupuesto-app/
├── shared/    # Lógica de negocio + Room (Kotlin Multiplatform): Android + iOS
├── app/       # App Android (Jetpack Compose) — UI nomás, usa :shared
└── iosApp/    # App iOS (SwiftUI) — UI nomás, usa shared.xcframework
```

## ⚠️ Por qué iOS no detecta gastos solo (y qué hace en su lugar)

Apple no permite que ninguna app lea las notificaciones de otra app (ni siquiera las
del banco) — es una restricción de privacidad de iOS, no algo que se pueda resolver
con más código. Por eso **no existe** un equivalente a
`notification/BankNotificationListenerService.kt` para iOS. En su lugar, la versión de
iOS trae:

- **Entrada manual** (igual que el "pegar texto" que ya existía como respaldo en
  Android): pegás el texto de la notificación del banco y la app detecta el monto, el
  comercio y la categoría igual que siempre.
- **Un Atajo de Siri** ("Agregar gasto con Presupuesto"): para registrar uno rápido
  por voz o desde la app Atajos, sin abrir Presupuesto.
- **Recordatorios de pago** con notificaciones locales (deudas/recurrentes próximos a
  vencer), igual que el `WorkManager` de Android pero sin trabajo en segundo plano.

## Cómo abrir la app de Android

1. Abrí Android Studio → **File → Open** → seleccioná la carpeta del repo.
2. Esperá el "Gradle Sync" (la primera vez descarga Kotlin 2.1.20 / AGP 8.11 / Room
   2.8.4 — son los que usa también `:shared`).
3. Conectá tu celular por USB con depuración activada (o usá un emulador) y dale ▶ Run
   con el módulo `app` seleccionado.

Si alguna versión de librería queda vieja para tu Android Studio, dejá que el IDE te
sugiera la actualización — no afecta la lógica de la app.

## Cómo abrir la app de iOS

Hace falta una Mac con Xcode (no hay forma de compilar ni probar una app de iOS sin
una). Pasos:

1. Instalá [XcodeGen](https://github.com/yonaskolb/XcodeGen) una sola vez: `brew install xcodegen`.
2. Compilá el framework compartido (desde la raíz del repo):
   ```
   ./gradlew :shared:assembleSharedDebugXCFramework
   ```
3. Generá el proyecto de Xcode:
   ```
   cd iosApp && xcodegen generate
   ```
4. Abrí `iosApp/Presupuesto.xcodeproj`, elegí tu Team en **Signing & Capabilities** y
   dale ▶ Run en un simulador o tu iPhone.

Cada vez que cambies algo en `shared/` tenés que repetir el paso 2 (y volver a abrir o
hacer Clean Build Folder en Xcode) para que el framework se actualice.

## Firmar y distribuir la app de iOS desde GitHub Actions

El workflow `.github/workflows/build.yml` tiene un job `ios` que arma el `.ipa` en
cada push a `main` — pero por defecto queda gris (no corre, y no rompe el build de
Android) hasta que lo actives a propósito. Para activarlo, en el repo:

1. **Settings → Secrets and variables → Actions → Secrets**, creá estos cuatro:

   | Secret | Qué es |
   |---|---|
   | `APPLE_DEVELOPMENT_TEAM` | Tu Team ID de Apple Developer (10 caracteres, Membership → Team ID) |
   | `IOS_CERTIFICATE_P12_BASE64` | Tu certificado de desarrollo/distribución exportado como `.p12` desde Keychain Access, codificado en base64 (`base64 -i Certificado.p12 \| pbcopy`) |
   | `IOS_CERTIFICATE_PASSWORD` | La contraseña que le pusiste al exportar el `.p12` |
   | `IOS_PROVISIONING_PROFILE_BASE64` | El perfil de aprovisionamiento (`.mobileprovision`) para `com.dannylr.presupuesto`, en base64 |

2. **Settings → Secrets and variables → Actions → Variables**, creá una variable
   (no secret) `IOS_SIGNING_READY` con valor `true`. Esto es lo que enciende el job
   — se separó de los secrets porque GitHub Actions no deja usar `secrets` dentro
   de la condición `if` de un job.

Por defecto exporta un `.ipa` de tipo `development` (instalable en los dispositivos
que ya estén en tu perfil de aprovisionamiento). Para subirlo a TestFlight en vez de
eso, cambiá `method` a `app-store` en el paso "Export .ipa" del workflow y agregá un
paso con `xcrun altool --upload-app` (o la acción `apple-actions/upload-testflight-build`)
usando una API Key de App Store Connect — avisame si querés que te lo arme.

Esta parte (firma de iOS en CI) es la más propensa a necesitar un ajuste la primera
vez: si falla, pegame el log de la corrida y lo arreglamos.

## Cómo activar la automatización (solo Android)

1. Abrí la app → pestaña **Ajustes**.
2. Tocá **"Activar acceso a notificaciones"** → te manda a Ajustes de Android →
   buscá "Presupuesto" en la lista y activalo. Android te va a advertir que esto da acceso
   a leer tus notificaciones: es normal, es justo lo que necesitamos.
3. De vuelta en la app, en la misma pestaña de Ajustes, buscá y marcá la app de tu banco
   (y cualquier otra que quieras vigilar). **Solo esas apps se analizan**, todo lo demás se ignora.
4. Listo. Cuando llegue una notificación de esa app con un monto en quetzales, la app te va a
   mandar un aviso: "Gasto detectado: Q125.50 — ¿Agregarlo?" con dos botones, **Agregar** o
   **Descartar**. Con tocar "Agregar" ya queda registrado en tu presupuesto, con la categoría
   que la app adivinó según palabras clave.

## Pestaña Deudas

Para registrar préstamos, tarjetas de crédito o cualquier deuda en curso:

- **+ Agregar deuda**: nombre, monto total, cuota mensual sugerida (opcional) y día de pago (opcional).
- Cada deuda muestra una barra de progreso (pagado vs. total).
- **Registrar abono**: le restás un pago a la deuda; hay una casilla para que ese abono
  también se registre como gasto del mes en la categoría "Deudas" (así no se te olvida
  contarlo en el presupuesto).
- Cuando una deuda llega a Q0 pendiente se marca como "Pagada por completo".

## Editar o borrar un gasto

En "Gastos del mes", tocá cualquier gasto para abrir un diálogo donde podés cambiar el
monto, la categoría o la descripción, o borrarlo directamente.

## Todo lo que se agregó en esta versión (1.3)

- **Gastos recurrentes / suscripciones** (pestaña Presupuesto → tarjeta "Gastos
  recurrentes"): registrá un pago fijo (Netflix, renta, etc.) con nombre, monto, categoría
  y día del mes. La app lo agrega solo como gasto del mes apenas entra el mes, y podés
  pausarlo (interruptor) o borrarlo sin perder el historial ya generado.
- **Metas de ahorro** (pestaña **Metas**): creá una meta con nombre y monto objetivo
  (ej. "Viaje a Cali — Q5,000"), y andá registrando abonos; tiene su propia barra de
  progreso, separada del % de la categoría "Ahorro".
- **Historial y tendencias** (pestaña **Historial**): gráfica de barras con el gasto total
  de los últimos 6 meses, desglose por categoría del mes actual, y el botón de exportar CSV.
- **Recordatorios de pago**: un trabajo en segundo plano (`WorkManager`) revisa una vez al
  día las deudas y los gastos recurrentes con día de cobro, y manda una notificación cuando
  falten 3 días o menos (o el mismo día).
- **Varias cuentas** (pestaña Ajustes → tarjeta "Cuentas"): creá cuentas tipo Efectivo,
  Cuenta de banco, Tarjeta de crédito, etc. Al registrar o editar un gasto podés asignarlo
  a una cuenta (opcional), y en Ajustes ves cuánto llevás gastado de cada una este mes.
- **Exportar/backup CSV** (pestaña Historial → "Exportar y compartir CSV"): genera un
  archivo con todo tu historial de gastos (fecha, monto, categoría, descripción, cuenta) y
  lo comparte por WhatsApp, Drive, correo, etc. — tal cual un respaldo manual.
- **Bloqueo con PIN/huella** (pestaña Ajustes → interruptor "Bloqueo de la app"): si lo
  activás, cada vez que abrís la app te pide huella, rostro o el PIN del celular antes de
  mostrar nada. Si el celular no tiene ninguna seguridad configurada, la app no bloquea
  (no tiene sentido pedir algo que el dueño no puede dar).

⚠️ **Importante sobre esta actualización**: cambió la estructura interna de la base de
datos (se agregaron las tablas de cuentas, recurrentes y metas). Como la app no tiene
migraciones manuales escritas (`fallbackToDestructiveMigration`), **al instalar esta
versión sobre una anterior se borran los datos que ya tenías guardados** (deudas, gastos,
etc. — tenés que volver a cargarlos). Si en algún momento esto te complica, avisame y
armamos migraciones reales para que deje de pasar.

## Monedas y saldos de cuenta (1.4)

- **Moneda principal** (Ajustes → arriba de "Cuentas"): elegí con qué moneda se muestran
  el ingreso, las categorías y los gastos del mes (Quetzal, Dólar, Euro, Peso mexicano,
  Lempira, Colón, Peso colombiano o Balboa). Por defecto es Quetzal.
- **Monedas distintas por cuenta**: al crear una cuenta en Ajustes → Cuentas elegís su
  propia moneda (puede ser distinta a la principal — por ejemplo, tu ingreso en Quetzales
  pero una tarjeta en Dólares). El saldo y el "gastado este mes" de esa cuenta se muestran
  siempre en su propia moneda.
- **Saldos de cuenta** (Ajustes → Cuentas → "Editar saldo"): para cuentas de débito o
  efectivo, poné lo que tenés disponible; para una tarjeta de crédito, lo que debés. No se
  calcula solo — lo vas actualizando a mano cuando quieras.
- ⚠️ **No hay conversión automática entre monedas**: si asignás un gasto a una cuenta en
  otra moneda, ese monto se suma igual al total general de categorías (como si fuera de
  la moneda principal), sin aplicar tipo de cambio. Es útil para ver el saldo y el gasto de
  cada cuenta en su propia moneda, pero no para mezclar varias monedas en un solo total. Si
  después querés que convierta con tipo de cambio, decime y lo agrego.

## Cómo funciona por dentro

### Módulo compartido (`shared/`, Kotlin Multiplatform — usado por Android e iOS)

- `data/ExpenseParser.kt` — busca un monto tipo `Q123.45`, `GTQ 123.45` o `$123.45` en el
  texto, intenta sacar el nombre del comercio (lo que sigue a "en ..."), y sugiere una
  categoría comparando el texto contra palabras clave de cada categoría.
- `data/PresupuestoRepository.kt` — toda la lógica de negocio (altas/bajas de gastos,
  deudas, metas, recurrentes, cuentas, ajustes) como una sola clase; `BudgetViewModel`
  (Android) y `AppViewModel` (iOS) son envoltorios delgados sobre esta clase.
- `data/AppDatabase.kt` + `Database.android.kt` / `Database.ios.kt` — Room con el driver
  de SQLite embebido (no depende del SQLite del sistema), con un builder por plataforma.
- `data/SettingsStorage.kt` + sus `actual` — SharedPreferences en Android, UserDefaults
  en iOS, expuestos igual en las dos plataformas vía `SettingsRepository`.
- `data/AccountEntity.kt` / `AccountDao.kt`, `DebtEntity.kt` / `DebtDao.kt`,
  `RecurringExpenseEntity.kt` / `RecurringExpenseDao.kt`, `SavingsGoalEntity.kt` /
  `SavingsGoalDao.kt`, `ExpenseEntity.kt` / `ExpenseDao.kt`, `CategoryEntity.kt` /
  `CategoryDao.kt` — entidades y DAOs de Room.
- `data/CsvBuilder.kt` — arma el texto del CSV; cada plataforma lo comparte a su manera
  (`Intent` + `FileProvider` en Android, `UIActivityViewController` en iOS).
- `data/FlowBridge.kt` — el único puente "a mano" que hizo falta para que Swift pueda
  observar un `StateFlow` de Kotlin sin depender de una librería extra.

### App Android (`app/`, Jetpack Compose)

- `notification/BankNotificationListenerService.kt` — recibe TODAS las notificaciones del
  sistema (así lo exige Android), pero descarta cualquiera que no venga de una app marcada
  como "vigilada" en Ajustes. **No tiene equivalente en iOS** (ver más arriba).
- `notification/NotificationActionReceiver.kt` — guarda el gasto en la base de datos local
  cuando tocás "Agregar" en la notificación.
- `notification/PaymentReminderWorker.kt` — trabajo diario (`WorkManager`) que revisa
  deudas y recurrentes próximos a vencer y manda la notificación de recordatorio.
- `ui/BudgetScreen.kt`, `ui/SettingsScreen.kt`, `ui/DebtsScreen.kt`,
  `ui/SavingsGoalsScreen.kt`, `ui/HistoryScreen.kt`, `ui/LockScreen.kt` — las pantallas,
  sin cambios de fondo (ahora llaman a `BudgetViewModel`, que delega en `:shared`).

### App iOS (`iosApp/Presupuesto/`, SwiftUI)

- `AppViewModel.swift` — crea el `PresupuestoRepository` compartido y refleja su
  `uiState` en una `@Published` property normal de SwiftUI.
- `Views/BudgetView.swift`, `DebtsView.swift`, `SavingsGoalsView.swift`,
  `HistoryView.swift` (con Swift Charts), `SettingsView.swift`, `LockView.swift`
  (Face ID/Touch ID con `LocalAuthentication`) — un equivalente de cada pantalla de
  Android.
- `Intents/AddExpenseIntent.swift` — el Atajo de Siri "Agregar gasto con Presupuesto".
- `PaymentReminders.swift` — recordatorios de pago con notificaciones locales
  (`UNUserNotificationCenter`), calculados cada vez que la app entra en primer plano.

## Ajustar las palabras clave de categorías

Las palabras clave que usa el parser para adivinar la categoría están en
`data/CategoryEntity.kt` (`DEFAULT_CATEGORIES`). Si tu banco describe las compras distinto
(por ejemplo, el nombre exacto del supermercado o restaurante que más usás), agregá esas
palabras ahí para que la detección sea más precisa. Las categorías que crees dentro de la
app ya quedan guardadas en la base de datos y las podés seguir editando desde ahí (el
porcentaje sí, las palabras clave por ahora solo desde el código — se puede agregar una
pantalla para editarlas si querés).

## Nota de privacidad

Todo el procesamiento ocurre en el celular: nada se sube a ningún servidor. El texto de las
notificaciones solo se usa en memoria para sacar el monto y la categoría; no se guarda el
texto completo de la notificación, solo el monto, el comercio detectado y la categoría.

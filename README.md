# Presupuesto (app Android)

App nativa de presupuesto con reparto por porcentaje y detección automática de gastos
leyendo las notificaciones de tu app del banco.

## Cómo abrirla

1. Descomprimí el zip en una carpeta.
2. Abrí Android Studio → **File → Open** → selecciona la carpeta `PresupuestoApp`.
3. Si Android Studio pregunta por generar el Gradle Wrapper, aceptá (o dejá que sincronice
   con el Gradle que trae incluido). Esperá a que termine el "Gradle Sync".
4. Conectá tu celular por USB con depuración activada (o usá un emulador) y dale ▶ Run.

Si alguna versión de librería (AGP, Kotlin, Compose, Room) queda vieja para tu Android Studio,
dejá que el IDE te sugiera la actualización — no afecta la lógica de la app.

## Cómo activar la automatización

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

- `notification/BankNotificationListenerService.kt` — recibe TODAS las notificaciones del
  sistema (así lo exige Android), pero descarta cualquiera que no venga de una app marcada
  como "vigilada" en Ajustes.
- `data/ExpenseParser.kt` — busca un monto tipo `Q123.45`, `GTQ 123.45` o `$123.45` en el
  texto, intenta sacar el nombre del comercio (lo que sigue a "en ..."), y sugiere una
  categoría comparando el texto contra palabras clave de cada categoría.
- `notification/NotificationActionReceiver.kt` — guarda el gasto en la base de datos local
  (Room/SQLite) cuando tocás "Agregar" en la notificación.
- `ui/BudgetScreen.kt` — pantalla principal: ingreso mensual, categorías con sliders de
  porcentaje, pegar texto de notificación a mano, gasto manual, lista de gastos del mes.
- `ui/SettingsScreen.kt` — pantalla para activar el permiso y elegir qué apps vigilar.
- `ui/DebtsScreen.kt` — pantalla de deudas: agregar, registrar abonos, ver progreso.
- `data/DebtEntity.kt` — guarda cada deuda (monto total, pagado, cuota, día de pago).
- `ui/SavingsGoalsScreen.kt` — pestaña Metas: crear metas de ahorro y registrar abonos.
- `ui/HistoryScreen.kt` — pestaña Historial: gráfica de gasto mensual, desglose por
  categoría y botón de exportar CSV.
- `data/CsvExporter.kt` — arma el CSV y el Intent para compartirlo vía `FileProvider`.
- `notification/PaymentReminderWorker.kt` — trabajo diario (`WorkManager`) que revisa
  deudas y recurrentes próximos a vencer y manda la notificación de recordatorio.
- `data/AccountEntity.kt` / `AccountDao.kt` — cuentas (efectivo, banco, tarjeta) para
  poder asignarle una a cada gasto.
- `data/RecurringExpenseEntity.kt` / `RecurringExpenseDao.kt` — plantillas de gasto
  recurrente; `BudgetViewModel` las convierte en gasto real cada mes automáticamente.
- `data/SavingsGoalEntity.kt` / `SavingsGoalDao.kt` — metas de ahorro.
- `ui/LockScreen.kt` — pantalla de bloqueo con huella/PIN (`BiometricPrompt`), se muestra
  antes que cualquier otra pantalla si el bloqueo está activado en Ajustes.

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

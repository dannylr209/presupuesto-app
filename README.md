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

## Qué más suelen traer este tipo de apps (y no está incluido todavía)

Por si querés seguir ampliándola, esto es lo que normalmente traen las apps de presupuesto
personal (YNAB, Mint, Fintonic, etc.) que esta versión no tiene aún:

- **Gastos recurrentes / suscripciones**: marcar un gasto como "se repite cada mes" para que
  se registre solo (Netflix, renta, etc.), con recordatorio antes de la fecha de cobro.
- **Metas de ahorro**: un "sobre" aparte con una meta (ej. "Q5,000 para viaje") y progreso,
  distinto del % de categoría "Ahorro".
- **Historial y tendencias**: gráfica de cuánto gastaste por categoría mes a mes, no solo
  el mes actual.
- **Recordatorios de pago**: notificación unos días antes de que venza la cuota de una
  deuda o un servicio.
- **Varias cuentas**: separar "efectivo" de "cuenta de banco" de "tarjeta de crédito" en
  vez de un solo ingreso mensual.
- **Exportar/backup**: sacar un CSV o respaldar a Google Drive por si cambiás de celular.
- **Bloqueo con PIN/huella**: ya que maneja datos financieros.

Ninguna de estas está armada todavía — si querés que agregue alguna, decime cuál y seguimos.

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

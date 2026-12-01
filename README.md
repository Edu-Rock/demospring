# demospring - API de reservas de canchas y campeonatos

Spring Boot 4 · Java 25 · Spring Data JPA · PostgreSQL (Supabase) / H2 local · Spring Security + JWT · OpenAPI (Swagger)

## Configuración (credenciales)
Las credenciales **no** están en el código. Se leen del archivo `.env` en la raíz del proyecto
(está en `.gitignore`, nunca se sube a GitHub). Usa `.env.example` como plantilla:

```
DB_URL=jdbc:postgresql://aws-0-us-east-2.pooler.supabase.com:5432/postgres?sslmode=require
DB_USER=postgres.<project-ref>
DB_PASSWORD=<contraseña de Supabase>
ADMIN_USERNAME=admin
ADMIN_PASSWORD=<clave del administrador>
JWT_SECRET=<frase de al menos 32 caracteres>
ADMIN_EMAILS=<gmail del administrador>,<otro gmail>
MP_ACCESS_TOKEN=<Access Token de prueba de Mercado Pago>
# Opcional: GOOGLE_CLIENT_ID=<id>.apps.googleusercontent.com (por defecto, el del proyecto)
```

- **Con `.env`** → se conecta a PostgreSQL en Supabase.
- **Sin `.env`** → usa H2 en memoria (los datos se pierden al detener la app).

## Ejecutar (PowerShell, en la carpeta del `pom.xml`)
```powershell
.\mvnw.cmd spring-boot:run
```
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

## Pruebas automatizadas
```powershell
.\mvnw.cmd test
```
Usan H2 (`src/test/resources/application.properties`); nunca tocan la base de Supabase.

## Base de datos (Supabase)
Después del primer arranque (Hibernate crea las tablas), ejecutar `supabase/migracion_supabase.sql`
en el SQL Editor: llave foránea, índice, restricción de exclusión GiST contra cruces de horario,
CHECK de horas, RLS y normalización de estados.

## Autenticación
Hay dos formas de obtener el JWT (se envía en la cabecera `Authorization: Bearer <token>`):

1. **Administrador con usuario y clave**: `POST /api/auth/login` con `{"username":"admin","password":"..."}` → rol `ADMIN`.
2. **Cuenta de Google**: `POST /api/auth/google` con `{"idToken":"<credential del botón de Google>"}`.
   El backend verifica el token con las llaves públicas de Google (firma, vencimiento, emisor,
   audiencia = nuestro ID de cliente y correo verificado), crea el usuario en la tabla `usuarios`
   en su primer ingreso y devuelve nuestro JWT. Rol `ADMIN` si el correo está en `ADMIN_EMAILS`; si no, `CLIENTE`.

La respuesta de ambos es `{token, tipo, expiraEnSegundos, rol, nombre, email, foto}`.
El rol viaja en el claim `roles` del JWT.

| Endpoint | Acceso |
|---|---|
| GET `/api/canchas/**`, `/api/campeonatos/**` | Público |
| GET `/api/reservas/disponibilidad?idCancha=1&fecha=2026-12-05` | Público |
| GET `/api/comunicados` (vigentes de la portada) | Público |
| `/api/auth/**` | Público |
| GET / POST `/api/mis-reservas`, PATCH `/api/mis-reservas/{id}/cancelar`, POST `/api/mis-reservas/{id}/pagar-yape` | `CLIENTE` o `ADMIN` |
| GET / POST `/api/mis-inscripciones`, PATCH `/api/mis-inscripciones/{id}/retirar` | `CLIENTE` o `ADMIN` |
| Todo lo demás (POST/PUT/PATCH/DELETE, GET `/api/reservas`, `/api/reportes/**`) | Solo `ADMIN` |

Sin token → **401**. Con token de `CLIENTE` en una ruta de administración → **403**.

### Mis reservas (cliente con Google)
- `POST /api/mis-reservas` con `{idCancha, clienteTelefono, fechaReserva, horaInicio, horaFin}`:
  mismas reglas que una reserva normal (409 si se cruza), pero el nombre sale de la cuenta de Google
  y el estado es `PENDIENTE` (se paga en el recinto; Yape llega en la fase 6).
- `GET /api/mis-reservas`: solo las reservas del usuario del token.
- `PATCH /api/mis-reservas/{id}/cancelar`: solo reservas propias que aún no empiezan
  (404 si es de otra persona, 409 si ya empezó o ya estaba cancelada).

### Pago con Yape (Mercado Pago, Checkout API - API de Pagos)
1. El frontend carga el SDK de Mercado Pago con la **Public Key** y genera un token de un solo uso
   con el celular y el código de aprobación (OTP) de Yape. El celular y el OTP nunca llegan al backend.
2. `POST /api/mis-reservas/{id}/pagar-yape` con `{"token":"..."}`: el backend toma el **monto de la reserva**
   (nunca del navegador) y llama a `POST https://api.mercadopago.com/v1/payments` con
   `payment_method_id=yape`, `installments=1`, `X-Idempotency-Key` y el `MP_ACCESS_TOKEN` del `.env`.
3. Respuesta `{aprobado, estado, detalle, mensaje, idPagoMercadoPago, reserva}`. Aprobado → reserva `CONFIRMADA`
   con `metodoPago=YAPE`. Rechazado → sigue `PENDIENTE` y se puede reintentar. Cada intento queda en la tabla `pagos`.
4. 409 si la reserva ya está pagada, cancelada o ya empezó. Una reserva pagada con Yape no se cancela desde la web.
5. Cobro en el recinto: `POST /api/reservas/{id}/pago-efectivo` (solo ADMIN) → `CONFIRMADA` con `metodoPago=EFECTIVO`.

Datos de prueba (credenciales de prueba): código OTP `123456`; celular `111111111` → aprobado;
`111111112` a `111111118` → distintos rechazos (`cc_rejected_call_for_authorize`, `cc_amount_rate_limit_exceeded`, …).

## Reglas de negocio
- **Estados válidos** (se aceptan en minúsculas y se guardan en MAYÚSCULAS):
  - Cancha: `DISPONIBLE`, `MANTENIMIENTO`, `INACTIVA`
  - Reserva: `PENDIENTE`, `CONFIRMADA`, `CANCELADA`
  - Campeonato: `INSCRIPCIONES`, `EN_CURSO`, `FINALIZADO`, `CANCELADO`
- **Reservas**: por horas exactas (18:00 a 20:00), dentro del horario de atención
  (08:00 a 23:00, configurable con `HORA_APERTURA` / `HORA_CIERRE`), no en el pasado,
  solo en canchas `DISPONIBLE`, sin cruce con otra reserva activa.
- El **total a pagar** lo calcula el backend: horas × precio por hora (S/).
- Una reserva `CANCELADA` libera su horario.

## Disponibilidad del día (tarjetas de inicio, público)
`GET /api/canchas/disponibilidad?fecha=2026-12-05` (sin fecha = hoy en Lima). Una sola llamada devuelve, por cancha:
`horasTotales`, `horasReservadas`, `horasLibres` (si es hoy, sin contar horarios pasados), `proximoLibre`,
además de `imagenUrl`, `modalidad` (FUTBOL_5 … FUTBOL_11) y `capacidadJugadores`. No expone datos de clientes.

Las canchas aceptan esos tres campos opcionales en POST/PUT. Si se envía modalidad sin capacidad,
se usa la de la modalidad (Fútbol 7 = 14 jugadores). Hibernate agrega las columnas `imagen_url`,
`modalidad` y `capacidad_jugadores` a la tabla `canchas` al arrancar.

## Reportes (solo ADMIN)
`porMetodo` separa los ingresos en `YAPE`, `EFECTIVO` (cobrado en el recinto o confirmado por el administrador)
y `POR_COBRAR` (reservas pendientes sin pago). El CSV incluye la columna `metodo_pago`.

- `GET /api/reportes/resumen?desde=2026-11-01&hasta=2026-11-30` → indicadores (ingresos, reservas, horas,
  % de ocupación, ticket promedio, cancelaciones), ingresos por mes, ocupación por cancha, mapa de calor
  (día de la semana × hora) y los 10 clientes frecuentes. Las reservas canceladas no suman ingresos.
- `GET /api/reportes/reservas.csv?desde=...&hasta=...` → detalle de reservas en CSV (`;`, UTF-8 con BOM para Excel).
- Período máximo: 366 días. Ocupación = horas reservadas / (canchas × horas de atención × días).

## Inscripción en línea de equipos
Cada campeonato tiene `modoInscripcion` (lo elige el administrador al crearlo o editarlo):
- `APROBACION` (por defecto): el cliente envía la solicitud y queda `PENDIENTE` hasta que el administrador la aprueba o la rechaza.
- `DIRECTA`: el equipo queda inscrito al instante.

Cliente con Google: `POST /api/mis-inscripciones` con `{idCampeonato, nombreEquipo, telefono, jugadores:[{nombre, numeroCamiseta}]}`
(el delegado es la persona de la cuenta), `GET /api/mis-inscripciones`, `PATCH /api/mis-inscripciones/{id}/retirar` (solo pendientes).
Administrador: `GET /api/solicitudes-inscripcion?idCampeonato=1&estado=PENDIENTE`, `PATCH /{id}/aprobar` (crea el equipo),
`PATCH /{id}/rechazar` con `{"motivo":"..."}`.
Reglas (409): inscripciones abiertas, máximo 16 equipos, nombre único (también frente a solicitudes pendientes) y una
inscripción activa por cuenta en cada campeonato. Al aprobarse se usa la misma lógica que la inscripción del administrador.

## Comunicados y avisos automáticos
- `GET /api/comunicados` (público): vigentes, fijados primero (máx. 20).
- Solo ADMIN: `GET /api/comunicados/todos` (paginado, incluye vencidos), `POST`, `PUT /{id}`,
  `PATCH /{id}/fijado` con `{"fijado":true}` y `DELETE /{id}`.
- Cuerpo: `{titulo, contenido, tipo (AVISO|TORNEO|CANCHA|PROMOCION), fijado, venceEl (yyyy-MM-dd, opcional), enlace (/ruta, opcional)}`.
- **Avisos automáticos** con eventos de Spring (`ApplicationEventPublisher` + `@EventListener` en `AvisosAutomaticos`):
  campeonato creado (inscripciones abiertas), fixture sorteado, inicio de eliminatorias, campeón (queda fijado 15 días)
  y cancha en mantenimiento / fuera de servicio / disponible otra vez. Los servicios solo publican el evento y no conocen
  a los comunicados (bajo acoplamiento). Un aviso nuevo del mismo tema (`campeonato:5`, `cancha:3`) vence al anterior.

## Cambios de estado con PATCH (solo ADMIN)
Cambian **solo el estado**, sin reenviar el recurso completo (PUT reemplaza todo; PATCH modifica una parte).
Cuerpo: `{"estado": "..."}`.

| Endpoint | Reglas |
|---|---|
| `PATCH /api/canchas/{id}/estado` | DISPONIBLE, MANTENIMIENTO o INACTIVA. Responde `{cancha, reservasFuturasAfectadas}` para avisar si quedan reservas desde hoy en una cancha que ya no está disponible |
| `PATCH /api/reservas/{id}/estado` | PENDIENTE, CONFIRMADA o CANCELADA. Cancelar libera el horario. Reactivar una cancelada vuelve a validar: horario no pasado, cancha DISPONIBLE y sin cruces (409) |
| `PATCH /api/campeonatos/{id}/estado` | Solo CANCELADO (400 para otros). Un campeonato FINALIZADO no se cancela (409). EN_CURSO y FINALIZADO los asigna el sistema |

## Campeonatos (fase de grupos + eliminatoria)
Formato según la cantidad de equipos inscritos; **clasifican los 2 primeros de cada grupo**:

| Equipos | Grupos | Eliminatoria | Partidos |
|---|---|---|---|
| 8 | 2 de 4 | Semifinal → Final | 15 |
| 10 | 2 de 5 | Semifinal → Final | 23 |
| 12 | 4 de 3 | Cuartos → Semifinal → Final | 19 |
| 14 | 4 (4,4,3,3) | Cuartos → Semifinal → Final | 25 |
| 16 | 4 de 4 | Cuartos → Semifinal → Final | 31 |

Puntos: victoria 3, empate 1. Desempate: puntos → diferencia de goles → goles a favor.
Cruces: 1.º A vs 2.º B, 1.º B vs 2.º A (con 4 grupos: 1A-2B, 1C-2D, 1B-2A, 1D-2C).
Empate en eliminatoria: se registran los penales.

Flujo:
1. `POST /api/campeonatos` → nace en `INSCRIPCIONES`.
2. `POST /api/campeonatos/{id}/equipos` → inscribir equipos (con jugadores).
3. `POST /api/campeonatos/{id}/fixture` → sortea grupos, crea los partidos y pasa a `EN_CURSO`.
4. `PUT /api/partidos/{id}/resultado` → marcador (+ penales) y goleadores.
5. `POST /api/campeonatos/{id}/llaves` → con los grupos terminados, crea cuartos o semifinal.
   Las rondas siguientes se crean solas; al registrar la final el campeonato pasa a `FINALIZADO`.

Consultas públicas: `GET /api/campeonatos/{id}/equipos | partidos | posiciones | goleadores`
(el teléfono del delegado solo se muestra con sesión).

## Respuestas de error
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request",
  "mensaje": "Hay errores de validacion en la solicitud",
  "ruta": "/api/canchas", "errores": { "precioHora": "El precio por hora debe ser mayor a 0" } }
```
Códigos: 400 validación / regla de negocio, 401 credenciales o token, 404 no existe,
409 conflicto (horario cruzado, cancha no disponible, cancha con reservas, inscripciones cerradas,
fixture o llaves ya generados, ronda ya cerrada).

## Paginación
`GET /api/reservas?page=0&size=20&sort=fechaReserva,desc` →
`{ "contenido": [...], "pagina": 0, "tamanio": 20, "totalElementos": 35, "totalPaginas": 2 }`
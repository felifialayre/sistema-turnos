# Sistema de Turnos — Grupo 12

Sistema web de gestión de turnos para prestadores de servicios (barberías, peluquerías, consultorios, etc.). Los prestadores configuran su agenda, servicios, horarios y empleados; los clientes reservan turnos online y pueden abonar una seña.

> 🌐 **App en producción:** https://grupo-12.tp1.ingsoft1.fiuba.ar

> 📁 **Documentación completa del proyecto:** [Carpeta de Google Drive](https://drive.google.com/drive/folders/1_cKxPnBTa7Bw2NPaIU8oFJlr3U8uwPZO?usp=drive_link)

La aplicación está deployada y accesible en ese link. Las instrucciones de abajo son para levantarla localmente (desarrollo) o correr los tests.

**Funcionalidades principales:**

- Registro y login de prestadores y clientes (autenticación con JWT).
- Configuración de jornada laboral, servicios, duración, precio y empleados por prestador.
- Reserva pública de turnos por slug del prestador, con cálculo de disponibilidad en tiempo real y reserva temporal del slot.
- Asignación automática de empleado con balanceo de carga.
- Bloqueos de agenda (día completo o franja parcial).
- Pago de seña con distintas estrategias (wallet / tarjeta mockeada).
- Notificaciones por mail y Telegram.

## Equipo y metodología

El proyecto se desarrolló con **Scrum**, en sprints, **rotando los roles** en cada uno para que todos pasen por las distintas responsabilidades:

- **2 DEV** — desarrollo de las historias.
- **1 QA / Tester** — tests automatizados, pruebas manuales y reporte de bugs.
- **1 SM** (Scrum Master) — facilita el proceso y destraba impedimentos.
- **1 PO** (Product Owner) — prioriza el backlog y valida las historias.

## Tecnologías

| Capa        | Stack                                                        |
|-------------|-------------------------------------------------------------|
| Backend     | Java 21 · Spring Boot · Maven · JPA/Hibernate               |
| Frontend    | React 19 · TypeScript · Vite                                |
| Base de datos | PostgreSQL (H2 en memoria para los tests)                 |
| Tests       | JUnit 5 + Mockito + JaCoCo (back) · Vitest + Testing Library (front) |
| Infra       | Docker Compose · Nginx (ingress) · Adminer · Dozzle         |

## Estructura del repositorio

```
.
├── backend/      API REST en Spring Boot (lógica de dominio)
├── frontend/     SPA en React + TypeScript
├── ingress/      Nginx que enruta los contenedores bajo un único dominio
└── docker-compose.yml
```

## Requisitos previos

- **Docker** y **Docker Compose** (para levantar todo el sistema).
- Para desarrollo local de cada servicio por separado: **Java 21**, **Maven** y **Node.js 20+**.

---

## 1. Levantar y bajar el proyecto completo (Docker)

**Levantar todo:**

```bash
docker compose up -d --build --remove-orphans
```

**Dar de baja todo:**

```bash
docker compose down
```

## 2. Levantar servicios de forma local (desarrollo)

**Terminal 1 — Frontend:**

```bash
cd frontend
npm install   # solo la primera vez
npm run dev
```

A partir de la segunda vez alcanza con `npm run dev`.

**Terminal 2 — Base de datos + Adminer + ingress + logs:**

```bash
docker compose up -d db adminer ingress dozzle
```

**Terminal 3 — Backend:**

```bash
cd backend
mvn spring-boot:run
```

## 3. Links útiles

**Documentación del Proyecto** (Garantías, minutas, reportes y sprints):

| Recurso | Enlace |
| :--- | :--- |
| 📂 **Repositorio de Documentación (Google Drive)** | [Acceder a la carpeta pública](https://drive.google.com/drive/folders/1_cKxPnBTa7Bw2NPaIU8oFJlr3U8uwPZO?usp=drive_link) *(Requiere iniciar sesión con la cuenta institucional de FIUBA)* |

**Producción** (app deployada):

| Servicio            | URL                                                              |
|---------------------|------------------------------------------------------------------|
| App                 | https://grupo-12.tp1.ingsoft1.fiuba.ar/                          |
| Swagger (API docs)  | https://grupo-12.tp1.ingsoft1.fiuba.ar/api/swagger-ui/index.html |
| Adminer (DB)        | https://grupo-12.tp1.ingsoft1.fiuba.ar/adminer                   |
| Dozzle (logs)       | https://grupo-12.tp1.ingsoft1.fiuba.ar/logs                      |

**Local** (con Docker o servicios por separado):

| Servicio                  | URL                                                      |
|---------------------------|----------------------------------------------------------|
| App (Docker completo)     | http://localhost:20000/                                  |
| Swagger (API docs)        | http://localhost:20000/api/swagger-ui/index.html         |
| Adminer (DB)              | http://localhost:20000/adminer                           |
| Dozzle (logs)             | http://localhost:20000/logs                              |
| Frontend (local)          | http://localhost:5173/login                              |
| Backend (local)           | http://localhost:8080/                                   |
| Swagger (local)           | http://localhost:8080/swagger-ui/index.html              |

## 4. Correr los tests

**Backend:**

```bash
cd backend
mvn verify
```

Genera el reporte de cobertura en `backend/target/site/jacoco/index.html`.
Los tests usan **H2 en memoria**, así que no hace falta tener la base de datos levantada.

**Frontend:**

```bash
cd frontend
npm test          # modo watch
npx vitest run    # una sola corrida (CI / verificación rápida)
```

## 5. Swagger

Swagger es una UI para probar los endpoints de la API sin necesidad de tener el frontend andando. Con el backend corriendo, buscás el endpoint (por ejemplo: *sign in*), le das a **Try it out**, completás el JSON con los datos y ejecutás. Si el endpoint modifica datos, podés verificar el cambio en Adminer.

## 6. Adminer

Adminer es una UI web para ver y manipular la base de datos: permite ver las tablas, los registros existentes y ejecutar queries SQL directamente desde el navegador. Es útil para verificar que los datos se están guardando correctamente al probar el backend.

**Credenciales** (entorno de desarrollo, definidas en `docker-compose.yml`):

| Campo          | Valor        |
|----------------|--------------|
| Motor          | PostgreSQL   |
| Servidor       | db           |
| Usuario        | postgres     |
| Contraseña     | dev-password |
| Base de datos  | products     |

> No usar en producción

---

## 7. Definition of Done

1. **El código fue revisado y aprobado por al menos un compañero (code review).** Antes de mergear, al menos otro dev revisa el código en el MR verificando que esté bien escrito y sin errores obvios.
2. **Los tests pasan** (back: `mvn verify`, front: `npm test`). Todos los tests unitarios y de integración corren sin errores.
3. **La cobertura no bajó respecto al sprint anterior.** Todo código nuevo debería venir con sus tests; el porcentaje cubierto no debe bajar.
4. **Fue probada por el tester.** El tester prueba la historia manualmente, verificando que cumple con lo que pedía el usuario.
5. **El MR fue mergeado a master.** Una historia no está en DONE si el código sigue en una rama.
6. **No rompe funcionalidad existente.** El código nuevo no rompe algo que ya andaba.


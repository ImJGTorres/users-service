# users-service

Microservicio de **usuarios** de la plazoleta de comidas. Crea las cuentas (propietarios, empleados y clientes), hace el **login** y entrega el **token JWT** que usan los otros tres servicios. Base de datos **MySQL** (`powerup`).

```
navegador / Swagger        --(HTTP)-------->  users-service  -->  MySQL (powerup)
food-court-service         --(HTTP + JWT)->  users-service        (valida al propietario, pide el celular del cliente)
```

Arquitectura hexagonal (`domain` / `application` / `infrastructure`), Spring Boot 3.5, Java 17, Gradle, Spring Security (JWT), Swagger. Puerto **8081**.

## Endpoints

| Método | Ruta | Quién | Respuestas |
|---|---|---|---|
| `POST` | `/api/v1/auth/login` | Público | `200` con el token · `400` datos mal formados · `401` correo o clave incorrectos |
| `POST` | `/api/v1/owners` | Solo `ADMIN` | `201` · `400` datos inválidos o menor de edad · `401` · `403` · `409` correo o documento repetido |
| `POST` | `/api/v1/employees` | Solo `OWNER` | `201` · `400` · `401` · `403` · `409` |
| `POST` | `/api/v1/clients` | Público (auto-registro) | `201` · `400` · `409` |
| `GET` | `/api/v1/users/{id}` | Cualquier token válido | `200` con el id y el rol · `404`. Lo usa `food-court-service` para comprobar que el propietario existe. |
| `GET` | `/api/v1/clients/{id}/phone` | Solo `EMPLOYEE` | `200` con el celular · `404` no existe o no es cliente. Lo usa `food-court-service` para enviar el PIN por SMS. |

Reglas de las cuentas: el propietario debe ser **mayor de edad**; el documento es solo numérico; el celular lleva como máximo 13 caracteres y puede empezar con `+` (por ejemplo `+573005698325`); el correo debe tener formato válido; la clave se guarda con **BCrypt** (nunca en claro). Un empleado o un cliente no llevan fecha de nacimiento. El rol lo asigna el servidor según el endpoint, nunca el cuerpo de la petición.

El token lleva dos datos propios, `userId` y `role`, y dura 60 minutos. Los demás servicios lo validan con el mismo `JWT_SECRET`.

Swagger: `http://localhost:8081/swagger-ui/index.html`

## Variables de entorno

Ninguna se guarda en el repositorio: se ponen en tu terminal o en la configuración de ejecución de IntelliJ.

| Variable | Obligatoria | Para qué |
|---|---|---|
| `JWT_SECRET` | Sí | Secreto en Base64 (mínimo 256 bits) con el que se firma el token. **Tiene que ser el mismo** en los cuatro servicios. |
| `DB_USERNAME` | Sí | Usuario de MySQL. |
| `DB_PASSWORD` | Sí | Clave de MySQL. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Sí | Cuenta del administrador. Al arrancar, si no existe, el servicio la crea con estos datos (no hay otra forma de tener un `ADMIN`). |

Si olvidas `DB_USERNAME` o `DB_PASSWORD`, el servicio no arranca y el error de MySQL muestra el nombre sin resolver, por ejemplo `Access denied for user '${DB_USERNAME}'`: esa es la señal de que falta la variable.

## Cómo correrlo

1. Necesitas **JDK 17** y **Docker** (o un MySQL 8 propio).
2. Levanta MySQL y crea la base de datos. Cambia `<tu clave>` por la que quieras usar y ponla después en `DB_PASSWORD`:
   ```
   docker run -d --name mysql-users -e MYSQL_ROOT_PASSWORD=<tu clave> -p 3306:3306 mysql:8.4
   docker exec -it mysql-users mysql -uroot -p -e "CREATE DATABASE powerup;"
   ```
   La URL es `jdbc:mysql://localhost:3306/powerup` y está en `src/main/resources/application.yml`.
3. Pon las variables de la tabla de arriba y arranca:
   ```
   .\gradlew bootRun
   ```
   Las tablas, los roles (`ADMIN`, `OWNER`, `EMPLOYEE`, `CLIENT`) y el administrador se crean solos al arrancar.

Orden para levantar toda la plazoleta: `users-service` (8081), `traceability-service` (8084), `messaging-service` (8083) y por último `food-court-service` (8082).

## Pruebas

```
.\gradlew clean test jacocoTestReport
```

El informe de cobertura queda en `build/reports/jacoco/test/html/index.html`. Las pruebas son unitarias (JUnit 5 y Mockito): no necesitan MySQL.

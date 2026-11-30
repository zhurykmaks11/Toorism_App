# Travel Planner (Turism_APP)

Вебзастосунок для планування подорожей на Spring Boot: подорожі, міста в них і місця для відвідування.

| Лабораторна | Тема | Гілка |
|---|---|---|
| №1 | Simple web-application | `Lab1-web-security` |
| №2 | Create CRUD http-requests for the project | `lab2-web-security` |
| №3 | Protect by basic authorization all the requests from task № 2 | `lab3-web-security` |
| №4 | CSRF & Audit | `lab4-web-security` |
| №5 | Multi-user | `lab5-web-security` |
| №6 | Annotations | `lab6-web-security` |
| №7 | Access testing | `lab7-web-security` |
| №8 | JWT | `lab8-web-security` |
| №9 | JWT Impl | `lab9-web-security` |
| **№10** | **JWT Audit** | **`lab10-web-security`** |

---

## Що зроблено в лабораторній №10: JWT Audit

Кожен запит до API тепер **зберігається в журналі аудиту** (таблиця `audit_log`), і цей журнал можна отримати запитами з JWT-токеном.

### Що записується

`AuditLogFilter` (лаба №4 писала лише в консоль) тепер ще й зберігає кожен запит до `/api/**` у базу через `AuditService`:

| Поле | Приклад | Опис |
|---|---|---|
| `id` | `42` | номер запису |
| `username` | `admin` | хто виконав запит (логін із JWT / Basic Auth або `anonymous`) |
| `method` | `DELETE` | HTTP-метод |
| `path` | `/api/trips/1` | адреса разом із параметрами |
| `status` | `403` | код відповіді |
| `authType` | `JWT` | спосіб входу: `JWT`, `BASIC` або `NONE` |
| `durationMs` | `4` | час обробки, мс |
| `createdAt` | `2026-11-30T16:10:05` | коли виконано |

Пароль і сам токен **не зберігаються**. Таблицю створює міграція `V4__create_audit_log.sql`.

### API журналу аудиту

| Маршрут | Доступ | Що повертає |
|---|---|---|
| `GET /api/audit` | ADMIN, SUPERADMIN | усі записи, новіші першими (до 50, `?limit=` до 200) |
| `GET /api/audit?username=admin` | ADMIN, SUPERADMIN | записи одного користувача |
| `GET /api/audit?status=403` | ADMIN, SUPERADMIN | записи з певним кодом відповіді (також `?method=DELETE`) |
| `GET /api/audit/{id}` | ADMIN, SUPERADMIN | один запис |
| `GET /api/audit/me` | будь-хто з токеном | лише власні записи |

Доступ задано анотаціями `@PreAuthorize` в `AuditController`. Користувач з роллю USER, що звертається до `/api/audit`, отримує **403** з поясненням.

Приклад відповіді `GET /api/audit?status=403`:
```json
[
  {
    "id": 7,
    "username": "admin",
    "method": "DELETE",
    "path": "/api/trips/1",
    "status": 403,
    "authType": "JWT",
    "durationMs": 4,
    "createdAt": "2026-11-30T16:10:05.123"
  }
]
```

### 5 запитів у Postman

Колекція: **`postman/Travel-Planner-JWT-Audit.postman_collection.json`**
1. **«Вхід»** отримує токени `user`, `admin`, `superadmin`.
2. **«Підготовка»** містить кілька дій різних ролей, щоб у журналі були записи, зокрема заборонені (403).
3. **«Запити аудиту»**: 5 запитів з JWT (*Authorization → Bearer Token*):

| № | Токен | Запит | Очікується | Що показує |
|---|---|---|---|---|
| 1 | superadmin | `GET /api/audit` | 200 | увесь журнал аудиту |
| 2 | superadmin | `GET /api/audit?username=admin` | 200 | дії конкретного користувача |
| 3 | admin | `GET /api/audit?status=403` | 200 | усі заборонені спроби доступу |
| 4 | user | `GET /api/audit/me` | 200 | користувач бачить лише свої записи |
| 5 | user | `GET /api/audit` | **403** | звичайний користувач не бачить чужий журнал |

### Скріншоти

**1. superadmin: `GET /api/audit` → 200** (увесь журнал аудиту)

![1](screenshots/lab10/01.png)

**2. superadmin: `GET /api/audit?username=admin` → 200** (лише дії admin)

![2](screenshots/lab10/02.png)

**3. admin: `GET /api/audit?status=403` → 200** (усі заборонені спроби доступу (ADMIN теж має доступ до журналу))

![3](screenshots/lab10/03.png)

**4. user: `GET /api/audit/me` → 200** (user бачить лише власні записи)

![4](screenshots/lab10/04.png)

**5. user: `GET /api/audit` → 403** (чужий журнал для USER заборонено)

![5](screenshots/lab10/05.png)

---

## Що зроблено в лабораторній №9: JWT Impl

Запити в **Postman з JWT-токеном** (*Authorization → Bearer Token*) до різних маршрутів від імені користувачів з різними ролями (authorities). Токен видає `POST /api/auth/authenticate` (лаба №8). Роль записана в токені в полі `authorities`, і за нею Spring Security вирішує, чи пустити запит.

| Користувач | Роль у токені | Що дозволено |
|---|---|---|
| `user` / `user123` | `["USER"]` | читання, відмітка місця відвіданим |
| `admin` / `admin123` | `["ADMIN"]` | + створення і редагування |
| `superadmin` / `superadmin123` | `["SUPERADMIN"]` | + видалення |

Колекція: **`postman/Travel-Planner-JWT-Impl.postman_collection.json`**.
1. Папка **«Вхід»** отримує токени трьох користувачів і зберігає їх у змінних колекції.
2. Папка **«Запити з JWT»** містить 10 запитів з токеном у вкладці *Authorization → Bearer Token*.

| № | Токен | Запит | Відповідь | Що показує |
|---|---|---|---|---|
| 01 | user | `GET /api/trips` | 200 | USER читає подорожі |
| 02 | user | `GET /api/trips/1/destinations` | 200 | USER читає міста (анотація `@PreAuthorize`) |
| 03 | user | `POST /api/trips` | **403** | USER не може створювати |
| 04 | user | `PATCH /api/places/5/visit` | 200 | USER відмічає місце відвіданим (анотація з лаби №6) |
| 05 | admin | `POST /api/trips` | 201 | ADMIN створює подорож |
| 06 | admin | `PUT /api/trips/{id}` | 200 | ADMIN редагує |
| 07 | admin | `DELETE /api/trips/{id}` | **403** | ADMIN не може видаляти |
| 08 | superadmin | `POST /api/trips/{id}/destinations` | 201 | SUPERADMIN додає місто |
| 09 | superadmin | `DELETE /api/trips/{id}` | 204 | SUPERADMIN видаляє |
| 10 | підроблений токен | `GET /api/trips` | **401** | без дійсного JWT доступу немає |

### Отримання токенів

Перед запитами отримуємо JWT для кожного користувача (`POST /api/auth/authenticate`):

**user** → токен з роллю `USER`

![login-user](screenshots/lab9/login-user.png)

**admin** → токен з роллю `ADMIN`

![login-admin](screenshots/lab9/login-admin.png)

**superadmin** → токен з роллю `SUPERADMIN`

![login-superadmin](screenshots/lab9/login-superadmin.png)

### Скріншоти: 10 запитів з JWT

**1. user: `GET /api/trips` → 200** (USER читає подорожі)

![01](screenshots/lab9/01.png)

**2. user: `GET /api/trips/1/destinations` → 200** (USER читає міста (анотація `@PreAuthorize`))

![02](screenshots/lab9/02.png)

**3. user: `POST /api/trips` → 403** (USER не може створювати)

![03](screenshots/lab9/03.png)

**4. user: `PATCH /api/places/5/visit` → 200** (USER відмічає місце відвіданим (анотація з лаби №6))

![04](screenshots/lab9/04.png)

**5. admin: `POST /api/trips` → 201** (ADMIN створює подорож)

![05](screenshots/lab9/05.png)

**6. admin: `PUT /api/trips/{id}` → 200** (ADMIN редагує)

![06](screenshots/lab9/06.png)

**7. admin: `DELETE /api/trips/{id}` → 403** (ADMIN не може видаляти)

![07](screenshots/lab9/07.png)

**8. superadmin: `POST /api/trips/{id}/destinations` → 201** (SUPERADMIN додає місто)

![08](screenshots/lab9/08.png)

**9. superadmin: `DELETE /api/trips/{id}` → 204** (SUPERADMIN видаляє)

![09](screenshots/lab9/09.png)

**10. підроблений токен: `GET /api/trips` → 401** (без дійсного JWT доступу немає)

![10](screenshots/lab9/10.png)

---

## Що зроблено в лабораторній №8: JWT

Додано вхід через **JWT (JSON Web Token)**: клієнт один раз надсилає логін і пароль і отримує підписаний токен. Далі в кожному запиті він передає лише токен у заголовку `Authorization: Bearer <token>`.

### Отримання токена

```http
POST http://localhost:8080/api/auth/authenticate
Content-Type: application/json

{ "username": "admin", "password": "admin123" }
```

Відповідь `200 OK`:
```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJhZG1pbiIsImZ1bGxOYW1lIjoi...",
  "type": "Bearer",
  "expiresIn": 86400
}
```

Неправильний логін або пароль: **401 Unauthorized**.

### Що всередині токена (видно на jwt.io)

| Частина | Вміст |
|---|---|
| Header | `{"alg": "HS384"}` |
| Payload | `sub` (логін), `fullName`, `authorities` (ролі), `iat` (коли видано), `exp` (коли спливає, через 24 год) |
| Signature | HMAC-SHA384 секретним ключем сервера (`app.jwt.secret`) |

```json
{
  "sub": "admin",
  "fullName": "Адміністратор",
  "authorities": ["ADMIN"],
  "iat": 1795460000,
  "exp": 1795546400
}
```

jwt.io покаже *Invalid Signature*, бо не знає секретного ключа сервера. Header і payload лише закодовані в Base64URL, тому їх може прочитати будь-хто, а підпис гарантує, що їх ніхто не змінив. Отже, паролі в токен не кладуться.

### Використання токена

`JwtAuthenticationFilter` перевіряє підпис і термін дії токена й бере з нього логін і ролі. Усі правила доступу з лаб №3–6 працюють так само, як із Basic Auth. Запитам з JWT **CSRF-токен не потрібен**: браузер не додає заголовок `Authorization: Bearer` автоматично, тому сторонній сайт не може підробити такий запит. Basic Auth теж працює, як раніше.

Реалізація: `security/JwtService.java`, `security/JwtAuthenticationFilter.java`, `controller/AuthController.java`, бібліотека **jjwt 0.12.6**.

### Як перевірити (Postman)

1. *Import* → `postman/Travel-Planner-JWT.postman_collection.json`.
2. Виконати запит **«1. Отримати JWT (admin)»** і скопіювати `token` з відповіді.
3. Відкрити **https://jwt.io**, вставити токен у поле *Encoded*. Праворуч з'являться розшифровані header і payload.
4. Решта запитів колекції використовують токен автоматично:

| № | Запит | Очікується |
|---|---|---|
| 1 | `POST /api/auth/authenticate` (admin / admin123) | 200 + токен |
| 2 | `GET /api/trips` + Bearer | 200 |
| 3 | `POST /api/trips` + Bearer (без CSRF) | 201, `createdBy = admin` |
| 4 | `DELETE /api/trips/{id}` + Bearer admin | 403 (видаляє лише SUPERADMIN) |
| 5 | `POST /api/auth/authenticate` з неправильним паролем | 401 |
| 6 | `GET /api/trips` з підробленим токеном | 401 |

Те саме є у файлі `http-requests/jwt.http` для IntelliJ IDEA.

---

## Що зроблено в лабораторній №6: Annotations

Маршрути міст (`DestinationController`) і місць (`PlaceController`) захищено **анотаціями на методах**, а не URL-правилами. Анотації вмикає `@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)` у `SecurityConfig`. URL-правило для цих маршрутів лише вимагає вхід (`authenticated()`), а ролі перевіряють анотації. Подорожі (`/api/trips`) лишились на URL-правилах з лаб №3–5.

Використано три види анотацій:

| Анотація | Звідки | Приклад |
|---|---|---|
| `@PreAuthorize` | Spring Security, вираз SpEL | `@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")` |
| `@Secured` | Spring Security, список ролей з `ROLE_` | `@Secured({"ROLE_ADMIN", "ROLE_SUPERADMIN"})` |
| `@RolesAllowed` | Jakarta (JSR-250), ролі без префікса | `@RolesAllowed("SUPERADMIN")` |

| Маршрут | Анотація | Хто має доступ |
|---|---|---|
| `GET /api/trips/{id}/destinations`, `GET /api/destinations/{id}` | `@PreAuthorize("hasAnyRole('USER','ADMIN','SUPERADMIN')")` | усі три ролі |
| `POST /api/trips/{id}/destinations`, `PUT /api/destinations/{id}` | `@Secured({"ROLE_ADMIN","ROLE_SUPERADMIN"})` | admin, superadmin |
| `DELETE /api/destinations/{id}` | `@RolesAllowed("SUPERADMIN")` | superadmin |
| `GET /api/destinations/{id}/places`, `GET /api/places/{id}` | `@PreAuthorize("isAuthenticated()")` | будь-хто з логіном |
| `POST .../places`, `PUT /api/places/{id}` | `@PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")` | admin, superadmin |
| `PATCH /api/places/{id}/visit` | `@PreAuthorize("hasAnyRole('USER','ADMIN','SUPERADMIN')")` | **усі, зокрема user** |
| `DELETE /api/places/{id}` | `@PreAuthorize("hasRole('SUPERADMIN')")` | superadmin |

Відмінність від URL-правил: `user` може позначити місце відвіданим і поставити оцінку (PATCH), хоча редагувати чи видаляти місця не може. Якщо роль не підходить, метод контролера не викликається, і сервер повертає **403 Forbidden**.

### 10 HTTP-запитів (лаба №6)

Файл: **`http-requests/annotations.http`**. Запуск в IntelliJ IDEA: **▶▶ Run All Requests in File**, *Run with: No Environment*.

| № | Користувач | Запит | Анотація | Очікується |
|---|---|---|---|---|
| 1 | user | `GET /api/trips/3/destinations` | `@PreAuthorize` | 200 |
| 2 | user | `POST /api/trips/3/destinations` | `@Secured` | **403** |
| 3 | admin | `POST /api/trips/3/destinations` | `@Secured` | 201 |
| 4 | admin | `PUT /api/destinations/{id}` | `@Secured` | 200 |
| 5 | admin | `DELETE /api/destinations/{id}` | `@RolesAllowed` | **403** |
| 6 | admin | `POST /api/destinations/{id}/places` | `@PreAuthorize` | 201 |
| 7 | user | `PATCH /api/places/{id}/visit` | `@PreAuthorize` | 200 |
| 8 | user | `DELETE /api/places/{id}` | `@PreAuthorize` | **403** |
| 9 | superadmin | `DELETE /api/places/{id}` | `@PreAuthorize` | 204 |
| 10 | superadmin | `DELETE /api/destinations/{id}` | `@RolesAllowed` | 204 |

Кожен запит має перевірку (`client.test`), після запуску всі 10 мають бути зелені.

---

## Що зроблено в лабораторній №7: Access testing

Написано **10 JUnit-тестів доступу**: `src/test/java/org/example/turism_app/security/TripAccessTest.java`.

Тести використовують `@WebMvcTest` + `MockMvc` + **Spring Security Test** і перевіряють справжню конфігурацію безпеки (`SecurityConfig`). Сервіс підмінено заглушкою (`@MockitoBean`), тому **база даних і Docker для тестів не потрібні**.

| № | Хто | Запит | Очікується |
|---|---|---|---|
| 1 | без авторизації | `GET /api/trips` | 401 + заголовок `WWW-Authenticate: Basic` |
| 2 | admin з неправильним паролем | `GET /api/trips` | 401 |
| 3 | user (`httpBasic`) | `GET /api/trips` | 200 |
| 4 | USER (`@WithMockUser`) | `GET /api/trips/4` | 200 |
| 5 | USER | `POST /api/trips` | 403, сервіс не викликається |
| 6 | ADMIN | `POST /api/trips` | 201 + `Location` |
| 7 | ADMIN | `PUT /api/trips/4` | 200 |
| 8 | ADMIN | `DELETE /api/trips/4` | 403, сервіс не викликається |
| 9 | SUPERADMIN | `DELETE /api/trips/4` | 204 |
| 10 | SUPERADMIN без CSRF-токена | `POST /api/trips` | 403 (CSRF) |

**Як запустити:**
- IntelliJ IDEA: відкрити `TripAccessTest` → зелений ▶ біля назви класу → *Run 'TripAccessTest'*;
- командний рядок: `mvnw.cmd test -Dtest=TripAccessTest` (Windows) або `./mvnw test -Dtest=TripAccessTest`.

Тест `TurismAppApplicationTests` піднімає весь застосунок з базою, тому для `mvnw test` (усі тести) має бути запущений PostgreSQL (`docker compose up -d`).

---

## Що зроблено в лабораторній №5: Multi-user

Створено **3 користувачі** з різними ролями. Доступ до кожної операції обмежено за роллю (`SecurityConfig`):

| Логін | Пароль | Роль | GET | POST / PUT / PATCH | DELETE |
|---|---|---|---|---|---|
| `user` | `user123` | USER | ✅ | ❌ 403 | ❌ 403 |
| `admin` | `admin123` | ADMIN | ✅ | ✅ | ❌ 403 |
| `superadmin` | `superadmin123` | SUPERADMIN | ✅ | ✅ | ✅ |

- Без авторизації або з неправильним паролем: **401 Unauthorized**.
- Роль не має права на дію: **403 Forbidden** з поясненням, якої ролі бракує:

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Доступ заборонено: користувач admin (ADMIN) не має права виконувати DELETE. Потрібна роль SUPERADMIN",
  "path": "/api/trips/4"
}
```

Логіни й паролі задаються в `application.properties` (або змінними `USER_*`, `ADMIN_*`, `SUPERADMIN_*`), паролі зберігаються як BCrypt-хеш.

### 10 HTTP-запитів (лаба №5)

Файл: **`http-requests/multi-user.http`**. Запуск в IntelliJ IDEA: **▶▶ Run All Requests in File**, *Run with: No Environment*.

| № | Користувач | Запит | Очікується | Що перевіряє |
|---|---|---|---|---|
| 1 | user | `GET /api/trips` | 200 | USER може читати |
| 2 | user | `GET /api/trips/1` | 200 | USER може читати |
| 3 | user | `POST /api/trips` | **403** | USER не може створювати |
| 4 | admin | `POST /api/trips` | 201 | ADMIN створює |
| 5 | admin | `PUT /api/trips/{tripId}` | 200 | ADMIN редагує |
| 6 | user | `PUT /api/trips/{tripId}` | **403** | USER не може редагувати |
| 7 | admin | `DELETE /api/trips/{tripId}` | **403** | ADMIN не може видаляти |
| 8 | без авторизації | `GET /api/trips` | **401** | без логіна доступу немає |
| 9 | superadmin | `DELETE /api/trips/{tripId}` | 204 | SUPERADMIN видаляє |
| 10 | superadmin | `GET /api/trips/{tripId}` | 404 | подорож справді видалена |

Кожен запит має перевірку (`client.test`), після запуску всі 10 мають бути зелені. POST / PUT / DELETE передають CSRF-токен з лаби №4 (заголовок `X-XSRF-TOKEN`); токен береться з відповіді на запит №1.

---

## Що зроблено в лабораторній №4: CSRF & Audit

### CSRF-захист

Запити, що змінюють дані (POST, PUT, PATCH, DELETE), тепер приймаються лише з **CSRF-токеном**:

1. Сервер видає токен у cookie **`XSRF-TOKEN`** у відповідь на будь-який запит. Те саме значення дублюється в заголовку відповіді `X-XSRF-TOKEN`.
2. Клієнт повертає токен у заголовку запиту **`X-XSRF-TOKEN`** разом із cookie.
3. Немає токена або він не збігається з cookie: **403 Forbidden**.

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Відсутній або недійсний CSRF-токен: передайте значення cookie XSRF-TOKEN у заголовку X-XSRF-TOKEN",
  "path": "/api/trips"
}
```

Навіщо це потрібно: сторонній сайт може змусити браузер надіслати запит з cookie користувача, але не може прочитати значення токена й підставити його в заголовок.

Реалізація: `SecurityConfig`, `StatelessCookieCsrfTokenRepository` (cookie з токеном) та `CsrfCookieFilter`.

### Аудит

- **Аудит даних (JPA Auditing):** у кожній подорожі, місті й місці зберігається, **хто і коли** запис створив і змінив. Поля заповнюються автоматично логіном з Basic-авторизації:

```json
{
  "id": 4,
  "title": "Київ — довгі вихідні",
  "status": "ONGOING",
  "createdBy": "admin",
  "createdAt": "2026-10-20T20:15:12",
  "updatedBy": "admin",
  "updatedAt": "2026-10-20T20:15:40"
}
```

- **Журнал запитів:** `AuditLogFilter` записує в консоль кожен запит до API:

```
AUDIT : user=admin | POST /api/trips | status=201 | 35 ms
AUDIT : user=user | DELETE /api/trips/4 | status=403 | 3 ms
AUDIT : user=anonymous | GET /api/trips | status=401 | 2 ms
```

Реалізація: `Auditable` (базовий клас сутностей), `JpaAuditingConfig`, `AuditLogFilter`, міграція `V3__add_audit_columns.sql`.

### 5 HTTP-запитів (лаба №4)

Файл: **`http-requests/csrf-audit.http`** (IntelliJ IDEA HTTP Client). Запуск: кнопка **▶▶ Run All Requests in File**, *Run with: No Environment*.

| № | Запит | Що робить | Очікується |
|---|---|---|---|
| 1 | `GET /api/trips` | показати всі подорожі й отримати CSRF-токен | 200 |
| 2 | `GET /api/trips/1` | прочитати одну подорож | 200 |
| 3 | `POST /api/trips` | створити подорож (+ `X-XSRF-TOKEN`) | 201, `createdBy = admin` |
| 4 | `PUT /api/trips/{tripId}` | оновити подорож (+ `X-XSRF-TOKEN`) | 200, `updatedBy = admin` |
| 5 | `DELETE /api/trips/{tripId}` | видалити подорож (+ `X-XSRF-TOKEN`) | 204 |

Кожен запит має перевірку (`client.test`), тому після запуску IntelliJ показує **5 tests passed**. Відповіді зберігаються в `.idea/httpRequests/`, cookie з CSRF-токеном у `http-client.cookies`.

---

## Що зроблено в лабораторній №3

- Підключено **Spring Security** і **HTTP Basic Authorization**.
- Усі CRUD-запити з лаби №2 (`/api/trips/**`, `/api/destinations/**`, `/api/places/**`) працюють **лише з логіном і паролем**.
- Два користувачі з різними ролями:

| Логін | Пароль | Роль | Що дозволено |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | усі операції: GET, POST, PUT, PATCH, DELETE |
| `user` | `user123` | USER | лише читання: GET |

- Паролі зберігаються як **BCrypt-хеш**; логіни й паролі можна змінити змінними середовища `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `USER_USERNAME`, `USER_PASSWORD`.
- Відповіді при відмові у доступі повертаються у JSON:

| Ситуація | Код |
|---|---|
| Немає заголовка `Authorization` | **401 Unauthorized** |
| Неправильний логін або пароль | **401 Unauthorized** |
| `user` намагається створити, змінити або видалити дані | **403 Forbidden** |

```json
{
  "timestamp": "2026-10-13T22:10:05",
  "status": 401,
  "error": "Unauthorized",
  "message": "Потрібна авторизація: вкажіть правильний логін і пароль (Basic Auth)",
  "path": "/api/trips"
}
```

Без авторизації залишились лише `GET /api/health` і головна сторінка (браузер сам попросить логін і пароль, коли сторінка звернеться до API).

### 10 HTTP-запитів (лаба №3)

Файли: `postman/Travel-Planner-Basic-Auth.postman_collection.json` (Postman) і `http-requests/basic-auth.http` (IntelliJ IDEA).

| № | Авторизація | Запит | Очікується |
|---|---|---|---|
| 1 | немає | `GET /api/trips` | 401 |
| 2 | admin / неправильний пароль | `GET /api/trips` | 401 |
| 3 | user | `GET /api/trips` | 200 |
| 4 | user | `GET /api/trips/1/destinations` | 200 |
| 5 | user | `POST /api/trips` | 403 |
| 6 | admin | `POST /api/trips` | 201 |
| 7 | admin | `PUT /api/trips/{tripId}` | 200 |
| 8 | admin | `POST /api/trips/{tripId}/destinations` | 201 |
| 9 | user | `DELETE /api/trips/{tripId}` | 403 |
| 10 | admin | `DELETE /api/trips/{tripId}` | 204 |

**Як запустити в Postman:** *Import* → файл колекції → **Run collection** → **Run**. Логіни й паролі вже налаштовані у змінних колекції, id створеної подорожі підставляється автоматично. Кожен запит перевіряє очікуваний код відповіді.

**Як додати Basic Auth вручну:** вкладка **Authorization** → Type **Basic Auth** → Username / Password. Postman сам додасть заголовок `Authorization: Basic <base64(логін:пароль)>`.

---

## Що зроблено в лабораторній №2

- Підключено базу даних **PostgreSQL** через **Spring Data JPA**.
- Таблиці й тестові дані створюються автоматично міграціями **Flyway** (`src/main/resources/db/migration`).
- Повний **CRUD** (Create, Read, Update, Delete) для трьох пов'язаних сутностей: **Trip → Destination → Place**.
- **Валідація** вхідних даних: обов'язкові поля, довжина, діапазони, логіка дат.
- Єдиний формат **помилок** (400, 404) у JSON.
- Готові **HTTP-запити**: файли `.http` для IntelliJ IDEA та колекція **Postman**.

---

## Технології

| Технологія | Версія |
|---|---|
| Java (JDK) | 25 |
| Spring Boot | 4.1.1 (Web MVC, Data JPA, Validation, Flyway) |
| PostgreSQL | 14+ (перевірено на 16) |
| Lombok | у складі Spring Boot |
| Maven | через Maven Wrapper (`mvnw`) |

---

## Інструкція по запуску

### Крок 1. Запустити PostgreSQL і створити базу `travel_planner`

**Варіант А: через Docker (найпростіше).** У корені проєкту виконати:
```bash
docker compose up -d
```
Буде створено базу `travel_planner` з користувачем `postgres` і паролем `postgres` на порту 5432.

**Варіант Б: встановлений PostgreSQL.** Створити базу через pgAdmin або psql:
```sql
CREATE DATABASE travel_planner;
```

### Крок 2. Перевірити логін і пароль до БД

За замовчуванням застосунок підключається з такими параметрами (`src/main/resources/application.properties`):

| Параметр | Значення за замовчуванням | Змінна середовища |
|---|---|---|
| URL | `jdbc:postgresql://localhost:5432/travel_planner` | `DB_URL` |
| Користувач | `postgres` | `DB_USERNAME` |
| Пароль | `postgres` | `DB_PASSWORD` |

Якщо у вашого PostgreSQL інший пароль, задайте змінну `DB_PASSWORD` (у IntelliJ: *Run → Edit Configurations → Environment variables*) або змініть значення в `application.properties`.

### Крок 3. Запустити застосунок

**IntelliJ IDEA:** відкрити `src/main/java/org/example/turism_app/TurismAppApplication.java` і натиснути **Run ▶**.

**Командний рядок:**
```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

Під час першого запуску Flyway сам створить таблиці й додасть тестові дані (3 подорожі, 4 міста, 6 місць). У консолі мають з'явитися рядки:
```
Successfully applied 2 migrations to schema "public"
Tomcat started on port 8080
```

### Крок 4. Перевірити

- http://localhost:8080/api/health: працює без авторизації
- http://localhost:8080/api/trips: браузер попросить логін і пароль (`user` / `user123` або `admin` / `admin123`)
- http://localhost:8080: головна сторінка зі списком подорожей

---

## REST API

> Починаючи з лаби №3, усі запити нижче потребують Basic Authorization (див. вище).

### Trips: подорожі

| Метод | URL | Опис | Успіх |
|---|---|---|---|
| GET | `/api/trips` | Усі подорожі (можна `?status=PLANNED`) | 200 |
| GET | `/api/trips/{id}` | Одна подорож | 200 |
| POST | `/api/trips` | Створити подорож | 201 |
| PUT | `/api/trips/{id}` | Оновити подорож | 200 |
| DELETE | `/api/trips/{id}` | Видалити подорож разом з містами й місцями | 204 |

### Destinations: міста в подорожі

| Метод | URL | Опис | Успіх |
|---|---|---|---|
| GET | `/api/trips/{tripId}/destinations` | Міста подорожі | 200 |
| POST | `/api/trips/{tripId}/destinations` | Додати місто | 201 |
| GET | `/api/destinations/{id}` | Одне місто | 200 |
| PUT | `/api/destinations/{id}` | Оновити місто | 200 |
| DELETE | `/api/destinations/{id}` | Видалити місто разом з місцями | 204 |

### Places: місця для відвідування

| Метод | URL | Опис | Успіх |
|---|---|---|---|
| GET | `/api/destinations/{destinationId}/places` | Місця в місті | 200 |
| POST | `/api/destinations/{destinationId}/places` | Додати місце | 201 |
| GET | `/api/places/{id}` | Одне місце | 200 |
| PUT | `/api/places/{id}` | Оновити місце | 200 |
| PATCH | `/api/places/{id}/visit` | Позначити відвіданим (+ оцінка) | 200 |
| DELETE | `/api/places/{id}` | Видалити місце | 204 |

### Інше

| Метод | URL | Опис |
|---|---|---|
| GET | `/api/health` | Перевірка, що сервер працює |

### Приклад: створення подорожі

```http
POST /api/trips
Content-Type: application/json

{
  "title": "Київ — вихідні",
  "description": "Музеї, лавра і Поділ",
  "startDate": "2026-12-18",
  "endDate": "2026-12-21",
  "budget": 6000,
  "status": "PLANNED"
}
```

Відповідь `201 Created`:
```json
{
  "id": 4,
  "title": "Київ — вихідні",
  "description": "Музеї, лавра і Поділ",
  "startDate": "2026-12-18",
  "endDate": "2026-12-21",
  "budget": 6000,
  "status": "PLANNED",
  "createdAt": "2026-10-08T20:30:00"
}
```

### Допустимі значення

- `status` подорожі: `PLANNED`, `ONGOING`, `COMPLETED`
- `category` місця: `MUSEUM`, `FOOD`, `NATURE`, `LANDMARK`, `OTHER`
- Дати у форматі `yyyy-MM-dd`

---

## Валідація і помилки

| Правило | Код |
|---|---|
| Обов'язкові поля (`title`, дати, `city`, `country`, `name`, `category`) | 400 |
| Бюджет і вартість ≥ 0, оцінка від 1 до 5 | 400 |
| Дата завершення не раніше дати початку | 400 |
| Дати міста в межах дат подорожі | 400 |
| Запланована дата місця в межах перебування в місті | 400 |
| Оцінку можна ставити лише відвіданому місцю | 400 |
| Некоректний JSON, дата або значення enum | 400 |
| Запис з таким id не існує | 404 |

Приклад відповіді з помилкою:
```json
{
  "timestamp": "2026-10-08T20:31:12",
  "status": 400,
  "error": "Bad Request",
  "message": "Помилка валідації даних",
  "fieldErrors": {
    "title": "Назва обов'язкова",
    "budget": "Бюджет не може бути від'ємним"
  }
}
```

---

## Структура бази даних

```
trips (подорожі)
 └── destinations (міста)          trip_id → trips.id, ON DELETE CASCADE
      └── places (місця)           destination_id → destinations.id, ON DELETE CASCADE
```

- **trips**: id, title, description, start_date, end_date, budget, status
- **destinations**: id, city, country, arrival_date, departure_date, trip_id
- **places**: id, name, category, planned_date, cost, visited, rating, destination_id
- у кожній таблиці (лаба №4): **created_by, created_at, updated_by, updated_at**

---

## Структура проєкту

```
Turism_APP/
├── docker-compose.yml                    # PostgreSQL у Docker
├── http-requests/annotations.http        # 10 HTTP-запитів до маршрутів з анотаціями (лаба №6)
├── http-requests/multi-user.http         # 10 HTTP-запитів за ролями (лаба №5)
├── http-requests/csrf-audit.http         # 5 HTTP-запитів (лаба №4)
└── src/main/
    ├── java/org/example/turism_app/
    │   ├── config/                       # Spring Security: Basic Auth, CSRF, аудит, 401/403
    │   ├── controller/                   # REST-контролери (HTTP → сервіс)
    │   │   ├── TripController.java
    │   │   ├── DestinationController.java
    │   │   ├── PlaceController.java
    │   │   └── HealthController.java
    │   ├── service/                      # бізнес-логіка і перевірки
    │   ├── repository/                   # доступ до БД (Spring Data JPA)
    │   ├── model/                        # JPA-сутності і enum-и
    │   ├── dto/                          # об'єкти запитів і відповідей
    │   └── exception/                    # винятки і глобальний обробник помилок
    └── resources/
        ├── application.properties
        ├── db/migration/                 # SQL-міграції Flyway
        │   ├── V1__create_tables.sql
        │   ├── V2__insert_sample_data.sql
        │   ├── V3__add_audit_columns.sql      # поля аудиту (лаба №4)
        │   └── V4__create_audit_log.sql       # журнал аудиту (лаба №10)
        └── static/index.html             # головна сторінка
src/test/java/org/example/turism_app/
└── security/TripAccessTest.java          # 10 JUnit-тестів доступу (лаба №7)
```

**Як проходить запит:** журнал аудиту → перевірка CSRF-токена → Spring Security перевіряє логін, пароль і роль → `Controller` приймає HTTP-запит і перевіряє DTO (`@Valid`) → `Service` перевіряє бізнес-правила → `Repository` звертається до PostgreSQL → у відповідь повертається DTO у форматі JSON.

---

## Можливі проблеми

| Проблема | Рішення |
|---|---|
| `Connection to localhost:5432 refused` | PostgreSQL не запущений, див. крок 1 |
| `password authentication failed for user "postgres"` | Неправильний пароль, задайте `DB_PASSWORD` (крок 2) |
| `database "travel_planner" does not exist` | Створіть базу (крок 1) |
| `Port 8080 was already in use` | Додайте `server.port=8081` в `application.properties` |
| `401 Unauthorized` у Postman | Перевірте вкладку *Authorization*: Type = Basic Auth, правильні логін і пароль |
| `403 Forbidden` на POST / PUT / PATCH | Дозволено лише `admin` і `superadmin`; також перевірте заголовок `X-XSRF-TOKEN` (спершу виконайте GET-запит) |
| `403 Forbidden` на DELETE | Видаляти може лише `superadmin` |
| `invalid target release: 25` | Встановіть JDK 25 і виберіть його в *File → Project Structure → SDK* |

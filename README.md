# Система учета для компьютерного клуба (CyberClub)

Веб-приложение на чистом **Java SE** (без фреймворков и ORM) для контроля игровых зон компьютерного клуба: учет игровых зон, тарифов, игровых мест, оставшегося времени сессий, статусов оплаты и разграничение прав доступа.

## Стек технологий
- **Язык:** Java 21 LTS (совместимо с JDK 21–27 через `<maven.compiler.release>21</maven.compiler.release>`)
- **Сборка:** Maven
- **СУБД:** H2 в файловом режиме (`jdbc:h2:file:./data/cyberclub`)
- **Работа с БД:** чистый JDBC (`PreparedStatement`, `try-with-resources`)
- **Интерфейс:** встроенный `com.sun.net.httpserver.HttpServer` + HTML5, CSS3, JavaScript (`fetch` API)
- **JSON:** Gson
- **Безопасность:** `PBKDF2WithHmacSHA256` + `SecureRandom` (уникальная соль)

## Схема базы данных (5 таблиц, 3НФ)
1. **`users`** — учетные записи сотрудников (`id`, `username`, `password_hash`, `password_salt`, `role`, `created_at`).
2. **`gaming_zones`** — игровые зоны (`id`, `name`, `description`).
3. **`tariffs`** — тарифы (`id`, `name`, `hourly_rate` DECIMAL(10,2), `description`).
4. **`workstations`** — игровые места (`id`, `zone_id` FK -> `gaming_zones.id`, `seat_number`, `specs`, `status`).
5. **`gaming_sessions`** — игровые сессии (`id`, `workstation_id` FK -> `workstations.id`, `tariff_id` FK -> `tariffs.id`, `client_name`, `start_time`, `end_time`, `total_cost` DECIMAL(10,2), `payment_status`).

## Тестовые учетные записи
| Роль | Логин | Пароль | Права доступа |
|---|---|---|---|
| **ADMIN** | `admin` | `admin123` | Полный доступ: зоны, тарифы, места, сессии |
| **OPERATOR** | `operator` | `oper123` | Просмотр зон/тарифов/мест, управление сессиями и оплатами |

## Сборка и запуск
1. Откройте папку проекта `cyberclub` в IntelliJ IDEA как Maven-проект (или используйте терминал с JDK 21+ и Maven).
2. При необходимости скопируйте `config.properties.example` в `config.properties` (файл уже подготовлен для локального запуска).
3. Запустите класс `com.cyberclub.Main` в IntelliJ IDEA или выполните команду:
   ```bash
   mvn compile exec:java
   ```
4. Откройте в браузере: `http://localhost:8080`
5. При первом запуске БД автоматически создастся в `./data/cyberclub.mv.db` и заполнится тестовыми данными.

## Использование ИИ
В процессе работы использовался ИИ-ассистент (Gemini) как справочник по синтаксису `HttpServer`, JDBC, `PBKDF2WithHmacSHA256` и для подготовки тестовых SQL-данных.

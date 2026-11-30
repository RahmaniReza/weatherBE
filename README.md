# Weather Backend (Ktor + Koin + PostgreSQL + WeatherAPI.com)

A Ktor backend service featuring JWT authentication, PostgreSQL persistence via Exposed + HikariCP, Koin dependency injection, user profile management, and live weather data from [WeatherAPI.com](https://www.weatherapi.com/).

## Architecture
- **Web Server:** Ktor 3 (Netty)
- **Dependency Injection:** Koin (`koin-ktor`)
- **Database:** PostgreSQL + HikariCP + JetBrains Exposed (`users` & `user_profiles` tables)
- **Auth:** JWT (`ktor-server-auth-jwt`) + BCrypt password hashing
- **Weather Provider:** Ktor `HttpClient` (CIO) calling `https://api.weatherapi.com/v1`

## Getting Started

1. **Start PostgreSQL:**
   ```bash
   docker compose up -d
   ```

2. **Run the Ktor server:**
   ```bash
   ./gradlew run
   ```
   Configuration is read from `src/main/resources/application.yaml` (and can be overridden with environment variables `DATABASE_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `WEATHER_API_KEY`).

3. **Run tests:**
   ```bash
   ./gradlew test
   ```

## Endpoints
- `GET /health` — Health check
- `POST /auth/register` — Register user & create initial profile in PostgreSQL
- `POST /auth/login` — Authenticate and receive JWT
- `GET /profile` *(Auth)* — Fetch authenticated user's persisted profile
- `PUT /profile` *(Auth)* — Update `fullName`, `bio`, `defaultCity`, `temperatureUnit` (`C` or `F`)
- `GET /weather/current?city=...&unit=...&aqi=...` *(Auth)* — Current weather (defaults to user's saved `defaultCity` and `temperatureUnit`)
- `GET /weather/forecast?city=...&days=3&unit=...` *(Auth)* — Multi-day forecast
- `GET /weather/search?q=...` *(Auth)* — Location autocomplete/search

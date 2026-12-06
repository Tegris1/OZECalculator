# OZE Calculator · Recruitment task

A web application for the Codibly IT Academy 2026 recruitment task. It shows Great Britain's electricity generation mix, finds the cleanest time to charge an electric vehicle, and lets drivers reserve a charger.

[Live app: https://ozecalculator.netlify.app/](https://ozecalculator.netlify.app/) · [Backend API: https://ozecalculator.onrender.com/api/chargers](https://ozecalculator.onrender.com/api/chargers)

---

## Frontend

### Tech stack

- **Language and UI** — TypeScript and React
- **Build and package manager** — Vite and npm
- **Styling and charts** — CSS and a custom SVG chart
- **Hosting** — Netlify

### Features

- **Three-day energy mix** — Explore the half-hour generation mix for today, tomorrow, and the day after. Daily clean-energy shares highlight the cleanest day among days with complete data and flag incomplete days.
- **EV charging calculator** — Find the cleanest continuous window for 1–6 hours of charging over the next two forecast days. The result gives the start, end, and average clean-energy share.
- **Charger calendar and reservations** — Browse occupied times on the public weekly calendar. Sign in to book a charger at a time of your choice and view or cancel your reservations.

### Component documentation

#### `GenerationMixSection`

Fetches the half-hour chart data and the three daily clean-energy summaries. Provides refresh and retry actions.

- **Props** — `language: Language`

#### `MixChart`

Draws the energy sources as stacked areas, with gaps where data is missing.

- **Props** — `days: DailyMix[]`, `language: Language`

#### `ChargingWindowForm`

Sends the selected duration to the backend and displays the recommended window.

- **Props** — `language: Language`

#### `ChargerReservations`

Loads the charger catalog, displays the public calendar and personal reservations, and refreshes the lists after a booking or cancellation.

- **Props** — `language: Language`, `token: string | null`, `onSessionExpired: (token: string) => void`

#### `AccountAccess`

Provides the registration and sign-in dialog, account details, and sign-out. The dashboard shares the authenticated session with the reservation section.

- **Props** — `language: Language`, `session: AccountSession | null`, `setSession`

---

## Backend

### Tech stack

- **Language and framework** — Java 25 and Spring Boot 4.2
- **Build** — Maven Wrapper
- **Persistence** — PostgreSQL on Neon, accessed through JPA
- **Hosting** — Render using Docker

### Hexagonal architecture

| Layer | Main responsibilities |
| --- | --- |
| Domain | `GenerationSlot`, `DailyGenerationSummary`, and `ChargingWindowCalculator` model the data and calculate energy shares and charging windows. |
| Application | `GetDailyMix`, `GetOptimalChargingWindow`, `BookCharger`, and `CancelBooking` coordinate use cases. Ports such as `GenerationMixSource` and `ChargerReservationStore` define their dependencies. |
| Adapters | Spring REST controllers handle HTTP, `GenerationMixAdapter` reads the british grid energy generation mix api, and `JpaChargerReservationStore` persists bookings. |

The charging calculator compares contiguous half-hour slots and can select a window across midnight. Clean energy includes biomass, nuclear, hydro, wind, and solar. The backend locks the charger during availability checks and booking creation to prevent concurrent overlapping reservations. An empty charger catalog is seeded with three sample chargers.

#### Why hexagonal architecture?

The backend has two external dependencies with different responsibilities. The grid API supplies forecast data, while PostgreSQL stores bookings. The application uses ports to keep those integrations outside the charging and reservation rules. For example, `CachedGenerationMixSource` wraps `GenerationMixAdapter` behind the same `GenerationMixSource` port, so caching is configured at the adapter boundary. The charging calculator can also be tested directly with fixed half-hour slots, giving repeatable results even when the real forecast changes throughout the day.

The ports also make it easier to change providers. Switching to another forecast API mainly requires a new `GenerationMixSource` adapter. Moving bookings to a different database mainly requires an adapter that implements `ChargerReservationStore` and preserves its booking and availability guarantees.

### API endpoints

| Method and path | Description |
| --- | --- |
| `GET /api/getMix` | Returns half-hour generation data for three London calendar days. |
| `GET /api/energy/daily-mix?date=YYYY-MM-DD` | Returns average generation percentages by source for a complete day. |
| `GET /api/energy/daily-clean-percentage?date=YYYY-MM-DD` | Returns the average clean-energy percentage for a complete day. |
| `GET /api/energy/charging-window?hours=3&days=2` | Returns `instant`, `end`, and `averageCleanPercentage` for the best charging window. |
| `GET /api/chargers` | Lists the charger catalog. |
| `GET /api/chargers/reservations` | Lists bookings for the public calendar. |
| `GET /api/chargers/reservations/mine` | Lists reservations belonging to the signed-in user. |
| `POST /api/chargers/{chargerId}/reservations` | Creates a booking from `startDate` and `endDate` values. |
| `DELETE /api/chargers/reservations/{reservationId}` | Cancels a reservation owned by the signed-in user. |
| `POST /api/auth/register` · `POST /api/auth/login` · `GET /api/auth/me` | Creates an account, issues a JWT, or returns the signed-in user's profile. |

Send the JWT as an `Authorization: Bearer <token>` header for personal reservations, booking and cancellation, and profile requests.

### Error handling

| Status | Example |
| --- | --- |
| `204 No Content` | Incomplete daily data, no continuous charging window, or successful cancellation. |
| `400 Bad Request` | Invalid duration or a booking start in the past. |
| `401 Unauthorized` | Missing or expired token on a protected endpoint. |
| `404 Not Found` | Charger or reservation unavailable to the caller. |
| `409 Conflict` | Charger already booked for part of the selected time. |

---

## Extras

- **Polish and English** — The initial language follows browser preferences, and the language switcher remembers the user's choice.
- **Responsive and keyboard-friendly UI** — The chart adapts its legend to the available space.
- **JWT sessions** — Users can register and sign in. Session expiry also clears the personal reservations view.
- **Cache** — The backend caches complete daily generation data for two minutes and the charger catalog for five minutes.

---

## Local setup

Use Docker Compose for the backend and PostgreSQL, and Node.js 24 with npm for the frontend.

1. For a local database, create an env file with these keys.

   ```dotenv
   POSTGRES_DB=oze
   POSTGRES_USER=oze
   POSTGRES_PASSWORD=oze-local
   DATABASE_JDBC_URL=jdbc:postgresql://db:5432/oze
   DATABASE_USERNAME=oze
   DATABASE_PASSWORD=oze-local
   ```

2. From `OZEBackend`, run `docker compose up --build`.
3. From `OZEFrontend`, run `npm i` and then `npm run dev`.

The frontend runs at `http://localhost:5173`. Vite forwards `/api/*` to Spring Boot at `http://localhost:8080`. In production, Netlify routes the same paths to Render.

## Tests

- **Frontend** — Run `npm test` from `OZEFrontend`. Vitest, React Testing Library, and MSW cover the two-day charging search, the cleanest-day comparison, failed API requests, booking and cancellation, and session expiry.
- **Backend** — With JDK 25 and local PostgreSQL running, set `DATABASE_JDBC_URL=jdbc:postgresql://127.0.0.1:5432/oze` and provide the local database credentials. Run `./mvnw test` from `OZEBackend`, or `./mvnw.cmd test` in PowerShell. Tests cover energy calculations, invalid and overlapping bookings, cancellation ownership, and JWT authentication.

These cases check that the dashboard handles incomplete forecasts, recommends a continuous charging window, and shows only the signed-in user's private bookings.

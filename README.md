# Parking Garage

Core functionality of a parking garage: simulated entry and exit gates driven by licence
plate, spot selection, and automatic pricing.

- **Backend**: Java 21, Spring Boot 3, Spring Data JPA, PostgreSQL, Flyway
- **Frontend**: React + TypeScript, Vite

## What the application does

The application runs a small parking garage with five spots. Drivers use the entry and exit
gates in the browser: at the entry gate they type their licence plate and pick a free spot,
and at the exit gate the same plate ends the parking and shows a receipt with the duration
and the price, calculated automatically from the time spent in the garage.

Attendants sign in to a separate admin view that shows every car currently in the garage
and its running total, and lets them fix the mistakes that happen at a real gate: a
mistyped plate, a car that left without checking out, or a parking recorded by accident.

## Usage

The user interface is in Finnish. The **Portit** (gates) tab opens first.

### Parking a car

1. The entry gate (**Sisääntuloportti**) shows how many spots are free, for example
   *Vapaita paikkoja: 4 / 5*.
2. Type a licence plate, such as `ABC-123`, into the **Rekisterinumero** field.
3. Pick a free spot under **Valitse pysäköintipaikka**. Occupied spots cannot be selected.
4. Press **Aja sisään**. The car is now in the garage and its spot is shown as taken.

When all five spots are taken, the gate shows *Halli on täynnä* (the garage is full). A
plate that is already in the garage cannot enter again.

### Leaving the garage

1. At the exit gate (**Uloskirjautumisportti**), type the same licence plate.
2. Press **Aja ulos**.
3. The receipt shows how long the car was parked and the price (**Hinta**). The spot is
   free again.

The price follows the rates under [Capacity and pricing](#capacity-and-pricing).

### Attendant view

The **Hallinta** tab is for the garage attendant and asks you to sign in first
(**Kirjaudu**). The view lists every car currently in the garage with its spot, licence
plate, arrival time, parking time and the price so far, and offers three actions per car:

- **Korjaa** – correct a licence plate that was typed wrong at the gate, then **Tallenna**.
- **Kirjaa ulos** – check out a car that left without using the exit gate; the price is
  shown afterwards.
- **Poista** – remove a parking recorded by mistake. It is deleted without a price, after
  you confirm.

**Kirjaudu ulos** in the top bar signs you out.

## Signing in

The first attendant account is created on startup from `app.default-user.username` and
`app.default-user.password`, which default to `vahtimestari` / `vaihda-tama` locally. A
deployment **must** override them with `APP_DEFAULTUSER_USERNAME` and
`APP_DEFAULTUSER_PASSWORD`; the defaults exist so a fresh checkout runs, not to be used.
The configured password is applied on every startup, so changing it and restarting the
application changes the attendant's password.

Only a BCrypt hash is stored, and no credentials appear in the repository or in any
migration.

## Running locally

### Database

```
docker compose up -d
```

PostgreSQL on port 5432, with the credentials the backend defaults to. The data lives in a
named volume and survives restarts. Flyway applies the schema when the backend starts.

### Backend (port 8080)

```
cd backend
./mvnw spring-boot:run
```

### Frontend (port 5173)

```
cd frontend
npm install
npm run dev
```

The Vite dev server proxies `/api` calls to `http://localhost:8080`.

### Tests

```
cd backend
./mvnw test
```

The unit tests need nothing, but the Spring tests start a PostgreSQL container through
Testcontainers, so Docker has to be running. They use their own container and leave the
development database alone.

```
cd frontend
npm test
```

The frontend tests run in jsdom under Vitest and stub the API, so they need neither a
database nor a running backend.

### As a container

```
docker build -t parking-garage .
docker run --network <compose-network> -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/parkinggarage \
  -e SPRING_DATASOURCE_USERNAME=parkinggarage \
  -e SPRING_DATASOURCE_PASSWORD=parkinggarage \
  -e APP_DEFAULTUSER_PASSWORD=<a password of your choosing> \
  parking-garage
```

The image build compiles the frontend and places it in the backend's static resources, so
the container serves the UI and the API from a single port. Being same-origin is why the
application carries no CORS configuration. It runs as an unprivileged UID in the root
group, which is what OpenShift requires.

## Capacity and pricing

- Capacity: 5 parking spots (numbered 1–5)
- First 3 hours: €0.50 per started 10 min
- Hours after that: €0.30 per started 10 min

For example, 3 h 5 min of parking = 18 blocks at €0.50 + 1 block at €0.30 = €9.30.

The price is computed to the second, because a block is *started*: 10 min 1 s already counts
as two started blocks. Every parking costs at least one block (€0.50), however short.

## REST API

| Method | Path                  | Description                                    |
|--------|-----------------------|------------------------------------------------|
| GET    | `/api/parking/status` | Capacity, number of occupied spots, whether full |
| GET    | `/api/parking/spots`  | Occupancy of spots 1–5                         |
| POST   | `/api/parking/entry`  | `{ licensePlate, spotNumber }` → parking starts |
| POST   | `/api/parking/exit`   | `{ licensePlate }` → parking ends, returns the price |

Attendant operations on parkings in progress live under their own prefix and require a
signed-in session.

| Method | Path               | Description                                      |
|--------|--------------------|--------------------------------------------------|
| POST   | `/api/auth/login`  | `{ username, password }` → opens a session       |
| POST   | `/api/auth/logout` | Ends the session                                  |
| GET    | `/api/auth/me`     | The signed-in user, or `401 UNAUTHENTICATED`      |

| Method | Path                            | Description                                   |
|--------|---------------------------------|-----------------------------------------------|
| GET    | `/api/admin/parkings`           | Parkings in progress with a running total      |
| PATCH  | `/api/admin/parkings/{id}`      | `{ licensePlate }` → corrects a plate typed wrong at the gate |
| POST   | `/api/admin/parkings/{id}/exit` | Ends a parking for a car that left without checking out |
| DELETE | `/api/admin/parkings/{id}`      | Removes a parking that should never have been recorded |

The session is carried in an HttpOnly, SameSite=Lax cookie. Because a cookie travels with
cross-site requests too, the admin and auth endpoints also require a CSRF token: the server
publishes it in a readable `XSRF-TOKEN` cookie and expects it back in an `X-XSRF-TOKEN`
header. The gate endpoints are exempt — they are unauthenticated, so there is no session for
a forged request to ride on.

Licence plates are normalised in the service layer (whitespace trimmed, upper-cased), so
`abc-123` and ` ABC-123 ` mean the same car no matter which client sends the request.

Errors are returned as `{ "error": "<CODE>", "message": "..." }` with the statuses
`409 SPOT_OCCUPIED`, `409 ALREADY_PARKED`, `404 SPOT_NOT_FOUND`, `404 SESSION_NOT_FOUND`,
`400 VALIDATION_ERROR`, `401 BAD_CREDENTIALS` (wrong username or password) and
`401 UNAUTHENTICATED` (an admin endpoint called without a session).

The errors Spring handles itself follow the same shape (`400 BAD_REQUEST` for malformed
JSON, `404 NOT_FOUND`, `405 METHOD_NOT_ALLOWED`, `415 UNSUPPORTED_MEDIA_TYPE`), as do
unexpected errors (`500 INTERNAL_ERROR`). That way the UI always has a message to show.
These generic messages are in English; the domain messages above are in Finnish, since they
are shown to the end user.

## Concurrency

Two invariants are enforced by the database rather than by application logic: one active
parking per spot, and one per licence plate. Both are unique constraints on the
`parking_session` table, targeting columns that only hold a value while a parking is in
progress. The checks in the application produce clear error messages in the ordinary case,
but correctness does not rest on them — they cannot cover the window between the check and
the write.

Exit additionally takes a pessimistic row lock (`SELECT ... FOR UPDATE`), because two
concurrent exits target the same row and a unique constraint cannot prevent one row from
being updated twice (the customer would be charged twice).

The solution does not rely on JVM-level locking, so it also works with more than one
application instance. This is verified by the `ParkingServiceConcurrencyTest` tests.

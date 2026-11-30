# Exercise 11 — Build the Frontend (React + Vite)

## Goal

Build a small React frontend (scaffolded with Vite) that talks to the Spring Boot backend from
`10-Exercise-build-the-be.md` over HTTP/REST. The frontend lets a user create accounts, deposit and
withdraw money, and see balances — using nothing but the JSON API the backend already exposes.

This exercise is about the **client side of the same contract** you designed in Exercise 10: no new
domain logic, no server code. If an endpoint doesn't behave the way the UI needs, the fix belongs in
the backend (or in how the frontend calls it) — the frontend must not fake business logic that
belongs on the server.

## Prerequisites / current state

- The backend from Exercise 10 is implemented and runnable (`./mvnw spring-boot:run`, serving on
  `localhost:8080`), including CORS allowing `localhost:5173`.
- Node.js (LTS) and npm are installed (`node -v`, `npm -v`).
- You know the actual shape of your backend's endpoints (path, body, response) — use *your*
  implementation from Exercise 10 as the source of truth, not just the suggested table below.

### What already exists

- A working REST API for accounts (create, deposit, withdraw, balance) and bank-level queries
  (total balance, top 5 highest/lowest), returning JSON DTOs and JSON error bodies
  (`{ "error": "message" }`) on 4xx.
- No frontend code anywhere in the repository yet.

## Tasks

### 1. Scaffold the project

Create the frontend as its own npm project in a `frontend/` folder at the repository root (sibling to
`pom.xml`, not inside `src/`):

```bash
npm create vite@latest frontend -- --template react
cd frontend
npm install
npm run dev
```

Confirm the default Vite page loads at `http://localhost:5173` before touching any code.

### 2. Configure the API base URL

Don't hardcode `http://localhost:8080` inside components. Add a Vite env variable instead:

- `frontend/.env` → `VITE_API_BASE_URL=http://localhost:8080`
- Read it via `import.meta.env.VITE_API_BASE_URL`.

This keeps the frontend portable if the backend later runs on a different host/port (e.g. in CI or
behind a reverse proxy).

### 3. Build a thin API client

Create `src/api/bankApi.js` (or `.ts` if you use the TypeScript template) — one module that wraps
every backend call. No component should call `fetch`/`axios` directly; they all go through this
module. Suggested shape, matching the endpoints from Exercise 10:

```js
const BASE_URL = import.meta.env.VITE_API_BASE_URL;

async function request(path, options = {}) {
  const res = await fetch(`${BASE_URL}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  const body = await res.json().catch(() => null);
  if (!res.ok) {
    throw new Error(body?.error ?? `Request failed with status ${res.status}`);
  }
  return body;
}

export const createAccount = (type, body) =>
  request(`/accounts/${type}`, { method: 'POST', body: body && JSON.stringify(body) });

export const getBalance = (id) => request(`/accounts/${id}/balance`);

export const deposit = (id, amount, date) =>
  request(`/accounts/${id}/deposit`, { method: 'POST', body: JSON.stringify({ amount, date }) });

export const withdraw = (id, amount, date) =>
  request(`/accounts/${id}/withdraw`, { method: 'POST', body: JSON.stringify({ amount, date }) });

export const getBankTop5 = (direction) => request(`/bank/top5/${direction}`);
```

Adjust paths/payloads to match what you actually built in Exercise 10 — the point is the **pattern**
(one client module, `fetch`/`axios` never called from a component, backend error messages surfaced
instead of swallowed), not this exact code.

### 4. Account creation form

A component that lets the user pick an account type (savings / promo-youth / salary) and submit the
creation request. On success, display the returned account id prominently (the user will need it for
every later action — consider storing the last-created id in state so it pre-fills the next form).

### 5. Balance lookup

A component with an account-id input and a "check balance" action, calling `getBalance` and
displaying the result. Handle the "unknown id" case explicitly: show the backend's error message
(from the 404 JSON body), not a raw network error or a blank screen.

### 6. Deposit / withdraw form

A component with amount (and optionally date) inputs and two actions (deposit, withdraw) against a
given account id. After a successful call, update the displayed balance from the response — don't
just trust the value the user typed.

### 7. Loading and error states

Every API call has three states: loading, success, error. At minimum:

- Disable the submit button (or show a spinner) while a request is in flight.
- On error, show the message from the backend's JSON error body in the UI.
- On success, clear any previous error.

### 8. Bank overview (optional but recommended)

A component listing the top 5 highest/lowest balances (`GET /bank/top5/highest` and `/lowest`),
refreshed after any deposit/withdraw so the list doesn't go stale.

### 9. Manual end-to-end check

With backend and frontend both running:

1. Create an account of each type, confirm each returns a distinct id.
2. Deposit into one account, confirm the displayed balance updates.
3. Withdraw more than the balance allows, confirm the UI shows the backend's error message instead
   of crashing or showing nothing.
4. Look up an unknown account id, confirm the 404 case is handled gracefully.
5. Open the browser's Network tab and confirm requests go to `localhost:8080` with no CORS errors in
   the console.

## Out of scope for this exercise

- Authentication/authorization/login screens.
- Client-side routing (a single page with a few sections is enough).
- State management libraries (Redux, Zustand, …) — `useState`/`useEffect` is enough at this scale.
- Styling frameworks — plain CSS or nothing is fine; this exercise is about data flow, not visuals.
- Deployment/build pipeline beyond `npm run build`.

## Acceptance criteria

- [ ] `npm run dev` in `frontend/` starts the app on `localhost:5173`.
- [ ] The API base URL comes from an env variable, not a hardcoded string in component code.
- [ ] All backend calls go through one API client module — no `fetch`/`axios` inside components.
- [ ] Account creation, balance lookup, deposit, and withdraw all work end-to-end against the real
      backend (not mocked).
- [ ] Backend error messages (4xx JSON bodies) are surfaced in the UI, not swallowed or shown as
      generic/blank failures.
- [ ] Loading state is visible for at least one in-flight request (button disabled or spinner).
- [ ] No CORS errors in the browser console during the manual end-to-end check.

## Stretch goals (optional)

- Add `GET /accounts/{id}/bookings` support and render the transaction history as a list/table.
- Add client-side form validation (e.g. reject negative amounts) *in addition to* relying on the
  backend's validation — never *instead of* it.
- Switch the API client to `axios` and compare ergonomics with the `fetch`-based version.
- Add a couple of component tests with Vitest + React Testing Library, mocking `bankApi.js`.
- Convert the project to TypeScript and type the DTOs returned by the backend.
- Add a `docker-compose.yml` that runs backend and frontend together for local development.

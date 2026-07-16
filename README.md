# Parallel File Downloader

A full-stack SaaS-style app for downloading files faster by splitting them into
parallel chunks. Java Spring Boot backend (JWT auth + a real multi-threaded
Range-request downloader) with a React (Vite) dark-glassmorphism frontend.

## Project Structure

```
parallel-file-downloader/
├── backend/                  Spring Boot API (Java 17, Maven)
│   └── src/main/java/com/pfd/
│       ├── entity/            User, Download
│       ├── repository/        Spring Data JPA repositories
│       ├── dto/                Request/response objects
│       ├── security/          JwtUtil, JwtAuthFilter
│       ├── config/            SecurityConfig
│       ├── service/            AuthService, DownloadService (parallel downloader), UserDetailsServiceImpl
│       ├── controller/        Auth, Download, Dashboard, User endpoints
│       └── exception/          Global exception handling
├── frontend/                 React (Vite) app
│   └── src/
│       ├── api/                Axios instance with JWT interceptor
│       ├── context/           AuthContext
│       ├── components/        Sidebar, Navbar, Layout, ProtectedRoute
│       ├── pages/             Login, Register, Dashboard, Downloader, History, Profile
│       └── styles/            index.css (theme)
└── database/
    └── schema.sql             MySQL schema (users, downloads)
```

## Features

- **Login / Register** — JWT-based authentication, passwords hashed with BCrypt.
- **Dashboard** — welcome message, total/active/completed download counts, recent downloads table.
- **Parallel Downloader** — enter a file URL, pick 2–8 threads, and the backend
  splits the file into byte ranges (`Range` header) downloaded concurrently into
  one local file. Live progress bar, pause, resume, and cancel.
- **Download History** — every download you've ever started, with size and status.
- **Profile** — edit your name and change your password.

## API Endpoints

| Method | Endpoint                  | Description                     |
|--------|----------------------------|----------------------------------|
| POST   | `/api/auth/register`       | Create an account, returns JWT  |
| POST   | `/api/auth/login`          | Log in, returns JWT              |
| GET    | `/api/dashboard`           | Dashboard stats + recent list    |
| POST   | `/api/downloads`           | Start a new download             |
| GET    | `/api/downloads`           | List your downloads              |
| PUT    | `/api/downloads/{id}/pause`| Pause a running download         |
| PUT    | `/api/downloads/{id}/resume`| Resume a paused download        |
| PUT    | `/api/downloads/{id}/cancel`| Cancel a download                |
| GET    | `/api/user/profile`        | Get your profile                 |
| PUT    | `/api/user/profile`        | Update name / password           |

All endpoints except `/api/auth/**` require a `Authorization: Bearer <token>` header.

## Prerequisites

- Java 17+
- Maven 3.8+ (or use the included wrapper if you add one)
- Node.js 18+
- MySQL 8+

## Database Setup

1. Start MySQL and run the schema:
   ```bash
   mysql -u root -p < database/schema.sql
   ```
   This creates the `pfd_db` database with `users` and `downloads` tables.
   (Spring Boot's `ddl-auto=update` will also auto-create/adjust these tables
   on startup if you skip this step.)

2. Update credentials if needed in
   `backend/src/main/resources/application.properties`:
   ```properties
   spring.datasource.username=root
   spring.datasource.password=root
   ```

## Steps to Run the Backend

```bash
cd backend
mvn spring-boot:run
```

The API starts on **http://localhost:8080**.

## Steps to Run the Frontend

```bash
cd frontend
npm install
npm run dev
```

The app starts on **http://localhost:5173** and proxies `/api` calls to the
backend automatically (see `vite.config.js`).

## Notes

- Downloaded files are written to a `downloads/` folder created next to wherever
  you run the backend from (`app.download.storage-dir` in `application.properties`).
- The parallel downloader keeps download state in memory while the backend is
  running; restarting the backend will require resuming any in-progress downloads.
- JWT secret in `application.properties` is a placeholder — replace it before
  any real deployment.

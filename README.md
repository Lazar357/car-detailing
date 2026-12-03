# Car Detailing Management System

A full-stack web application for managing a car detailing business. This project allows managing customers and their service bookings, featuring a Spring Boot backend and a clean HTML/JS frontend.

## 🚀 Features

- **Customer Management**: Create, read, update, and delete customer profiles.
- **Booking System**: Schedule detailing services for specific customers.
- **User Portal**: Registered users can see and cancel their own bookings.
- **Booking Lifecycle**: Confirmed, completed, cancelled and no-show states managed by admins.
- **Service Packages**: Support for different detailing levels (Basic, Standard, Premium).
- **Validation**: Server-side validation for all inputs.
- **Responsive UI**: Dark, mobile-friendly interface with shared design system.
- **Global Exception Handling**: Robust error management for seamless user experience.

## 🛠 Tech Stack

### Backend
- **Java 21**
- **Spring Boot 3.5.0**
- **Spring Data JPA**: For database interactions.
- **MySQL**: Persistent data storage.
- **Lombok**: To reduce boilerplate code.
- **Jakarta Validation**: For data integrity.

### Frontend
- **HTML5 & CSS3**
- **JavaScript (Fetch API)**: For asynchronous communication with the backend.

## 📋 Prerequisites

- **JDK 21** or higher
- **Maven 3.x**
- **MySQL Server**

## ⚙️ Configuration

1. **Database Setup**:
   - Create a MySQL database named `car_detailing`.
   - You can use the provided script in `databases/car_detailing.sql` to initialize the schema.

2. **Environment variables**:
   Credentials and secrets are no longer stored in the repository. Copy `.env.example` and set the values in your environment (most IDEs can load `.env` files automatically):
   ```bash
   cp .env.example .env
   ```
   Required variables:
   - `DB_URL` – JDBC URL, e.g. `jdbc:mysql://localhost:3306/car_detailing`
   - `DB_USERNAME` / `DB_PASSWORD` – database credentials
   - `JWT_SECRET` – random string with at least 32 characters (the application refuses to start without it)
   - `ADMIN_EMAIL` / `ADMIN_PASSWORD` – optional initial admin account (minimum 8-character password)

   If you prefer running from a shell, export the variables before starting the application:
   ```bash
   export DB_USERNAME=your_username
   export DB_PASSWORD=your_password
   export JWT_SECRET="$(openssl rand -base64 48)"
   ./mvnw spring-boot:run
   ```

3. **Tests**:
   Tests use an in-memory H2 database (profile `test`) and do not touch your MySQL data:
   ```bash
   ./mvnw test
   ```

## 🏃 Getting Started

1. Clone the repository:
   ```bash
   git clone <repository-url>
   ```
2. Navigate to the project directory:
   ```bash
   cd car-detailing
   ```
3. Build the project:
   ```bash
   ./mvnw clean install
   ```
4. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
5. Access the application:
   - Frontend: `http://localhost:8080/index.html`
   - API Base URL: `http://localhost:8080/api`

## 🔒 Production notes

- Copy `.env.example` to `.env` and replace every placeholder, especially `JWT_SECRET`
  (minimum 32 characters) and the optional `ADMIN_*` credentials used to seed the first admin.
- Add your real frontend origin(s) to `CORS_ALLOWED_ORIGINS`; the defaults only allow localhost.
- The frontend normally calls the same origin it is served from. If you host the static files on a
  different domain, add this to each page (or set `window.APP_CONFIG.apiBase` before `auth.js`):
  ```html
  <meta name="api-base" content="https://api.your-domain.com">
  ```
- Build a runnable artifact with `./mvnw clean package` and run it with
  `java -jar target/car-detailing-0.0.1-SNAPSHOT.jar`.
- Keep `JPA_DDL_AUTO=update` only for development; for a managed database prefer explicit
  schema migrations.

## 🛣 API Endpoints

### Authentication (`/api/auth`)
- `POST /api/auth/register` - Register a new user (always creates a `USER` account).
- `POST /api/auth/login` - Log in and receive a JWT (`Authorization: Bearer <token>`).
- `GET /api/auth/me` - Get the currently authenticated user.

### Customers (`/api/customers`) — admin only
- `GET /api/customers` - Retrieve all active customers.
- `GET /api/customers/{id}` - Get a specific customer.
- `POST /api/customers` - Create a customer.
- `PUT /api/customers/{id}` - Update customer details.
- `DELETE /api/customers/{id}` - Soft-delete a customer (blocked while active bookings exist).

### Bookings (`/api/booking`)
- `GET /api/booking` - Retrieve all bookings (admin only).
- `GET /api/booking/mine` - Retrieve the authenticated user's own bookings.
- `GET /api/booking/{id}` - Get a specific booking (admin only).
- `GET /api/booking/check?date=&time=` - Check slot availability (user or admin).
- `POST /api/booking` - Create a booking (user or admin). For `USER` accounts the customer data is taken from the authenticated account, so a user can only book in their own name.
- `PUT /api/booking/{id}` - Update a booking (admin only).
- `POST /api/booking/{id}/cancel` - Cancel a booking (owner or admin). The slot is released immediately.
- `PATCH /api/booking/{id}/status` - Change booking status (admin only).
- `DELETE /api/booking/{id}` - Permanently remove a booking from the listing (admin only).

Booking statuses: `PENDING`, `CONFIRMED` (default for new bookings), `COMPLETED`, `CANCELLED`, `NO_SHOW`.

Business rules enforced by the server: bookings are available Monday–Friday, 08:00–17:00, in 30-minute slots, and the same slot cannot be booked twice (cancelled bookings do not block a slot).

## 📂 Project Structure

- `src/main/java/.../controller`: REST API controllers.
- `src/main/java/.../entity`: Database models (Customer, Booking).
- `src/main/java/.../service`: Business logic layer.
- `src/main/java/.../repo`: JPA repositories.
- `src/main/java/.../dto`: Data Transfer Objects.
- `public/`: Frontend assets (HTML, shared `css/site.css`, JS, images).
- `public/js/auth.js`: JWT session handling, guarded pages and API base resolution.
- `public/js/ui.js`: shared toasts, confirmation dialogs and formatters.
- `databases/`: SQL scripts for database initialization.

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

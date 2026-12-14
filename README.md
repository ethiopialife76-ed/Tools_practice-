# AgriLink

AgriLink uses a plain HTML, CSS, and JavaScript front end with a Spring Boot API and MySQL database. The browser app calls the API; accounts and marketplace activity are shared by users connected to the same server.

## What you need

- Java 21 or newer
- Maven 3.6.3 or newer
- MySQL Server 8.0 or newer
- MySQL Workbench (to create and inspect the database)

Workbench is the database client. Start the **MySQL Server** service before starting AgriLink.

## Create the database in Workbench

Connect to your local MySQL Server and run:

```sql
CREATE DATABASE agrilink_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

Spring Boot creates the application tables when it starts. You can see them in Workbench under `agrilink_db > Tables`. To create them manually instead, open `spring-backend/src/main/resources/schema.sql` in Workbench and run it after selecting `agrilink_db`.

## Start AgriLink on Windows

Open PowerShell in either the project folder `AgriLink` or its parent folder. Set the username and password for your MySQL Server account, then use the matching commands below.

If PowerShell is already in `AgriLink`:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
Set-Location .\spring-backend
mvn spring-boot:run
```

If PowerShell is in the parent folder `AgriLink-Full-Project`:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
Set-Location .\AgriLink\spring-backend
mvn spring-boot:run
```

If your MySQL account has no password, set `$env:DB_PASSWORD = ""`. Keep this terminal open while using AgriLink. Open [http://localhost:8080](http://localhost:8080) in your browser; Spring Boot serves both the web app and API.

You may also double-click `run-agrilink.bat` after setting `DB_USERNAME` and `DB_PASSWORD` in your Windows environment variables.

If Spring Boot reports that port 8080 is already in use, leave the other program running and choose another port in the same PowerShell window:

```powershell
$env:PORT = "8081"
mvn spring-boot:run
```

Then open [http://localhost:8081](http://localhost:8081). The front end uses the same port for its API automatically.

The JDBC connection can be changed with `DB_URL`. A remote MySQL server should use TLS; for example:

```powershell
$env:DB_URL = "jdbc:mysql://db.example.com:3306/agrilink_db?sslMode=VERIFY_IDENTITY&serverTimezone=UTC"
```

The default address is `jdbc:mysql://localhost:3306/agrilink_db`.

## Demo accounts

The first start seeds these accounts and sample listings if the database has no users:

- Farmer: `farmer@agrilink.demo` / `agrilink123`
- Customer: `customer@agrilink.demo` / `agrilink123`

New sign-ups are saved to MySQL and can sign in from another device that can reach the same server.

## Saved data and photos

MySQL stores user accounts (with BCrypt password hashes), sessions, listings, carts, orders, rental requests, messages, notifications, reviews, and pending payment records. AgriLink does not collect National ID numbers for seller listings or buyer orders. On startup, the backend removes legacy National ID fields from saved product and equipment listings and removes the old buyer-ID indicator from orders. Seller phone numbers remain visible on listings.

Uploaded listing photos are stored as files in `spring-backend/uploads` and their URLs are saved with the listing in MySQL. Choose a persistent folder on a second drive by setting `UPLOAD_DIR`, for example:

```powershell
$env:UPLOAD_DIR = "D:\AgriLinkUploads"
```

The MySQL files live in the MySQL Server's configured data directory. In Workbench, run `SHOW VARIABLES LIKE 'datadir';` to see where that directory is. To place the live database on another drive, configure MySQL Server's `datadir` before using the app; Workbench does not choose this location. Back up both the MySQL database and uploads folder to another device. For example, you can export a backup with `mysqldump -u root -p agrilink_db > D:\AgriLinkBackups\agrilink_db.sql`.

## Production deployment

Start Spring Boot with `SPRING_PROFILES_ACTIVE=prod`. The production profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `UPLOAD_DIR`, and `CORS_ALLOWED_ORIGINS`; startup fails if any are missing. Use a dedicated database account, a remote MySQL URL with certificate-verified TLS, a persistent upload folder, and the exact HTTPS origin(s) of any separately hosted front end. For example:

```powershell
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:DB_URL = "jdbc:mysql://db.example.com:3306/agrilink_db?sslMode=VERIFY_IDENTITY&serverTimezone=UTC"
$env:DB_USERNAME = "agrilink_app"
$env:DB_PASSWORD = "set-this-in-your-secret-manager"
$env:UPLOAD_DIR = "D:\AgriLinkUploads"
$env:CORS_ALLOWED_ORIGINS = "https://agrilink.example.com"
```

Terminate HTTPS at a trusted reverse proxy and forward the original scheme and host. Keep MySQL private to the application server. Back up the database and upload folder on a schedule, store backups separately, and periodically verify that a backup can be restored. For local development, the default CORS origins are limited to localhost.

## Checks

From `spring-backend`, run `mvn test` to compile the backend and run its automated API tests. JavaScript syntax can be checked from `agrilink-frontend` with `node --check js/app.js` and `node --check js/communications.js`.

Payment records are pending only; this app does not process real payments. Do not advertise Telebirr or other payment methods as operational until a payment integration has been implemented and tested.

## Project files

```text
AgriLink/
  README.md
  run-agrilink.bat
  agrilink-frontend/
    index.html
    css/                    grouped plain CSS files
    js/app.js               front-end and API requests
    js/communications.js    messages and notifications UI
  spring-backend/
    pom.xml
    src/main/java/          Spring Boot API
    src/main/resources/      application settings and MySQL schema
    uploads/                created for uploaded listing photos
```
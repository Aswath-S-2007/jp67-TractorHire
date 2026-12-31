# TractorHire — Village Tractor and Implement Hiring Log (JP-67)

A menu-driven **Java console application** using **JDBC** and **MySQL 8** for a village custom hiring centre that rents a tractor with implements (`Rotavator`, `Cultivator`, `Trailer`) to farmers by the hour. It tracks bookings, prevents overlapping schedules, bills actual usage from meter readings, records payments, and provides hiring summaries.

---

## Project Details

| Field | Details |
| :--- | :--- |
| **Project Code** | JP-67 |
| **Project Title** | TractorHire - Village Tractor and Implement Hiring Log |
| **Domain** | Agriculture Management / Equipment Rental |
| **Technology** | Java (JDK 17+), JDBC, MySQL 8, MySQL Connector/J, Console (CLI) |
| **Database Name** | `tractorhire_db` |
| **Table Name** | `hires` |

---

## Features & Menu Options

 1. **Add Hire** — Validates inputs, prevents overlapping `BOOKED` slots on the same day, inserts using `PreparedStatement` with `RETURN_GENERATED_KEYS`, and displays the generated Hire ID.
 2. **View All Hires** — Paginated display (**5 records per page**) using `COUNT(*)`, `LIMIT`, and `OFFSET` (`N` next, `P` previous, `Q` quit).
 3. **View Hire by ID** — Fetches and displays full details for a single hire.
 4. **Search Hires by Farmer Name** — Case-insensitive partial match using `LIKE` (`%text%`).
 5. **Filter Hires** — Submenu to filter by **Status** (`BOOKED`, `COMPLETED`, `PAID`), **Implement** (`Rotavator`, `Cultivator`, `Trailer`), or **Date** (`00:00:00` to `23:59:59`).
 6. **Sort Hires** — Submenu to sort by **Start Time**, **Bill**, or **Farmer Name** in Ascending (`A`) or Descending (`D`) order.
 7. **Update Hire Details** — Verifies existence, displays current record, and updates **Phone** for `BOOKED` hires.
 8. **Complete Hire** — Records `meter_start` and `meter_end` for a `BOOKED` hire, rounds billed hours up to the nearest `0.5` hour (minimum `1.0` hour), calculates the bill using the implement rate, and sets status to `COMPLETED`.
 9. **Record Payment** — Validates exact bill amount for a `COMPLETED` hire and marks it `PAID`.
10. **Unpaid Hires** — Lists all `COMPLETED` hires ordered by `start_at` and shows total amount due using `SUM(bill)`.
11. **Hiring Summary** — Displays aggregate statistics (`COUNT`, `SUM`) including total hires, booked count, amount billed, amount due, and Rotavator hires.
12. **Delete Hire** — Cancels/deletes only `BOOKED` hires after displaying the record and confirming (`Y/N`).
13. **Exit** — Prompts for confirmation (`Y/N`), closes resources, and exits gracefully.

### Implement Rates

* **Rotavator:** Rs. 1,100.00 / hour
* **Cultivator:** Rs. 900.00 / hour
* **Trailer:** Rs. 700.00 / hour

---

## Tech Stack & Constraints

* **Allowed:** Java (JDK 17+), JDBC (`DriverManager`, `PreparedStatement`, `ResultSet`, `try-with-resources`), MySQL 8, MySQL Connector/J, `Scanner` console I/O.
* **SQL Rules:** Only single-table SQL operations (`INSERT`, `SELECT`, `UPDATE`, `DELETE`, `WHERE`, `LIKE`, `ORDER BY`, `LIMIT`, `OFFSET`, `DISTINCT`, `COUNT`, `SUM`, `AVG`, `MIN`, `MAX`). **No JOINs, subqueries, stored procedures, or triggers.**
* **Not Allowed:** No GUI/Web frameworks (Swing, JavaFX, Spring Boot) and no ORM frameworks (Hibernate/JPA).

---

## Project Structure

```text
jp67-TractorHire/
├── .vscode/
│   └── settings.json
├── bin/                         # Compiled .class files (ignored in Git)
├── lib/
│   └── mysql-connector-j-*.jar  # MySQL Connector/J driver
├── src/
│   └── TractorHire.java         # Application source code
├── sql/                         # (or root) SQL scripts
│   ├── schema.sql               # CREATE DATABASE and CREATE TABLE statements
│   └── sample_data.sql          # Initial 5 sample records
├── db.properties.example        # Template for database credentials (committed)
├── db.properties                # Local database credentials (ignored in Git)
├── screenshots/                 # Console output screenshots for every menu option
├── .gitignore
└── README.md
```

---

## Database Setup

1. Start **MySQL 8** locally.
2. Run `schema.sql` to create `tractorhire_db` and the `hires` table (`utf8mb4`, `utf8mb4_general_ci`, `InnoDB`).
3. Run `sample_data.sql` to insert the 5 sample hire records.
4. Verify in MySQL:

   ```sql
   USE tractorhire_db;
   SELECT * FROM hires;
   ```

### Table: `hires`

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `hire_id` | `INT` | `PRIMARY KEY, AUTO_INCREMENT` | Unique hire ID |
| `farmer_name` | `VARCHAR(60)` | `NOT NULL` | Farmer name (3–60 letters/spaces) |
| `phone` | `VARCHAR(10)` | `NOT NULL` | 10-digit mobile number starting with 6–9 |
| `implement` | `VARCHAR(10)` | `NOT NULL` | `Rotavator`, `Cultivator`, or `Trailer` |
| `start_at` | `DATETIME` | `NOT NULL` | Booked start (`YYYY-MM-DD HH:MM`, 06:00–18:00) |
| `est_hours` | `INT` | `NOT NULL` | Estimated hours (1–10) |
| `meter_start` | `DECIMAL(7,1)` | `NULL` | Hour meter reading at start |
| `meter_end` | `DECIMAL(7,1)` | `NULL` | Hour meter reading at end |
| `bill` | `DECIMAL(8,2)` | `NULL` | Billed hours (min 1.0) × rate |
| `status` | `VARCHAR(9)` | `NOT NULL, DEFAULT 'BOOKED'` | `BOOKED`, `COMPLETED`, or `PAID` |

---

## Configuration (`db.properties`)

1. Copy `db.properties.example` to `db.properties` in the project root (or `src/` if loaded via classpath).
2. Update it with your local MySQL credentials:

```properties
db.url=jdbc:mysql://localhost:3306/tractorhire_db
db.user=root
db.password=your_mysql_password
```

> **Important:** Never commit `db.properties` with your real password. Ensure `db.properties` (and `db.connections`, if used locally) is listed in `.gitignore`.

---

## How to Compile and Run

### Using VS Code

1. Open the project folder in VS Code.
2. Ensure `mysql-connector-j-*.jar` is in `lib/` and configured under Referenced Libraries.
3. Run `TractorHire.java`.

### Using Terminal (PowerShell / Windows)

```powershell
javac -cp "lib/*" -d bin src/TractorHire.java
java -cp "bin;lib/*" TractorHire
```

### Using Terminal (Linux / macOS)

```bash
javac -cp "lib/*" -d bin src/TractorHire.java
java -cp "bin:lib/*" TractorHire
```

---

## Validation & Error Handling

* **No crashes on bad input:** Handles `NumberFormatException`, `InputMismatchException`, `DateTimeParseException`, `SQLException`, and missing `db.properties` (`IOException`) gracefully.
* **Startup check:** Tests the DB connection on launch; prints an error and exits with a non-zero status if MySQL is stopped or credentials are invalid.
* **Business rules enforced:** No overlapping bookings, `meter_end > meter_start`, exact payment matching `bill`, and deletion restricted to `BOOKED` hires only.

---

## Deliverables Checklist

* \[ \] Java source code pushed to GitHub
* \[ \] `schema.sql` and `sample_data.sql`
* \[ \] `db.properties.example` committed (`db.properties` gitignored)
* \[ \] Screenshots of all 13 menu options (including at least 3 error messages)
* \[ \] Verified on a fresh database (`DROP DATABASE` → run SQL scripts → run app)

---

## Author

**Aswath S** — Individual Mini Project (`JP-67`)
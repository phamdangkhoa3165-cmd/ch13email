# ch13email

Jakarta Servlet/JSP application based on the Chapter 13 Email List example.
Persistence uses the Jakarta Persistence `EntityManager` API, with Hibernate 6
as the JPA provider and PostgreSQL as the database.

## Requirements

- JDK 17+
- Maven 3.8+
- Tomcat 10.1+
- PostgreSQL

## Database setup

Create or use the `murach` database, then run:

```powershell
psql -U postgres -d murach -f .\db\schema.sql
```

Set database credentials before starting Tomcat:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/murach"
$env:DB_USER = "postgres"
$env:DB_PASSWORD = "<your PostgreSQL password>"
```

The settings can also be supplied as Java system properties:
`db.url`, `db.user`, and `db.password`.

## Build

```powershell
mvn clean test package
```

Deploy `target\ch13email.war` to Tomcat or use IntelliJ Smart Tomcat with
`target/ch13email` as the deployment source.

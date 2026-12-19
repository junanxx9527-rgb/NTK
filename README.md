# NTK · Campus Notice Hub

**English** · [简体中文](README.zh-CN.md)

Which students should receive a changed classroom notice? NTK models the audience, approval route and receipt separately. A lecturer can target a course while a student sees the notices addressed to them.

## Explore without a database

Open [index.html](index.html) from a local checkout for the static Chinese prototype. The live interface is in `web/index.html` and requires the backend.

## Try the live stack

Use JDK 17, Maven, PostgreSQL 16 and a **fresh disposable database**. Start PostgreSQL first. The development defaults expect local user `postgres` with password `postgres`. Set `DB_USERNAME` and `DB_PASSWORD` to match your local setup. Flyway needs access to `ltree` and `pg_trgm`.

```bash
git clone https://github.com/junanxx9527-rgb/NTK.git
cd NTK
```

```powershell
createdb -h localhost -U postgres campushub
mvn -f backend/pom.xml spring-boot:run
```

Wait for [health](http://localhost:8080/api/v1/health). In another terminal at the repository root, load the sample school **only into the empty test instance**. The seed script truncates existing tables.

```powershell
psql -h localhost -U postgres -d campushub -v ON_ERROR_STOP=1 -f backend/seed.sql
```

Open `web/index.html` locally. Select a demo account with password `campus123`. Compare a lecturer's publishing view with a student's inbox.

AI summaries and attachment scanning are placeholders. Keep demo credentials on a local machine. Replace development secrets, restrict CORS and verify identity integration before considering an institutional pilot.

[Schema migrations](backend/src/main/resources/db/migration) · [Application configuration](backend/src/main/resources/application.yml)

---

No standard license is declared here. Please contact the maintainer before redistribution or commercial use.

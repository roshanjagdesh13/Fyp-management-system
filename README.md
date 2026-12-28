# Final Year Project Management System

**4 user roles with version history**<br>
A Java Swing application for FAST-NUCES Peshawar coursework. Students, supervisors, coordinators and evaluators work with validated project records. Evaluators can assign marks with a separate action without modifying project metadata or creating a new deliverable version.

## Requirements

- JDK 17 or later
- A graphical desktop for the Swing application. The smoke tests run without a graphical session.

## Run and test

From the repository root on Linux or macOS

```bash
cd source_code
mkdir -p out
find src -name '*.java' -print > out/sources.txt
javac --release 17 -d out @out/sources.txt
java -ea -cp out com.fyp.CrudAndValidationSmokeTest
java -cp out com.fyp.MainApp
```

From the repository root in PowerShell

```powershell
Set-Location source_code
New-Item -ItemType Directory -Force out
$sources = Get-ChildItem src -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac --release 17 -d out $sources
java -ea -cp out com.fyp.CrudAndValidationSmokeTest
java -cp out com.fyp.MainApp
```

Skip the last command when you only want to run tests. The smoke suite checks project creation, updates, version increments, invalid-date rejection, and deletion. The built-in Java assertions require the `-ea` flag.

## Architecture

- **Swing UI** collects input and displays project records.
- **Project service** coordinates authorization, validation, versioning, and storage.
- **Repository and storage** keep in-memory records and placeholder deliverable bytes behind separate interfaces, both scoped to the session. The role selector demonstrates service-level permissions; it is not identity authentication. This educational desktop application does not upload real documents or persist records across restarts.

[Interactive portfolio case study](https://roshanjagdesh13.github.io/portfolio/project-fyp-management-system.html)

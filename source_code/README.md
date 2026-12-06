# Final Year Project (FYP) Management System — SDA Assignment 5

**Course:** Software Design & Architecture (BSCS-3B, Fall 2026) — FAST-NUCES Peshawar  
**Scenario:** Scenario 6 — Final Year Project (FYP) Management System  
**Student:** Roshan Jagdesh  

## How to Compile & Run
```bash
cd source_code
mkdir -p out
javac -d out $(find src/main -name "*.java")
java -cp out com.fyp.MainApp
```

## How to Run Smoke Tests
```bash
cd source_code
mkdir -p out
javac -d out $(find src -name "*.java")
java -ea -cp out com.fyp.CrudAndValidationSmokeTest
```

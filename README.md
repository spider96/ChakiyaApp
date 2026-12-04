# UHS Chakiya School Management System

Monorepo containing both the Spring Boot backend (`schoolMngCore`) and React Native mobile app (`UHSChakiya`).

## Structure
- `schoolMngCore/` — Spring Boot 3.2.2 (Java 17, PostgreSQL, JWT) REST API
- `UHSChakiya/` — React Native 0.83.1 mobile application

## Setup on a New Computer

### 1. Backend (`schoolMngCore`)
- Install **Java 17** and **PostgreSQL**.
- Create PostgreSQL database `school_db` (matching `schoolMngCore/src/main/resources/application.properties`).
- Run backend:
  ```powershell
  cd schoolMngCore
  .\mvnw.cmd spring-boot:run
  ```
- Run backend tests:
  ```powershell
  .\mvnw.cmd test
  ```

### 2. Frontend (`UHSChakiya`)
- Install **Node.js (>= 20)** and **Android Studio / JDK 17**.
- Install dependencies:
  ```powershell
  cd UHSChakiya
  npm install
  ```
- Update `baseURL` in `UHSChakiya/src/api/apiClient.js` to match your machine's LAN IP (or `http://10.0.2.2:8080/api` for Android emulator).
- Start Metro & Android app:
  ```powershell
  npx react-native start
  npx react-native run-android
  ```

# StrideFound

StrideFound is a website for university students and faculty. Our goal is to help users report lost or found items, search campus reports, and find possible matches so items can get back to their owners.

[Try the matching demo](https://kixkiz45.github.io/stridefound-demo/) with fictional reports, or follow the setup below to run the full application.

## What we use

| Part           | Tools                       |
| -------------- | --------------------------- |
| Frontend       | JavaScript, React, and Vite |
| Backend        | Java and Spring Boot        |
| Local database | H2 in memory                |

## Setup

You will need:

- **JDK 25**, with `JAVA_HOME` pointing to the JDK folder, not its `bin` folder.
- **Node.js 24 and npm**.
- **Git** to work with the shared repository. VS Code is optional.

Maven and H2 are included through the project setup. No separate Maven or database installation is needed for these local commands. Internet access is needed to download dependencies the first time.

Open your **local Git repository folder** in VS Code. This is the folder containing `frontend` and `backend`. Use **two PowerShell terminals**, each starting in that folder.

## Start the website

### 1. Backend — Terminal 1

From the repository's main folder:

```powershell
cd .\backend\lost-and-found
.\mvnw.cmd -v
```

Check that Maven shows **Java 25**, then start the backend without sample reports:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=default"
```

Wait for it to finish starting on **port 8080**. Leave this terminal running.

### 2. Frontend — Terminal 2

Open a second terminal at the **repository's main folder**, not inside the backend folder:

```powershell
cd .\frontend
npm.cmd ci
$env:VITE_API_BASE_URL = "http://localhost:8080"
npm.cmd run dev -- --host localhost --port 5173 --strictPort
```

Run `npm.cmd ci` the first time or after the lockfile changes. For later starts, skip that line. Repeat the API setting when using a new terminal.

Keep both terminals running. Open Chrome or Edge and go to:

```text
http://localhost:5173
```

Use `localhost`, not `127.0.0.1`, to match the local login settings.

### 3. Log in

Choose **Create account** and register with your name, an email ending in `@pace.edu`, Student or Faculty, and a project-only password. Do not use your real Pace password. This is a separate project account, not the university's sign-in service.

After logging in, use the navigation tabs to open the website's pages.

## Enable or disable US4 demo

Demo mode adds sample reports for testing Browse. It does not bypass login.

**To change modes, press Ctrl+C in the backend terminal and wait for it to stop.** Stay in `backend\lost-and-found`, then run **one** of these commands:

### Enable demo and start

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=us4-demo"
```

This loads sample reports into a separate local H2 database. Keep `BrowseDemoData.java` and `application-us4-demo.properties` for this mode to work.

### Disable demo and start

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=default"
```

This starts without automatically adding sample reports. Browse still works, but may be empty until reports are submitted.

The frontend can stay running while switching modes. Refresh the browser after the backend restarts.

## Stop the website

Press **Ctrl+C** in both terminals.

**Local H2 data is temporary.** Fully stopping the backend clears its local accounts and reports. Create a local account again after restarting. Keep demo mode for local testing only.

## Run checks

Stop the servers first. Run each command separately and fix any errors before continuing.

**Backend — from `backend\lost-and-found`:**

```powershell
.\mvnw.cmd clean test
```

**Frontend — from `frontend`, after installing dependencies:**

```powershell
npm.cmd test
npm.cmd run lint
npm.cmd run build
```

## Contributors

**Pace University Software Engineering Studio team** · Josephine Chan, Kissinger Kissi, Mostafa Omar, and Justin Tom

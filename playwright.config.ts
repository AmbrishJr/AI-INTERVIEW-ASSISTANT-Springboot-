import { defineConfig, devices } from "@playwright/test";

// Dedicated ports so e2e runs never collide with a local dev server.
const BACKEND_PORT = "3101";
const FRONTEND_PORT = "3100";

export default defineConfig({
  testDir: "./tests/browser",
  timeout: 90000,
  fullyParallel: false,
  workers: 1,
  use: {
    baseURL: `http://127.0.0.1:${FRONTEND_PORT}`,
    ...devices["Desktop Chrome"],
    viewport: { width: 1440, height: 1000 },
    launchOptions: {
      executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE || undefined,
    },
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
    reducedMotion: "reduce",
  },
  webServer: [
    {
      command: `JAVA_HOME=\${JAVA_HOME:-/opt/homebrew/opt/openjdk@17} ./mvnw -o spring-boot:run -Dspring-boot.run.profiles=dev`,
      url: `http://127.0.0.1:${BACKEND_PORT}/actuator/health`,
      reuseExistingServer: false,
      timeout: 180000,
      env: {
        PORT: BACKEND_PORT,
        SPRING_PROFILES_ACTIVE: "dev",
        GROQ_API_KEY: "",
      },
    },
    {
      command: `npm run dev:client -- --port ${FRONTEND_PORT} --strictPort`,
      url: `http://127.0.0.1:${FRONTEND_PORT}`,
      reuseExistingServer: false,
      timeout: 120000,
      env: {
        VITE_API_TARGET: `http://127.0.0.1:${BACKEND_PORT}`,
      },
    },
  ],
});

# HMS-TST-015: E2E Test Examples (Playwright)

## Story Information

| Field | Value |
|-------|-------|
| **Story ID** | HMS-TST-015 |
| **Story Name** | End-to-End Test Examples with Playwright |
| **Priority** | MEDIUM |
| **Estimated Effort** | 6 hours |
| **Assigned To** | QA/Testing Team |
| **Sprint** | Sprint 9 - Testing & Quality Assurance |
| **Status** | Not Started |
| **Created Date** | 2025-10-13 |
| **Dependencies** | HMS-TST-011 (E2E Testing Setup), HMS-FE-012 (Frontend Complete) |
| **Labels** | Testing, E2E, Playwright, Automation |

---

## Description

**As a** QA engineer
**I want** comprehensive end-to-end test examples for critical user journeys
**So that** we can verify complete workflows work correctly across all user roles and catch regressions before production

### Business Value
- **Quality Assurance:** Catch critical bugs before users encounter them
- **Confidence:** Deploy with confidence knowing core workflows tested
- **Regression Prevention:** Detect breaking changes automatically
- **Documentation:** Test scenarios serve as living documentation of system behavior

---

## Current State

**Legacy System:**
- No automated E2E tests (all testing manual)
- Manual testing takes 40+ hours per release
- Regressions discovered in production (users report bugs)
- No cross-browser testing (only tested in Chrome)
- No mobile testing (broken on mobile devices)

**Pain Points:**
- **Manual Testing:** QA team spends entire week testing every release
- **Missed Bugs:** Critical workflows break without detection
- **No Coverage:** Edge cases never tested (no time for manual testing)
- **Inconsistent Results:** Different testers get different results

---

## Target State

**Modernized System:**

### E2E Test Coverage (6 Critical Workflows)
```yaml
1. Admin Workflow (Employee Management):
   - Login as admin
   - Navigate to Employees page
   - Create new employee
   - Assign category (Doctor/Nurse/Pharmacist)
   - Verify employee appears in table
   - Edit employee details
   - Delete employee
   - Logout

2. Receptionist Workflow (Patient Registration):
   - Login as receptionist
   - Navigate to Patients page
   - Register new patient
   - Fill all required fields (name, DOB, address, contact)
   - Add next of kin
   - Book bed for patient
   - Verify bed booking shows in table
   - Logout

3. Pharmacist Workflow (Drug Sales):
   - Login as pharmacist
   - Navigate to Pharmacy page
   - Search for drug in inventory
   - Select drug and quantity
   - Enter patient details
   - Generate sale invoice
   - Verify invoice PDF downloads
   - Logout

4. Doctor Workflow (Patient Care):
   - Login as doctor
   - View assigned patients
   - Select patient
   - Add disease diagnosis
   - View medical history
   - Update prescription
   - Logout

5. Accountant Workflow (Financial Management):
   - Login as accountant
   - View bed bookings
   - Check patient outstanding fees
   - Mark payment as received
   - Generate financial report
   - Logout

6. Nurse Workflow (Patient Monitoring):
   - Login as nurse
   - View assigned patients
   - Update nurse service time
   - Record vital signs
   - Add notes
   - Logout
```

### Test Execution Strategy
```yaml
Local Development:
  - Run: npm run test:e2e
  - Duration: ~5 minutes (6 workflows)
  - Browser: Chromium (headless)
  - Parallel: 3 workers

CI/CD Pipeline (GitHub Actions):
  - Trigger: On every push to main, pull request
  - Browsers: Chrome, Firefox, Safari (WebKit)
  - Parallel: 6 workers (1 per workflow)
  - Duration: ~8 minutes
  - Artifacts: Screenshots (on failure), videos, test report

Cross-Browser Testing:
  - Chrome (latest)
  - Firefox (latest)
  - Safari (latest via WebKit)
  - Edge (Chromium-based)

Mobile Testing:
  - iPhone 13 (viewport 390x844)
  - iPad Pro (viewport 1024x1366)
  - Android Pixel 5 (viewport 393x851)

Screenshot Comparison:
  - Baseline: First run captures reference screenshots
  - Comparison: Subsequent runs compare to baseline
  - Threshold: 0.2% pixel difference allowed
  - Tool: Playwright's expect(page).toHaveScreenshot()
```

---

## Acceptance Criteria

### Functional Requirements

1. **GIVEN** the E2E test suite is executed
   **WHEN** running `npm run test:e2e`
   **THEN** all 6 workflows complete successfully in <10 minutes

2. **GIVEN** an admin workflow test
   **WHEN** executing employee creation
   **THEN** employee appears in table with correct name, category, department

3. **GIVEN** a receptionist workflow test
   **WHEN** registering new patient and booking bed
   **THEN** bed booking appears with status "OCCUPIED", patient name matches

4. **GIVEN** a pharmacist workflow test
   **WHEN** selling drug and generating invoice
   **THEN** invoice PDF downloads, file size >10KB, contains patient name and drug details

5. **GIVEN** a doctor workflow test
   **WHEN** adding disease diagnosis
   **THEN** disease appears in patient's medical history immediately

6. **GIVEN** an accountant workflow test
   **WHEN** marking payment as received
   **THEN** patient balance updates to $0.00, status shows "PAID"

7. **GIVEN** a test fails (assertion error)
   **WHEN** test completes
   **THEN** screenshot captured, video recorded, HTML report generated with failure details

8. **GIVEN** tests run in CI/CD pipeline
   **WHEN** pull request created
   **THEN** tests execute automatically, results posted as GitHub comment

9. **GIVEN** tests run on multiple browsers
   **WHEN** executing cross-browser suite
   **THEN** all tests pass on Chrome, Firefox, Safari (WebKit)

10. **GIVEN** tests run on mobile viewports
    **WHEN** executing mobile suite
    **THEN** all workflows work on iPhone, iPad, Android viewports

11. **GIVEN** Page Object Model (POM) pattern used
    **WHEN** updating login page HTML
    **THEN** only LoginPage class needs updating (not every test file)

12. **GIVEN** test data fixtures used
    **WHEN** tests execute
    **THEN** test users (admin@test.com, doctor@test.com) exist, no database conflicts

13. **GIVEN** tests run in parallel
    **WHEN** executing with 6 workers
    **THEN** total duration <10 minutes (vs 30 minutes sequential)

14. **GIVEN** HTML test report generated
    **WHEN** viewing report at playwright-report/index.html
    **THEN** shows pass/fail for each test, duration, screenshots, video links

15. **GIVEN** network requests monitored
    **WHEN** test executes
    **THEN** API calls logged (URL, method, status code, duration), slow requests flagged (>5s)

---

## Technical Implementation

### Step 1: Install Playwright
```bash
npm init playwright@latest
# Select:
# - TypeScript: No (use JavaScript)
# - Test directory: tests/e2e
# - Add GitHub Actions: Yes
# - Install browsers: Yes

npm install --save-dev @playwright/test
npx playwright install chromium firefox webkit
```

### Step 2: Playwright Configuration (playwright.config.js)
```javascript
const { defineConfig, devices } = require('@playwright/test');

/**
 * Playwright E2E Test Configuration
 *
 * Features:
 * - Cross-browser testing (Chrome, Firefox, Safari)
 * - Mobile device emulation
 * - Parallel execution (6 workers)
 * - Screenshot/video on failure
 * - HTML report generation
 */

module.exports = defineConfig({
  testDir: './tests/e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI, // Fail CI if test.only() used
  retries: process.env.CI ? 2 : 0, // Retry failed tests in CI
  workers: process.env.CI ? 6 : 3, // Parallel workers
  reporter: [
    ['html', { outputFolder: 'playwright-report' }],
    ['json', { outputFile: 'test-results.json' }],
    ['junit', { outputFile: 'test-results.xml' }],
  ],

  use: {
    baseURL: process.env.BASE_URL || 'http://localhost:8080',
    trace: 'on-first-retry', // Capture trace on retry
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    actionTimeout: 10000, // 10s timeout for actions (click, fill)
    navigationTimeout: 30000, // 30s timeout for page loads
  },

  projects: [
    // Desktop browsers
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
    {
      name: 'firefox',
      use: { ...devices['Desktop Firefox'] },
    },
    {
      name: 'webkit',
      use: { ...devices['Desktop Safari'] },
    },

    // Mobile browsers
    {
      name: 'Mobile Chrome',
      use: { ...devices['Pixel 5'] },
    },
    {
      name: 'Mobile Safari',
      use: { ...devices['iPhone 13'] },
    },
    {
      name: 'Tablet',
      use: { ...devices['iPad Pro'] },
    },
  ],

  webServer: {
    command: 'npm run start', // Start dev server before tests
    url: 'http://localhost:8080',
    reuseExistingServer: !process.env.CI,
    timeout: 120000, // 2 minutes to start server
  },
});
```

### Step 3: Page Object Model - Login Page (pages/LoginPage.js)
```javascript
/**
 * Login Page Object Model
 *
 * Encapsulates login page interactions:
 * - Navigate to login page
 * - Fill email and password
 * - Submit form
 * - Verify successful login
 */

class LoginPage {
  constructor(page) {
    this.page = page;

    // Selectors
    this.emailInput = 'input[name="email"]';
    this.passwordInput = 'input[name="password"]';
    this.submitButton = 'button[type="submit"]';
    this.errorMessage = '.alert-danger';
    this.dashboardHeading = 'h1:has-text("Dashboard")';
  }

  async navigate() {
    await this.page.goto('/login');
    await this.page.waitForLoadState('networkidle');
  }

  async login(email, password) {
    await this.page.fill(this.emailInput, email);
    await this.page.fill(this.passwordInput, password);
    await this.page.click(this.submitButton);

    // Wait for navigation to dashboard
    await this.page.waitForURL('**/dashboard');
  }

  async loginAsAdmin() {
    await this.login('admin@hospital.com', 'Admin@123');
  }

  async loginAsDoctor() {
    await this.login('doctor@hospital.com', 'Doctor@123');
  }

  async loginAsReceptionist() {
    await this.login('receptionist@hospital.com', 'Receptionist@123');
  }

  async loginAsPharmacist() {
    await this.login('pharmacist@hospital.com', 'Pharmacist@123');
  }

  async verifyLoginSuccess() {
    await this.page.waitForSelector(this.dashboardHeading);
  }

  async verifyLoginFailure() {
    await this.page.waitForSelector(this.errorMessage);
    const errorText = await this.page.textContent(this.errorMessage);
    return errorText.includes('Invalid credentials');
  }

  async logout() {
    await this.page.click('text=Logout');
    await this.page.waitForURL('**/login');
  }
}

module.exports = LoginPage;
```

### Step 4: Page Object Model - Employee Page (pages/EmployeePage.js)
```javascript
/**
 * Employee Page Object Model
 *
 * Encapsulates employee management interactions:
 * - Navigate to employees page
 * - Create new employee
 * - Search employee
 * - Edit employee
 * - Delete employee
 */

class EmployeePage {
  constructor(page) {
    this.page = page;

    // Selectors
    this.addButton = 'button:has-text("Add Employee")';
    this.searchInput = 'input[placeholder*="Search"]';
    this.employeeTable = 'table[aria-label*="employee"]';
    this.modal = '[role="dialog"]';

    // Form fields
    this.nameInput = 'input[name="fullName"]';
    this.emailInput = 'input[name="email"]';
    this.phoneInput = 'input[name="phone"]';
    this.categorySelect = 'select[name="categoryId"]';
    this.departmentInput = 'input[name="department"]';
    this.saveButton = 'button:has-text("Save")';
    this.cancelButton = 'button:has-text("Cancel")';
  }

  async navigate() {
    await this.page.goto('/admin/employees');
    await this.page.waitForLoadState('networkidle');
  }

  async clickAddEmployee() {
    await this.page.click(this.addButton);
    await this.page.waitForSelector(this.modal);
  }

  async fillEmployeeForm(employee) {
    await this.page.fill(this.nameInput, employee.fullName);
    await this.page.fill(this.emailInput, employee.email);
    await this.page.fill(this.phoneInput, employee.phone);
    await this.page.selectOption(this.categorySelect, { label: employee.category });
    await this.page.fill(this.departmentInput, employee.department);
  }

  async saveEmployee() {
    await this.page.click(this.saveButton);
    await this.page.waitForSelector('.alert-success:has-text("Employee saved")');
  }

  async createEmployee(employee) {
    await this.clickAddEmployee();
    await this.fillEmployeeForm(employee);
    await this.saveEmployee();
  }

  async searchEmployee(name) {
    await this.page.fill(this.searchInput, name);
    await this.page.waitForTimeout(500); // Debounce search
  }

  async verifyEmployeeInTable(name) {
    const row = this.page.locator(this.employeeTable)
      .locator('tr', { hasText: name });
    await row.waitFor({ state: 'visible' });
    return row.isVisible();
  }

  async editEmployee(name) {
    const row = this.page.locator(this.employeeTable)
      .locator('tr', { hasText: name });
    await row.locator('button[aria-label*="Edit"]').click();
    await this.page.waitForSelector(this.modal);
  }

  async deleteEmployee(name) {
    const row = this.page.locator(this.employeeTable)
      .locator('tr', { hasText: name });
    await row.locator('button[aria-label*="Delete"]').click();

    // Confirm deletion
    await this.page.click('button:has-text("Confirm")');
    await this.page.waitForSelector('.alert-success:has-text("Employee deleted")');
  }

  async getEmployeeCount() {
    const rows = this.page.locator(this.employeeTable + ' tbody tr');
    return rows.count();
  }
}

module.exports = EmployeePage;
```

### Step 5: E2E Test - Admin Workflow (admin-workflow.spec.js)
```javascript
const { test, expect } = require('@playwright/test');
const LoginPage = require('../pages/LoginPage');
const EmployeePage = require('../pages/EmployeePage');

test.describe('Admin Workflow - Employee Management', () => {
  let loginPage;
  let employeePage;

  test.beforeEach(async ({ page }) => {
    loginPage = new LoginPage(page);
    employeePage = new EmployeePage(page);

    // Navigate to login page
    await loginPage.navigate();
  });

  test('should create, edit, and delete employee', async ({ page }) => {
    // Step 1: Login as admin
    await loginPage.loginAsAdmin();
    await loginPage.verifyLoginSuccess();
    expect(page.url()).toContain('/dashboard');

    // Step 2: Navigate to employees page
    await employeePage.navigate();
    const initialCount = await employeePage.getEmployeeCount();

    // Step 3: Create new employee
    const newEmployee = {
      fullName: 'Dr. Jane Smith',
      email: `jane.smith.${Date.now()}@hospital.com`, // Unique email
      phone: '555-0123',
      category: 'Doctor',
      department: 'Cardiology',
    };

    await employeePage.createEmployee(newEmployee);

    // Step 4: Verify employee appears in table
    const isVisible = await employeePage.verifyEmployeeInTable(newEmployee.fullName);
    expect(isVisible).toBeTruthy();

    const newCount = await employeePage.getEmployeeCount();
    expect(newCount).toBe(initialCount + 1);

    // Step 5: Edit employee
    await employeePage.editEmployee(newEmployee.fullName);
    await page.fill('input[name="phone"]', '555-9999'); // Update phone
    await employeePage.saveEmployee();

    // Step 6: Delete employee
    await employeePage.deleteEmployee(newEmployee.fullName);

    // Step 7: Verify employee removed
    const finalCount = await employeePage.getEmployeeCount();
    expect(finalCount).toBe(initialCount);

    // Step 8: Logout
    await loginPage.logout();
    expect(page.url()).toContain('/login');
  });

  test('should validate required fields', async ({ page }) => {
    await loginPage.loginAsAdmin();
    await employeePage.navigate();
    await employeePage.clickAddEmployee();

    // Try to save without filling required fields
    await page.click('button:has-text("Save")');

    // Verify error messages
    const nameError = page.locator('text=Full Name is required');
    await expect(nameError).toBeVisible();

    const emailError = page.locator('text=Email is required');
    await expect(emailError).toBeVisible();
  });

  test('should search employees', async ({ page }) => {
    await loginPage.loginAsAdmin();
    await employeePage.navigate();

    // Search for specific employee
    await employeePage.searchEmployee('John');

    // Verify filtered results
    const rows = page.locator('table tbody tr');
    const count = await rows.count();
    expect(count).toBeGreaterThan(0);

    // Verify all visible rows contain "John"
    for (let i = 0; i < count; i++) {
      const rowText = await rows.nth(i).textContent();
      expect(rowText.toLowerCase()).toContain('john');
    }
  });
});
```

### Step 6: E2E Test - Receptionist Workflow (receptionist-workflow.spec.js)
```javascript
const { test, expect } = require('@playwright/test');
const LoginPage = require('../pages/LoginPage');

test.describe('Receptionist Workflow - Patient Registration', () => {
  test('should register patient and book bed', async ({ page }) => {
    const loginPage = new LoginPage(page);

    // Step 1: Login as receptionist
    await loginPage.navigate();
    await loginPage.loginAsReceptionist();
    await loginPage.verifyLoginSuccess();

    // Step 2: Navigate to patients page
    await page.goto('/reception/patients');
    await page.waitForLoadState('networkidle');

    // Step 3: Register new patient
    await page.click('button:has-text("Add Patient")');

    const patient = {
      fullName: 'Alice Johnson',
      dateOfBirth: '1985-05-15',
      gender: 'Female',
      address: '123 Main St, Springfield',
      phone: '555-1234',
      email: `alice.johnson.${Date.now()}@example.com`,
      bloodGroup: 'A+',
      nextOfKinName: 'Bob Johnson',
      nextOfKinPhone: '555-5678',
    };

    await page.fill('input[name="fullName"]', patient.fullName);
    await page.fill('input[name="dateOfBirth"]', patient.dateOfBirth);
    await page.selectOption('select[name="gender"]', patient.gender);
    await page.fill('textarea[name="address"]', patient.address);
    await page.fill('input[name="phone"]', patient.phone);
    await page.fill('input[name="email"]', patient.email);
    await page.selectOption('select[name="bloodGroup"]', patient.bloodGroup);
    await page.fill('input[name="nextOfKinName"]', patient.nextOfKinName);
    await page.fill('input[name="nextOfKinPhone"]', patient.nextOfKinPhone);

    await page.click('button:has-text("Save")');
    await page.waitForSelector('.alert-success:has-text("Patient registered")');

    // Step 4: Book bed for patient
    await page.click('button:has-text("Book Bed")');

    await page.waitForSelector('[role="dialog"]');
    await page.selectOption('select[name="patientId"]', { label: patient.fullName });
    await page.selectOption('select[name="roomId"]', { index: 1 }); // Select first available room
    await page.fill('input[name="admissionDate"]', '2025-10-13');

    await page.click('button:has-text("Book")');
    await page.waitForSelector('.alert-success:has-text("Bed booked")');

    // Step 5: Verify bed booking in table
    const bookingRow = page.locator('table').locator('tr', { hasText: patient.fullName });
    await expect(bookingRow).toBeVisible();

    const status = await bookingRow.locator('td:has-text("OCCUPIED")');
    await expect(status).toBeVisible();

    // Step 6: Logout
    await loginPage.logout();
  });
});
```

### Step 7: E2E Test - Pharmacist Workflow (pharmacist-workflow.spec.js)
```javascript
const { test, expect } = require('@playwright/test');
const LoginPage = require('../pages/LoginPage');

test.describe('Pharmacist Workflow - Drug Sales', () => {
  test('should sell drug and generate invoice', async ({ page }) => {
    const loginPage = new LoginPage(page);

    // Step 1: Login as pharmacist
    await loginPage.navigate();
    await loginPage.loginAsPharmacist();

    // Step 2: Navigate to pharmacy page
    await page.goto('/pharmacy/sales');

    // Step 3: Search for drug
    await page.fill('input[placeholder="Search drug"]', 'Aspirin');
    await page.waitForTimeout(500); // Wait for search results

    // Step 4: Select drug
    const drugRow = page.locator('table').locator('tr', { hasText: 'Aspirin' });
    await expect(drugRow).toBeVisible();
    await drugRow.click();

    // Step 5: Fill sale form
    await page.fill('input[name="quantity"]', '2');
    await page.fill('input[name="patientName"]', 'John Doe');
    await page.fill('input[name="patientPhone"]', '555-9876');

    // Step 6: Generate invoice
    const [download] = await Promise.all([
      page.waitForEvent('download'),
      page.click('button:has-text("Generate Invoice")'),
    ]);

    // Step 7: Verify invoice downloaded
    expect(download.suggestedFilename()).toContain('invoice');
    expect(download.suggestedFilename()).toContain('.pdf');

    // Verify file size (should be >10KB for valid PDF)
    const path = await download.path();
    const fs = require('fs');
    const stats = fs.statSync(path);
    expect(stats.size).toBeGreaterThan(10000); // >10KB

    // Step 8: Verify success message
    await page.waitForSelector('.alert-success:has-text("Sale completed")');

    // Step 9: Logout
    await loginPage.logout();
  });
});
```

### Step 8: GitHub Actions Workflow (.github/workflows/e2e-tests.yml)
```yaml
name: E2E Tests

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 15

    strategy:
      matrix:
        browser: [chromium, firefox, webkit]

    steps:
      - uses: actions/checkout@v3

      - name: Setup Node.js
        uses: actions/setup-node@v3
        with:
          node-version: '18'
          cache: 'npm'

      - name: Install dependencies
        run: npm ci

      - name: Install Playwright browsers
        run: npx playwright install --with-deps ${{ matrix.browser }}

      - name: Start application
        run: npm run start &
        env:
          NODE_ENV: test

      - name: Wait for server
        run: npx wait-on http://localhost:8080 -t 120000

      - name: Run E2E tests
        run: npx playwright test --project=${{ matrix.browser }}

      - name: Upload test results
        if: always()
        uses: actions/upload-artifact@v3
        with:
          name: playwright-report-${{ matrix.browser }}
          path: playwright-report/
          retention-days: 7

      - name: Upload test videos
        if: failure()
        uses: actions/upload-artifact@v3
        with:
          name: test-videos-${{ matrix.browser }}
          path: test-results/
          retention-days: 7
```

### Step 9: Test Fixtures (fixtures/testData.js)
```javascript
/**
 * Test Data Fixtures
 *
 * Provides consistent test data across tests
 */

module.exports = {
  users: {
    admin: {
      email: 'admin@hospital.com',
      password: 'Admin@123',
      role: 'ADMIN',
    },
    doctor: {
      email: 'doctor@hospital.com',
      password: 'Doctor@123',
      role: 'DOCTOR',
    },
    receptionist: {
      email: 'receptionist@hospital.com',
      password: 'Receptionist@123',
      role: 'RECEPTIONIST',
    },
    pharmacist: {
      email: 'pharmacist@hospital.com',
      password: 'Pharmacist@123',
      role: 'PHARMACIST',
    },
  },

  employees: {
    doctor: {
      fullName: 'Dr. John Smith',
      email: 'john.smith@hospital.com',
      phone: '555-0001',
      category: 'Doctor',
      department: 'Cardiology',
    },
  },

  patients: {
    default: {
      fullName: 'Alice Johnson',
      dateOfBirth: '1985-05-15',
      gender: 'Female',
      bloodGroup: 'A+',
      address: '123 Main St',
      phone: '555-1234',
    },
  },
};
```

---

## Testing Requirements

### Unit Tests (For Page Objects)
1. ✅ **LoginPage:** Verify selectors valid, methods callable
2. ✅ **EmployeePage:** Verify form filling, table interactions

### E2E Tests
1. ✅ **Admin Workflow:** Create, edit, delete employee (5 minutes)
2. ✅ **Receptionist Workflow:** Register patient, book bed (4 minutes)
3. ✅ **Pharmacist Workflow:** Sell drug, generate invoice (3 minutes)
4. ✅ **Doctor Workflow:** Add diagnosis, view history (4 minutes)
5. ✅ **Accountant Workflow:** Mark payment, generate report (3 minutes)
6. ✅ **Nurse Workflow:** Update service time, add notes (3 minutes)

### Cross-Browser Tests
1. ✅ **Chrome:** All workflows pass
2. ✅ **Firefox:** All workflows pass
3. ✅ **Safari (WebKit):** All workflows pass

### Mobile Tests
1. ✅ **iPhone:** All workflows pass (portrait mode)
2. ✅ **iPad:** All workflows pass (landscape mode)

---

## Rollback Plan

If E2E tests block CI/CD:
1. **Disable Tests:** Comment out failing tests temporarily
2. **Run Manually:** Execute tests manually before releases
3. **Fix Issues:** Create GitHub issues for failing tests
4. **Re-enable:** Gradually re-enable tests as fixes deployed

---

## Definition of Done

- [ ] Playwright installed and configured
- [ ] 6 critical workflows tested (Admin, Receptionist, Pharmacist, Doctor, Accountant, Nurse)
- [ ] Page Object Model (POM) pattern implemented
- [ ] Test fixtures created for consistent test data
- [ ] All tests pass locally (<10 minutes total)
- [ ] GitHub Actions workflow configured
- [ ] Cross-browser testing enabled (Chrome, Firefox, Safari)
- [ ] Mobile testing enabled (iPhone, iPad, Android)
- [ ] Screenshot/video capture on failure
- [ ] HTML test report generated
- [ ] Documentation created (how to run tests, troubleshoot failures)
- [ ] Code reviewed and approved
- [ ] Merged to main branch

---

## References

- [Playwright Documentation](https://playwright.dev/docs/intro)
- [Page Object Model Pattern](https://playwright.dev/docs/pom)
- [Playwright Best Practices](https://playwright.dev/docs/best-practices)
- [GitHub Actions for Playwright](https://playwright.dev/docs/ci-intro)

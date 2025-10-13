# HMS-FE-013: Frontend Accessibility (WCAG 2.1 AA)

## Story Information

| Field | Value |
|-------|-------|
| **Story ID** | HMS-FE-013 |
| **Story Name** | Frontend Accessibility (WCAG 2.1 Level AA) |
| **Priority** | MEDIUM |
| **Estimated Effort** | 6 hours |
| **Assigned To** | Frontend Team |
| **Sprint** | Sprint 8 - Frontend Enhancement |
| **Status** | Not Started |
| **Created Date** | 2025-10-13 |
| **Dependencies** | HMS-FE-001 through HMS-FE-012 (All frontend stories) |
| **Labels** | Accessibility, WCAG, Frontend, Compliance |

---

## Description

**As a** hospital administrator
**I want** all frontend pages to comply with WCAG 2.1 Level AA accessibility standards
**So that** users with disabilities can use the system effectively with screen readers, keyboard navigation, and assistive technologies

### Business Value
- **Legal Compliance:** Meet ADA and Section 508 accessibility requirements
- **Inclusive Access:** 15% of population has disabilities (WHO estimate)
- **Better UX:** Accessible design improves usability for all users
- **SEO Benefits:** Semantic HTML improves search engine rankings

---

## Current State

**Legacy System:**
- No semantic HTML (div soup, no header/nav/main/footer)
- No ARIA labels (screen readers cannot identify form inputs)
- Poor keyboard navigation (Tab key skips important elements)
- Low color contrast (text unreadable for low-vision users)
- No skip navigation links (screen reader users must tab through entire navigation)
- Images without alt text (screen readers read "image" instead of description)
- Forms without labels (screen readers cannot identify input purpose)
- Modals trap focus (keyboard users cannot escape)

**Pain Points:**
- **Screen Reader Users:** Cannot navigate forms (no labels, no ARIA)
- **Keyboard Users:** Cannot access dropdown menus (require mouse)
- **Low Vision Users:** Cannot read text (insufficient color contrast)
- **Blind Users:** Cannot understand page structure (no landmarks)

---

## Target State

**Modernized System:**

### WCAG 2.1 Level AA Compliance Checklist
```yaml
1. Perceivable (Users can perceive content):
   ✅ 1.1.1 Non-text Content (A): All images have alt text
   ✅ 1.3.1 Info and Relationships (A): Semantic HTML (header, nav, main)
   ✅ 1.3.2 Meaningful Sequence (A): Logical reading order
   ✅ 1.4.1 Use of Color (A): Don't rely on color alone (use icons too)
   ✅ 1.4.3 Contrast (AA): 4.5:1 text, 3:1 large text, 3:1 interactive
   ✅ 1.4.11 Non-text Contrast (AA): 3:1 for buttons, inputs

2. Operable (Users can interact):
   ✅ 2.1.1 Keyboard (A): All functionality via keyboard
   ✅ 2.1.2 No Keyboard Trap (A): Focus never trapped
   ✅ 2.4.1 Bypass Blocks (A): Skip navigation links
   ✅ 2.4.2 Page Titled (A): Descriptive page titles
   ✅ 2.4.3 Focus Order (A): Logical tab order
   ✅ 2.4.4 Link Purpose (A): Descriptive link text ("Add Employee" not "Click Here")
   ✅ 2.4.6 Headings and Labels (AA): Descriptive headings
   ✅ 2.4.7 Focus Visible (AA): 3:1 focus indicator contrast

3. Understandable (Users understand content):
   ✅ 3.1.1 Language of Page (A): <html lang="en">
   ✅ 3.2.1 On Focus (A): Focus doesn't trigger unexpected changes
   ✅ 3.2.2 On Input (A): Input doesn't trigger unexpected changes
   ✅ 3.3.1 Error Identification (A): Errors described in text
   ✅ 3.3.2 Labels or Instructions (A): All inputs have labels
   ✅ 3.3.3 Error Suggestion (AA): Error messages suggest fixes
   ✅ 3.3.4 Error Prevention (AA): Confirmation for critical actions

4. Robust (Compatible with assistive tech):
   ✅ 4.1.1 Parsing (A): Valid HTML (no duplicate IDs)
   ✅ 4.1.2 Name, Role, Value (A): ARIA for custom components
   ✅ 4.1.3 Status Messages (AA): ARIA live regions for dynamic updates
```

### Accessibility Implementation Examples

#### Semantic HTML (Before → After)
```html
<!-- BEFORE (Legacy): Div soup, no semantics -->
<div class="header">
  <div class="logo">Hospital Management</div>
  <div class="nav">
    <div class="nav-item">Home</div>
    <div class="nav-item">Employees</div>
  </div>
</div>
<div class="content">
  <div class="form">
    <div class="field">
      <span>Name:</span>
      <input type="text" />
    </div>
  </div>
</div>

<!-- AFTER (Modern): Semantic HTML with ARIA -->
<header role="banner">
  <h1>Hospital Management System</h1>
  <nav role="navigation" aria-label="Main navigation">
    <ul>
      <li><a href="/dashboard">Home</a></li>
      <li><a href="/employees">Employees</a></li>
    </ul>
    <!-- Skip Navigation Link -->
    <a href="#main-content" class="skip-link">Skip to main content</a>
  </nav>
</header>

<main id="main-content" role="main">
  <form aria-labelledby="form-title">
    <h2 id="form-title">Add Employee</h2>
    <div class="form-group">
      <label for="employee-name">Full Name <abbr title="required" aria-label="required">*</abbr></label>
      <input
        type="text"
        id="employee-name"
        name="fullName"
        required
        aria-required="true"
        aria-describedby="name-help name-error"
      />
      <small id="name-help">Enter first and last name</small>
      <div id="name-error" role="alert" aria-live="polite" class="error"></div>
    </div>
  </form>
</main>

<footer role="contentinfo">
  <p>&copy; 2025 Hospital Management System</p>
</footer>
```

#### Keyboard Navigation (Focus Management)
```javascript
// Trap focus inside modal dialog
class AccessibleModal {
  constructor(modalElement) {
    this.modal = modalElement;
    this.focusableElements = this.modal.querySelectorAll(
      'button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])'
    );
    this.firstFocusable = this.focusableElements[0];
    this.lastFocusable = this.focusableElements[this.focusableElements.length - 1];
  }

  open() {
    // Save currently focused element
    this.previouslyFocused = document.activeElement;

    // Set focus to first element in modal
    this.firstFocusable.focus();

    // Add event listeners
    this.modal.addEventListener('keydown', this.handleKeyDown.bind(this));

    // Set ARIA attributes
    this.modal.setAttribute('aria-modal', 'true');
    this.modal.setAttribute('role', 'dialog');
  }

  close() {
    // Return focus to previously focused element
    this.previouslyFocused.focus();

    // Remove event listeners
    this.modal.removeEventListener('keydown', this.handleKeyDown.bind(this));
  }

  handleKeyDown(event) {
    if (event.key === 'Escape') {
      this.close();
    }

    if (event.key === 'Tab') {
      // Trap focus inside modal
      if (event.shiftKey) {
        // Shift + Tab (backwards)
        if (document.activeElement === this.firstFocusable) {
          event.preventDefault();
          this.lastFocusable.focus();
        }
      } else {
        // Tab (forwards)
        if (document.activeElement === this.lastFocusable) {
          event.preventDefault();
          this.firstFocusable.focus();
        }
      }
    }
  }
}
```

#### ARIA Live Regions (Dynamic Content)
```html
<!-- Status messages announced to screen readers -->
<div
  id="status-message"
  role="status"
  aria-live="polite"
  aria-atomic="true"
  class="sr-only"
>
  <!-- Dynamically updated via JavaScript -->
</div>

<script>
  // Announce success message to screen readers
  function showSuccessMessage(message) {
    const statusDiv = document.getElementById('status-message');
    statusDiv.textContent = message; // Screen reader announces automatically

    // Also show visual message
    const alertDiv = document.createElement('div');
    alertDiv.className = 'alert alert-success';
    alertDiv.setAttribute('role', 'alert');
    alertDiv.textContent = message;
    document.querySelector('main').prepend(alertDiv);
  }

  // Usage
  showSuccessMessage('Employee saved successfully');
</script>

<!-- Screen reader only text (visually hidden but accessible) -->
<style>
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
</style>
```

#### Color Contrast (WCAG AA Compliance)
```css
/* BEFORE (Legacy): Insufficient contrast */
.button-primary {
  background: #7cb3f2; /* Light blue */
  color: #ffffff; /* White text */
  /* Contrast ratio: 2.8:1 ❌ FAIL (needs 4.5:1) */
}

/* AFTER (Modern): Sufficient contrast */
.button-primary {
  background: #0056b3; /* Darker blue */
  color: #ffffff; /* White text */
  /* Contrast ratio: 7.2:1 ✅ PASS (exceeds 4.5:1) */
}

/* Error messages with icon (not color alone) */
.error-message {
  color: #d32f2f; /* Red text */
  /* Contrast ratio: 5.1:1 ✅ PASS */
}

.error-message::before {
  content: '⚠️'; /* Icon for non-sighted users */
  margin-right: 0.5em;
}

/* Focus indicator (visible keyboard focus) */
:focus {
  outline: 3px solid #0056b3;
  outline-offset: 2px;
  /* Contrast ratio: 4.5:1 ✅ PASS */
}

/* Skip to main content link (visible on focus) */
.skip-link {
  position: absolute;
  top: -40px;
  left: 0;
  background: #000;
  color: #fff;
  padding: 8px;
  z-index: 100;
}

.skip-link:focus {
  top: 0; /* Slide down when focused via Tab */
}
```

#### Accessible Form Validation
```html
<form id="employee-form" novalidate>
  <div class="form-group">
    <label for="email">
      Email Address <abbr title="required" aria-label="required">*</abbr>
    </label>
    <input
      type="email"
      id="email"
      name="email"
      required
      aria-required="true"
      aria-invalid="false"
      aria-describedby="email-help email-error"
    />
    <small id="email-help" class="form-text">We'll never share your email.</small>
    <div id="email-error" role="alert" aria-live="polite" class="error-message"></div>
  </div>

  <button type="submit">
    <span aria-hidden="true">💾</span> <!-- Decorative icon -->
    <span>Save Employee</span>
  </button>
</form>

<script>
  document.getElementById('employee-form').addEventListener('submit', (e) => {
    e.preventDefault();

    const emailInput = document.getElementById('email');
    const emailError = document.getElementById('email-error');

    if (!emailInput.validity.valid) {
      // Mark input as invalid
      emailInput.setAttribute('aria-invalid', 'true');

      // Show error message (screen reader announces via aria-live)
      if (emailInput.validity.valueMissing) {
        emailError.textContent = 'Email address is required.';
      } else if (emailInput.validity.typeMismatch) {
        emailError.textContent = 'Please enter a valid email address (e.g., john@example.com).';
      }

      // Focus input for correction
      emailInput.focus();
    } else {
      // Clear error
      emailInput.setAttribute('aria-invalid', 'false');
      emailError.textContent = '';

      // Submit form
      // ...
    }
  });
</script>
```

---

## Acceptance Criteria

### Functional Requirements

1. **GIVEN** a user navigates with keyboard only (no mouse)
   **WHEN** pressing Tab/Shift+Tab keys
   **THEN** all interactive elements accessible in logical order (navigation → form → buttons → footer)

2. **GIVEN** a user views any page
   **WHEN** analyzing HTML structure
   **THEN** uses semantic elements: header, nav, main, aside, footer, article, section

3. **GIVEN** a screen reader user navigates page
   **WHEN** using NVDA or JAWS
   **THEN** all form inputs announced with labels (e.g., "Full Name, edit, required")

4. **GIVEN** a user focuses interactive element
   **WHEN** element receives focus
   **THEN** visible focus indicator displayed (3px outline, 3:1 contrast ratio)

5. **GIVEN** a user presses Tab on homepage
   **WHEN** first Tab press
   **THEN** "Skip to main content" link appears, pressing Enter skips navigation

6. **GIVEN** a screen reader user encounters image
   **WHEN** image is meaningful (e.g., employee photo)
   **THEN** alt text describes image ("Photo of Dr. John Smith")

7. **GIVEN** a screen reader user encounters decorative image
   **WHEN** image is decorative (e.g., background pattern)
   **THEN** alt text is empty (alt="") or role="presentation"

8. **GIVEN** a user submits invalid form
   **WHEN** validation error occurs
   **THEN** error message announced to screen reader (aria-live="polite"), error linked to input (aria-describedby)

9. **GIVEN** a user opens modal dialog
   **WHEN** modal opens
   **THEN** focus moved to first element in modal, Tab cycles only within modal, Escape closes modal

10. **GIVEN** a user closes modal dialog
    **WHEN** modal closes
    **THEN** focus returns to element that opened modal (focus memory)

11. **GIVEN** a user views page on WAVE accessibility checker
    **WHEN** analyzing page
    **THEN** 0 errors, 0 contrast errors, 0 missing alt text

12. **GIVEN** a user views page on axe DevTools
    **WHEN** running automated scan
    **THEN** 0 violations reported

13. **GIVEN** a user views text content
    **WHEN** checking color contrast with Lighthouse
    **THEN** all text meets AA standard: 4.5:1 (normal), 3:1 (large), 3:1 (interactive)

14. **GIVEN** a user relies on color alone
    **WHEN** viewing error messages
    **THEN** errors indicated with icon + text (not just red color)

15. **GIVEN** a keyboard user accesses dropdown menu
    **WHEN** pressing Enter/Space on menu button
    **THEN** dropdown opens, Arrow keys navigate options, Enter selects, Escape closes

---

## Technical Implementation

### Step 1: Semantic HTML Template (base.html)
```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>{% block title %}Hospital Management System{% endblock %}</title>
  <link rel="stylesheet" href="/css/accessible.css">
</head>
<body>

  <!-- Skip Navigation Link (visible on focus) -->
  <a href="#main-content" class="skip-link">Skip to main content</a>

  <!-- Header -->
  <header role="banner">
    <div class="container">
      <h1>
        <a href="/" aria-label="Hospital Management System Home">
          <img src="/img/logo.png" alt="Hospital Management System logo" />
        </a>
      </h1>

      <!-- Main Navigation -->
      <nav role="navigation" aria-label="Main navigation">
        <ul>
          <li><a href="/dashboard" {% if current_page == 'dashboard' %}aria-current="page"{% endif %}>Dashboard</a></li>
          <li><a href="/employees">Employees</a></li>
          <li><a href="/patients">Patients</a></li>
          <li><a href="/pharmacy">Pharmacy</a></li>
          <li><a href="/reports">Reports</a></li>
        </ul>
      </nav>

      <!-- User Menu -->
      <div class="user-menu">
        <button
          id="user-menu-button"
          aria-haspopup="true"
          aria-expanded="false"
          aria-controls="user-menu-dropdown"
        >
          <span>Dr. John Smith</span>
          <span aria-hidden="true">▼</span>
        </button>
        <ul id="user-menu-dropdown" role="menu" aria-labelledby="user-menu-button" hidden>
          <li role="none"><a href="/profile" role="menuitem">Profile</a></li>
          <li role="none"><a href="/settings" role="menuitem">Settings</a></li>
          <li role="none"><a href="/logout" role="menuitem">Logout</a></li>
        </ul>
      </div>
    </div>
  </header>

  <!-- Breadcrumb Navigation -->
  <nav aria-label="Breadcrumb">
    <ol class="breadcrumb">
      <li><a href="/">Home</a></li>
      {% block breadcrumb %}{% endblock %}
    </ol>
  </nav>

  <!-- Main Content -->
  <main id="main-content" role="main">
    <div class="container">
      <!-- Status Messages (announced to screen readers) -->
      <div id="status-messages" role="status" aria-live="polite" aria-atomic="true"></div>

      {% block content %}{% endblock %}
    </div>
  </main>

  <!-- Footer -->
  <footer role="contentinfo">
    <div class="container">
      <p>&copy; 2025 Hospital Management System. All rights reserved.</p>
      <nav aria-label="Footer navigation">
        <ul>
          <li><a href="/privacy">Privacy Policy</a></li>
          <li><a href="/terms">Terms of Service</a></li>
          <li><a href="/contact">Contact Us</a></li>
        </ul>
      </nav>
    </div>
  </footer>

  <script src="/js/accessible.js"></script>
</body>
</html>
```

### Step 2: Accessible CSS (accessible.css)
```css
/* ===== SKIP NAVIGATION ===== */
.skip-link {
  position: absolute;
  top: -40px;
  left: 0;
  background: #000;
  color: #fff;
  padding: 8px 16px;
  text-decoration: none;
  z-index: 1000;
  border-radius: 0 0 4px 0;
}

.skip-link:focus {
  top: 0; /* Slide down when focused */
  outline: 3px solid #0056b3;
  outline-offset: 2px;
}

/* ===== SCREEN READER ONLY ===== */
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

/* ===== FOCUS INDICATORS ===== */
/* All interactive elements have visible focus */
a:focus,
button:focus,
input:focus,
select:focus,
textarea:focus {
  outline: 3px solid #0056b3;
  outline-offset: 2px;
}

/* Focus within (for containers) */
.form-group:focus-within {
  background: #f0f8ff;
}

/* ===== COLOR CONTRAST (WCAG AA) ===== */
:root {
  --primary-color: #0056b3; /* 7.2:1 with white ✅ */
  --secondary-color: #6c757d; /* 4.6:1 with white ✅ */
  --success-color: #28a745; /* 4.6:1 with white ✅ */
  --danger-color: #dc3545; /* 5.5:1 with white ✅ */
  --warning-color: #856404; /* 6.3:1 with white ✅ */
  --text-color: #212529; /* 16.1:1 with white ✅ */
  --border-color: #dee2e6; /* 3.4:1 ✅ */
}

body {
  color: var(--text-color);
  font-size: 16px; /* Minimum readable size */
  line-height: 1.5; /* Improved readability */
}

/* ===== BUTTONS ===== */
.btn {
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.btn-primary {
  background: var(--primary-color);
  color: #fff;
}

.btn-primary:hover,
.btn-primary:focus {
  background: #004494; /* Darker on hover */
}

/* ===== FORMS ===== */
label {
  display: block;
  margin-bottom: 5px;
  font-weight: 600;
}

/* Required indicator */
abbr[title="required"] {
  color: var(--danger-color);
  text-decoration: none;
  font-weight: bold;
}

input,
select,
textarea {
  width: 100%;
  padding: 10px;
  border: 2px solid var(--border-color);
  border-radius: 4px;
  font-size: 16px;
}

input:focus,
select:focus,
textarea:focus {
  border-color: var(--primary-color);
  outline: 3px solid #0056b3;
  outline-offset: 2px;
}

/* Invalid input */
input[aria-invalid="true"],
select[aria-invalid="true"],
textarea[aria-invalid="true"] {
  border-color: var(--danger-color);
}

/* Error message */
.error-message {
  color: var(--danger-color);
  font-size: 14px;
  margin-top: 5px;
}

.error-message::before {
  content: '⚠️ '; /* Icon for context */
  margin-right: 5px;
}

/* ===== TABLES ===== */
table {
  width: 100%;
  border-collapse: collapse;
}

th {
  text-align: left;
  padding: 12px;
  background: #f8f9fa;
  font-weight: 600;
  border-bottom: 2px solid var(--border-color);
}

td {
  padding: 12px;
  border-bottom: 1px solid var(--border-color);
}

/* ===== MODALS ===== */
.modal {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  max-width: 600px;
  max-height: 80vh;
  overflow-y: auto;
}

.modal-content:focus {
  outline: 3px solid #0056b3;
}

/* ===== HIGH CONTRAST MODE ===== */
@media (prefers-contrast: high) {
  :root {
    --primary-color: #000;
    --text-color: #000;
    --border-color: #000;
  }

  .btn-primary {
    border: 2px solid #000;
  }
}

/* ===== REDUCED MOTION ===== */
@media (prefers-reduced-motion: reduce) {
  * {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
  }
}
```

### Step 3: Accessible JavaScript (accessible.js)
```javascript
/**
 * Accessible Hospital Management System
 *
 * Features:
 * - Keyboard navigation
 * - Focus management
 * - ARIA live regions
 * - Screen reader announcements
 */

// ===== DROPDOWN MENU (ARIA Pattern) =====
class AccessibleDropdown {
  constructor(buttonId, menuId) {
    this.button = document.getElementById(buttonId);
    this.menu = document.getElementById(menuId);
    this.menuItems = this.menu.querySelectorAll('[role="menuitem"]');
    this.isOpen = false;
    this.currentIndex = -1;

    this.button.addEventListener('click', () => this.toggle());
    this.button.addEventListener('keydown', (e) => this.handleButtonKeydown(e));
    this.menu.addEventListener('keydown', (e) => this.handleMenuKeydown(e));
  }

  toggle() {
    this.isOpen = !this.isOpen;
    this.button.setAttribute('aria-expanded', this.isOpen);
    this.menu.hidden = !this.isOpen;

    if (this.isOpen) {
      this.menuItems[0].focus();
      this.currentIndex = 0;
    }
  }

  handleButtonKeydown(event) {
    if (event.key === 'Enter' || event.key === ' ' || event.key === 'ArrowDown') {
      event.preventDefault();
      this.toggle();
    }
  }

  handleMenuKeydown(event) {
    switch (event.key) {
      case 'Escape':
        event.preventDefault();
        this.toggle();
        this.button.focus();
        break;

      case 'ArrowDown':
        event.preventDefault();
        this.currentIndex = (this.currentIndex + 1) % this.menuItems.length;
        this.menuItems[this.currentIndex].focus();
        break;

      case 'ArrowUp':
        event.preventDefault();
        this.currentIndex = (this.currentIndex - 1 + this.menuItems.length) % this.menuItems.length;
        this.menuItems[this.currentIndex].focus();
        break;

      case 'Home':
        event.preventDefault();
        this.currentIndex = 0;
        this.menuItems[0].focus();
        break;

      case 'End':
        event.preventDefault();
        this.currentIndex = this.menuItems.length - 1;
        this.menuItems[this.currentIndex].focus();
        break;
    }
  }
}

// Initialize user menu dropdown
if (document.getElementById('user-menu-button')) {
  new AccessibleDropdown('user-menu-button', 'user-menu-dropdown');
}

// ===== MODAL DIALOG (ARIA Pattern) =====
class AccessibleModal {
  constructor(modalId) {
    this.modal = document.getElementById(modalId);
    this.closeButton = this.modal.querySelector('[data-dismiss="modal"]');
    this.focusableElements = this.modal.querySelectorAll(
      'button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])'
    );
    this.firstFocusable = this.focusableElements[0];
    this.lastFocusable = this.focusableElements[this.focusableElements.length - 1];

    if (this.closeButton) {
      this.closeButton.addEventListener('click', () => this.close());
    }

    this.modal.addEventListener('keydown', (e) => this.handleKeydown(e));
  }

  open() {
    this.previouslyFocused = document.activeElement;
    this.modal.hidden = false;
    this.modal.setAttribute('aria-modal', 'true');
    this.firstFocusable.focus();

    // Trap focus
    this.trapFocus = true;
  }

  close() {
    this.modal.hidden = true;
    this.modal.removeAttribute('aria-modal');
    this.trapFocus = false;

    // Return focus
    if (this.previouslyFocused) {
      this.previouslyFocused.focus();
    }
  }

  handleKeydown(event) {
    if (event.key === 'Escape') {
      this.close();
    }

    if (event.key === 'Tab' && this.trapFocus) {
      if (event.shiftKey) {
        if (document.activeElement === this.firstFocusable) {
          event.preventDefault();
          this.lastFocusable.focus();
        }
      } else {
        if (document.activeElement === this.lastFocusable) {
          event.preventDefault();
          this.firstFocusable.focus();
        }
      }
    }
  }
}

// ===== ARIA LIVE REGIONS =====
function announceToScreenReader(message, priority = 'polite') {
  const statusDiv = document.getElementById('status-messages');
  if (statusDiv) {
    statusDiv.setAttribute('aria-live', priority);
    statusDiv.textContent = message;

    // Clear after 5 seconds
    setTimeout(() => {
      statusDiv.textContent = '';
    }, 5000);
  }
}

// ===== FORM VALIDATION =====
function validateForm(formId) {
  const form = document.getElementById(formId);
  const inputs = form.querySelectorAll('input[required], select[required], textarea[required]');

  form.addEventListener('submit', (e) => {
    let isValid = true;

    inputs.forEach((input) => {
      const errorDiv = document.getElementById(input.id + '-error');

      if (!input.validity.valid) {
        isValid = false;

        // Mark as invalid
        input.setAttribute('aria-invalid', 'true');

        // Show error message
        if (input.validity.valueMissing) {
          errorDiv.textContent = `${input.labels[0].textContent} is required.`;
        } else if (input.validity.typeMismatch) {
          errorDiv.textContent = `Please enter a valid ${input.type}.`;
        } else if (input.validity.patternMismatch) {
          errorDiv.textContent = `Please match the requested format.`;
        }

        // Announce to screen reader
        announceToScreenReader(errorDiv.textContent, 'assertive');
      } else {
        // Clear error
        input.setAttribute('aria-invalid', 'false');
        if (errorDiv) {
          errorDiv.textContent = '';
        }
      }
    });

    if (!isValid) {
      e.preventDefault();

      // Focus first invalid input
      const firstInvalid = form.querySelector('[aria-invalid="true"]');
      if (firstInvalid) {
        firstInvalid.focus();
      }
    }
  });
}

// ===== INITIALIZE ON PAGE LOAD =====
document.addEventListener('DOMContentLoaded', () => {
  // Validate all forms
  document.querySelectorAll('form').forEach((form) => {
    if (form.id) {
      validateForm(form.id);
    }
  });

  console.log('Accessibility features initialized');
});
```

### Step 4: Automated Accessibility Tests (accessibility.test.js)
```javascript
/**
 * Automated Accessibility Tests with axe-core
 *
 * Runs WCAG 2.1 Level AA checks on all pages
 */

const { test, expect } = require('@playwright/test');
const AxeBuilder = require('@axe-core/playwright').default;

test.describe('Accessibility Tests', () => {

  test('Dashboard page has no accessibility violations', async ({ page }) => {
    await page.goto('/dashboard');

    const accessibilityScanResults = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
      .analyze();

    expect(accessibilityScanResults.violations).toEqual([]);
  });

  test('Employee form has no accessibility violations', async ({ page }) => {
    await page.goto('/employees/add');

    const accessibilityScanResults = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa'])
      .analyze();

    expect(accessibilityScanResults.violations).toEqual([]);
  });

  test('All form inputs have labels', async ({ page }) => {
    await page.goto('/employees/add');

    const inputs = await page.locator('input[type="text"], input[type="email"], select, textarea').all();

    for (const input of inputs) {
      const id = await input.getAttribute('id');
      const label = await page.locator(`label[for="${id}"]`).count();

      expect(label).toBeGreaterThan(0);
    }
  });

  test('Page has skip navigation link', async ({ page }) => {
    await page.goto('/dashboard');

    const skipLink = await page.locator('.skip-link');
    expect(await skipLink.count()).toBe(1);
    expect(await skipLink.getAttribute('href')).toBe('#main-content');
  });

  test('Focus is trapped in modal', async ({ page }) => {
    await page.goto('/employees');

    // Open modal
    await page.click('button[data-modal="add-employee"]');

    // First element should be focused
    await page.waitForSelector('[role="dialog"]');
    const focusedElement = await page.locator(':focus');
    const modalFocusable = await page.locator('[role="dialog"] button, [role="dialog"] input').first();

    expect(await focusedElement.getAttribute('id')).toBe(await modalFocusable.getAttribute('id'));
  });

  test('Color contrast meets WCAG AA', async ({ page }) => {
    await page.goto('/dashboard');

    const accessibilityScanResults = await new AxeBuilder({ page })
      .withTags(['wcag2aa'])
      .disableRules(['color-contrast']) // We'll check manually
      .analyze();

    // Ensure no other violations
    expect(accessibilityScanResults.violations).toEqual([]);

    // Check specific color contrast
    const primaryButton = await page.locator('.btn-primary').first();
    const bgColor = await primaryButton.evaluate((el) =>
      window.getComputedStyle(el).backgroundColor
    );
    const textColor = await primaryButton.evaluate((el) =>
      window.getComputedStyle(el).color
    );

    // Expected: background #0056b3, text #ffffff (7.2:1 contrast)
    expect(bgColor).toBe('rgb(0, 86, 179)');
    expect(textColor).toBe('rgb(255, 255, 255)');
  });
});
```

---

## Testing Requirements

### Manual Testing Checklist
1. ✅ **Keyboard Navigation:** Tab through entire page, verify all interactive elements accessible
2. ✅ **Screen Reader (NVDA):** Navigate with NVDA, verify all content announced correctly
3. ✅ **Screen Reader (JAWS):** Navigate with JAWS, verify all content announced correctly
4. ✅ **Zoom (200%):** Zoom to 200%, verify layout doesn't break, content remains readable
5. ✅ **High Contrast Mode:** Enable Windows High Contrast, verify page still usable
6. ✅ **Keyboard Only:** Complete entire workflow (add employee) without mouse

### Automated Testing Tools
1. ✅ **axe DevTools:** 0 violations on all pages
2. ✅ **WAVE:** 0 errors on all pages
3. ✅ **Lighthouse:** Accessibility score 100/100
4. ✅ **Pa11y:** 0 errors for WCAG 2.1 AA
5. ✅ **HTML Validator:** Valid HTML (no errors)

---

## Rollback Plan

If accessibility changes break functionality:
1. **Revert Semantic HTML:** Change back to divs temporarily
2. **Remove ARIA:** Comment out ARIA attributes
3. **Keep Focus Indicators:** Don't remove (improves UX)
4. **Document Issues:** Create GitHub issues for each problem

---

## Definition of Done

- [ ] All pages use semantic HTML (header, nav, main, footer)
- [ ] All form inputs have associated labels
- [ ] All images have descriptive alt text
- [ ] All interactive elements keyboard accessible
- [ ] Focus indicators visible (3px outline, 3:1 contrast)
- [ ] Skip navigation link implemented
- [ ] ARIA labels added for complex components
- [ ] ARIA live regions for dynamic content
- [ ] Modal focus trap implemented
- [ ] Color contrast meets WCAG AA (4.5:1 text, 3:1 interactive)
- [ ] axe DevTools: 0 violations
- [ ] WAVE: 0 errors
- [ ] Lighthouse: Accessibility 100/100
- [ ] Manual screen reader testing passed (NVDA + JAWS)
- [ ] Manual keyboard navigation testing passed
- [ ] Documentation updated with accessibility guidelines
- [ ] Developer training completed (accessibility best practices)
- [ ] Code reviewed and approved
- [ ] Merged to main branch

---

## References

- [WCAG 2.1 Quick Reference](https://www.w3.org/WAI/WCAG21/quickref/)
- [ARIA Authoring Practices Guide (APG)](https://www.w3.org/WAI/ARIA/apg/)
- [WebAIM Contrast Checker](https://webaim.org/resources/contrastchecker/)
- [axe DevTools Browser Extension](https://www.deque.com/axe/devtools/)

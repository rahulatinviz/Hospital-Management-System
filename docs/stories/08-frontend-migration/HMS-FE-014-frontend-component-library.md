# HMS-FE-014: Frontend Component Library

## Story Information

| Field | Value |
|-------|-------|
| **Story ID** | HMS-FE-014 |
| **Story Name** | Frontend Component Library (Reusable UI Components) |
| **Priority** | MEDIUM |
| **Estimated Effort** | 8 hours |
| **Assigned To** | Frontend Team |
| **Sprint** | Sprint 8 - Frontend Enhancement |
| **Status** | Not Started |
| **Created Date** | 2025-10-13 |
| **Dependencies** | HMS-FE-001 (Frontend Setup) |
| **Labels** | Frontend, Component Library, UI/UX, Design System |

---

## Description

**As a** frontend developer
**I want** a reusable component library with consistent styling and accessibility
**So that** I can build new pages faster, maintain UI consistency, and reduce code duplication

### Business Value
- **Development Speed:** 50% faster page development (reuse components vs build from scratch)
- **Consistency:** Uniform look and feel across all pages
- **Maintainability:** Change once, update everywhere (DRY principle)
- **Accessibility:** All components WCAG 2.1 AA compliant by default

---

## Current State

**Legacy System:**
- No component library (copy-paste HTML across files)
- Inconsistent styling (buttons have 5 different styles)
- No accessibility standards (forms lack labels, no ARIA)
- Duplicated code (same form validation in 20 files)
- Hard to maintain (fixing bug requires updating 50 files)

**Pain Points:**
- **Development:** Developers spend hours rebuilding same components
- **Consistency:** Buttons look different on different pages (confusing UX)
- **Bugs:** Fixing form validation bug requires updating every form file
- **Accessibility:** No way to enforce WCAG compliance across pages

---

## Target State

**Modernized System:**

### Component Library Structure
```
src/
├── components/
│   ├── atoms/ (basic building blocks)
│   │   ├── Button/
│   │   │   ├── Button.jsx (or .html for Thymeleaf)
│   │   │   ├── Button.css
│   │   │   ├── Button.test.js
│   │   │   └── Button.stories.js (Storybook)
│   │   ├── Input/
│   │   ├── Select/
│   │   ├── Checkbox/
│   │   ├── Radio/
│   │   └── Spinner/
│   │
│   ├── molecules/ (combinations of atoms)
│   │   ├── FormGroup/
│   │   ├── Card/
│   │   ├── Alert/
│   │   └── Breadcrumb/
│   │
│   └── organisms/ (complex components)
│       ├── Form/
│       ├── Table/
│       ├── Modal/
│       ├── Navbar/
│       └── Pagination/
│
├── styles/
│   ├── variables.css (design tokens)
│   ├── typography.css
│   └── utilities.css
│
└── docs/
    └── component-guide.md
```

### Technology Decision (Choose One)

**Option A: Server-Side (Thymeleaf + Bootstrap 5)**
- ✅ Pros: Simple, no build step, server-side rendering (SEO-friendly)
- ✅ Best for: Traditional web apps, no SPA requirements
- ❌ Cons: Limited interactivity, page reloads required

**Option B: Client-Side (React + Material-UI)**
- ✅ Pros: Rich interactivity, modern developer experience, large ecosystem
- ✅ Best for: Single-page applications, complex UIs
- ❌ Cons: Steeper learning curve, requires build tooling

**Option C: Hybrid (React + Tailwind CSS)**
- ✅ Pros: Full control, utility-first CSS, highly customizable
- ✅ Best for: Custom design system, need for flexibility
- ❌ Cons: More CSS classes, requires Tailwind knowledge

**Recommendation:** Option B (React + Material-UI) for modernization, scalability, and developer experience

---

## Acceptance Criteria

### Functional Requirements

1. **GIVEN** a developer needs a primary button
   **WHEN** importing `<Button variant="primary">Save</Button>`
   **THEN** button rendered with consistent styling (blue background, white text, hover effect)

2. **GIVEN** a developer needs a text input
   **WHEN** importing `<Input label="Full Name" required />`
   **THEN** input rendered with label, required indicator (*), accessible ARIA attributes

3. **GIVEN** a developer needs a dropdown
   **WHEN** importing `<Select options={categories} label="Category" />`
   **THEN** dropdown rendered with search/filter capability, keyboard navigation (Arrow keys)

4. **GIVEN** a developer needs a data table
   **WHEN** importing `<Table columns={columns} data={employees} sortable paginated />`
   **THEN** table rendered with sorting (click headers), pagination (10 rows per page), responsive design

5. **GIVEN** a developer needs a modal dialog
   **WHEN** importing `<Modal title="Add Employee" onClose={handleClose}>`
   **THEN** modal rendered with backdrop, close button (X), Escape key handler, focus trap

6. **GIVEN** a developer needs a success alert
   **WHEN** importing `<Alert severity="success">Employee saved successfully</Alert>`
   **THEN** alert rendered with green background, checkmark icon, dismissable close button

7. **GIVEN** a developer switches theme to dark mode
   **WHEN** toggling theme switch
   **THEN** all components re-render with dark colors (background black, text white)

8. **GIVEN** a user views page on mobile (375px width)
   **WHEN** rendering components
   **THEN** all components responsive (buttons stack vertically, table scrolls horizontally)

9. **GIVEN** a developer views component documentation
   **WHEN** accessing Storybook at http://localhost:6006
   **THEN** sees all components with interactive examples, props documentation, code snippets

10. **GIVEN** a developer runs unit tests
    **WHEN** executing `npm test`
    **THEN** all component tests pass (Button click, Input validation, Modal open/close)

11. **GIVEN** a developer runs visual regression tests
    **WHEN** executing `npm run test:visual`
    **THEN** all components match baseline screenshots (no unexpected UI changes)

12. **GIVEN** a developer views page on Chrome, Firefox, Safari
    **WHEN** rendering components
    **THEN** all components display consistently across browsers (no layout shifts)

13. **GIVEN** a screen reader user encounters components
    **WHEN** navigating with NVDA
    **THEN** all components announce correctly ("Button, Save", "Edit box, Full Name, required")

14. **GIVEN** a keyboard user navigates components
    **WHEN** pressing Tab key
    **THEN** all interactive components accessible, focus indicators visible

15. **GIVEN** a developer adds new component
    **WHEN** following component template
    **THEN** component includes: JSX file, CSS module, unit test, Storybook story, accessibility tests

---

## Technical Implementation

### Step 1: Component Library Setup (React + Material-UI)

#### Install Dependencies
```bash
npm install --save @mui/material @mui/icons-material @emotion/react @emotion/styled
npm install --save-dev @storybook/react chromatic
```

#### Directory Structure
```
hospital-frontend/
├── src/
│   ├── components/
│   │   ├── Button/
│   │   │   ├── Button.jsx
│   │   │   ├── Button.module.css
│   │   │   ├── Button.test.js
│   │   │   └── Button.stories.js
│   │   ├── Input/
│   │   ├── Select/
│   │   ├── Table/
│   │   ├── Modal/
│   │   ├── Alert/
│   │   └── index.js (barrel export)
│   │
│   ├── theme/
│   │   ├── theme.js (MUI theme customization)
│   │   └── GlobalStyles.js
│   │
│   └── App.jsx
│
├── .storybook/
│   ├── main.js
│   └── preview.js
│
└── package.json
```

### Step 2: Theme Configuration (theme.js)
```javascript
import { createTheme } from '@mui/material/styles';

/**
 * Hospital Management System Theme
 *
 * Design Tokens:
 * - Primary: Blue (#0056b3) - Medical trust color
 * - Secondary: Gray (#6c757d) - Neutral actions
 * - Success: Green (#28a745) - Positive actions
 * - Error: Red (#dc3545) - Errors, deletions
 * - Warning: Yellow (#856404) - Warnings, cautions
 */

const theme = createTheme({
  palette: {
    mode: 'light', // 'light' or 'dark'
    primary: {
      main: '#0056b3',
      light: '#3d7ec9',
      dark: '#003d82',
      contrastText: '#ffffff',
    },
    secondary: {
      main: '#6c757d',
      light: '#9ea5ab',
      dark: '#4a5258',
      contrastText: '#ffffff',
    },
    success: {
      main: '#28a745',
      light: '#5cb85c',
      dark: '#1e7e34',
    },
    error: {
      main: '#dc3545',
      light: '#e4606d',
      dark: '#bd2130',
    },
    warning: {
      main: '#ffc107',
      light: '#ffd54f',
      dark: '#c79100',
    },
    info: {
      main: '#17a2b8',
      light: '#5dced8',
      dark: '#117a8b',
    },
    background: {
      default: '#f8f9fa',
      paper: '#ffffff',
    },
    text: {
      primary: '#212529',
      secondary: '#6c757d',
      disabled: '#adb5bd',
    },
  },

  typography: {
    fontFamily: '"Roboto", "Helvetica", "Arial", sans-serif',
    fontSize: 16, // Base font size (WCAG minimum)
    h1: {
      fontSize: '2.5rem',
      fontWeight: 600,
      lineHeight: 1.2,
    },
    h2: {
      fontSize: '2rem',
      fontWeight: 600,
      lineHeight: 1.3,
    },
    h3: {
      fontSize: '1.75rem',
      fontWeight: 600,
      lineHeight: 1.4,
    },
    body1: {
      fontSize: '1rem',
      lineHeight: 1.5,
    },
    button: {
      fontSize: '1rem',
      fontWeight: 600,
      textTransform: 'none', // No uppercase (better readability)
    },
  },

  spacing: 8, // Base spacing unit (8px)

  shape: {
    borderRadius: 4, // Default border radius
  },

  components: {
    // Button customization
    MuiButton: {
      styleOverrides: {
        root: {
          padding: '10px 20px',
          minHeight: '44px', // WCAG touch target size
          fontSize: '1rem',
        },
        containedPrimary: {
          '&:hover': {
            backgroundColor: '#004494',
          },
        },
      },
    },

    // Input customization
    MuiTextField: {
      defaultProps: {
        variant: 'outlined',
        fullWidth: true,
      },
      styleOverrides: {
        root: {
          marginBottom: '16px',
        },
      },
    },

    // Table customization
    MuiTableCell: {
      styleOverrides: {
        head: {
          fontWeight: 600,
          backgroundColor: '#f8f9fa',
        },
      },
    },
  },
});

export default theme;
```

### Step 3: Button Component (Button.jsx)
```javascript
import React from 'react';
import PropTypes from 'prop-types';
import MuiButton from '@mui/material/Button';
import CircularProgress from '@mui/material/CircularProgress';

/**
 * Accessible Button Component
 *
 * Features:
 * - Multiple variants (primary, secondary, success, danger, link)
 * - Loading state with spinner
 * - Icon support (start/end)
 * - Full keyboard accessibility
 * - WCAG 2.1 AA compliant (color contrast, focus indicator)
 *
 * Usage:
 * <Button variant="primary" onClick={handleClick}>Save</Button>
 * <Button variant="danger" loading>Deleting...</Button>
 * <Button variant="link" startIcon={<AddIcon />}>Add Employee</Button>
 */

const Button = ({
  children,
  variant = 'primary',
  size = 'medium',
  fullWidth = false,
  disabled = false,
  loading = false,
  startIcon = null,
  endIcon = null,
  onClick,
  type = 'button',
  ariaLabel,
  ...props
}) => {
  // Map custom variants to MUI variants
  const variantMap = {
    primary: { variant: 'contained', color: 'primary' },
    secondary: { variant: 'outlined', color: 'secondary' },
    success: { variant: 'contained', color: 'success' },
    danger: { variant: 'contained', color: 'error' },
    warning: { variant: 'contained', color: 'warning' },
    link: { variant: 'text', color: 'primary' },
  };

  const { variant: muiVariant, color } = variantMap[variant] || variantMap.primary;

  return (
    <MuiButton
      variant={muiVariant}
      color={color}
      size={size}
      fullWidth={fullWidth}
      disabled={disabled || loading}
      startIcon={loading ? <CircularProgress size={16} color="inherit" /> : startIcon}
      endIcon={endIcon}
      onClick={onClick}
      type={type}
      aria-label={ariaLabel || (typeof children === 'string' ? children : undefined)}
      {...props}
    >
      {children}
    </MuiButton>
  );
};

Button.propTypes = {
  children: PropTypes.node.isRequired,
  variant: PropTypes.oneOf(['primary', 'secondary', 'success', 'danger', 'warning', 'link']),
  size: PropTypes.oneOf(['small', 'medium', 'large']),
  fullWidth: PropTypes.bool,
  disabled: PropTypes.bool,
  loading: PropTypes.bool,
  startIcon: PropTypes.node,
  endIcon: PropTypes.node,
  onClick: PropTypes.func,
  type: PropTypes.oneOf(['button', 'submit', 'reset']),
  ariaLabel: PropTypes.string,
};

export default Button;
```

### Step 4: Input Component (Input.jsx)
```javascript
import React, { useState } from 'react';
import PropTypes from 'prop-types';
import TextField from '@mui/material/TextField';
import InputAdornment from '@mui/material/InputAdornment';
import IconButton from '@mui/material/IconButton';
import Visibility from '@mui/icons-material/Visibility';
import VisibilityOff from '@mui/icons-material/VisibilityOff';

/**
 * Accessible Input Component
 *
 * Features:
 * - Multiple types (text, email, password, number, tel)
 * - Required indicator (*)
 * - Error validation with helper text
 * - Password visibility toggle
 * - Icon support (start/end adornments)
 * - Full ARIA support
 *
 * Usage:
 * <Input label="Full Name" required />
 * <Input label="Email" type="email" error="Invalid email" />
 * <Input label="Password" type="password" />
 */

const Input = ({
  label,
  type = 'text',
  value,
  onChange,
  placeholder,
  required = false,
  disabled = false,
  error = null,
  helperText = '',
  startIcon = null,
  endIcon = null,
  ...props
}) => {
  const [showPassword, setShowPassword] = useState(false);

  const handleClickShowPassword = () => {
    setShowPassword(!showPassword);
  };

  // Determine input type (handle password visibility)
  const inputType = type === 'password' && showPassword ? 'text' : type;

  // Password visibility toggle icon
  const passwordAdornment = type === 'password' && (
    <InputAdornment position="end">
      <IconButton
        aria-label={showPassword ? 'Hide password' : 'Show password'}
        onClick={handleClickShowPassword}
        edge="end"
      >
        {showPassword ? <VisibilityOff /> : <Visibility />}
      </IconButton>
    </InputAdornment>
  );

  return (
    <TextField
      label={label}
      type={inputType}
      value={value}
      onChange={onChange}
      placeholder={placeholder}
      required={required}
      disabled={disabled}
      error={Boolean(error)}
      helperText={error || helperText}
      fullWidth
      InputProps={{
        startAdornment: startIcon && <InputAdornment position="start">{startIcon}</InputAdornment>,
        endAdornment: endIcon || passwordAdornment,
      }}
      inputProps={{
        'aria-required': required,
        'aria-invalid': Boolean(error),
        'aria-describedby': error ? `${label}-error` : helperText ? `${label}-help` : undefined,
      }}
      {...props}
    />
  );
};

Input.propTypes = {
  label: PropTypes.string.isRequired,
  type: PropTypes.oneOf(['text', 'email', 'password', 'number', 'tel', 'url', 'search']),
  value: PropTypes.string,
  onChange: PropTypes.func,
  placeholder: PropTypes.string,
  required: PropTypes.bool,
  disabled: PropTypes.bool,
  error: PropTypes.string,
  helperText: PropTypes.string,
  startIcon: PropTypes.node,
  endIcon: PropTypes.node,
};

export default Input;
```

### Step 5: Table Component (Table.jsx)
```javascript
import React, { useState } from 'react';
import PropTypes from 'prop-types';
import {
  Table as MuiTable,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TablePagination,
  TableSortLabel,
  Paper,
  IconButton,
  Tooltip,
} from '@mui/material';
import EditIcon from '@mui/icons-material/Edit';
import DeleteIcon from '@mui/icons-material/Delete';

/**
 * Accessible Data Table Component
 *
 * Features:
 * - Sortable columns (click header to sort)
 * - Pagination (10, 25, 50, 100 rows per page)
 * - Row actions (edit, delete)
 * - Responsive (horizontal scroll on mobile)
 * - Accessible (ARIA labels, keyboard navigation)
 *
 * Usage:
 * <Table
 *   columns={[
 *     { id: 'name', label: 'Name', sortable: true },
 *     { id: 'email', label: 'Email' },
 *   ]}
 *   data={employees}
 *   onEdit={handleEdit}
 *   onDelete={handleDelete}
 * />
 */

const Table = ({
  columns,
  data,
  onEdit,
  onDelete,
  sortable = true,
  paginated = true,
  rowsPerPageOptions = [10, 25, 50, 100],
}) => {
  const [order, setOrder] = useState('asc');
  const [orderBy, setOrderBy] = useState(columns[0]?.id || '');
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(rowsPerPageOptions[0]);

  // Sort handler
  const handleSort = (columnId) => {
    const isAsc = orderBy === columnId && order === 'asc';
    setOrder(isAsc ? 'desc' : 'asc');
    setOrderBy(columnId);
  };

  // Pagination handlers
  const handleChangePage = (event, newPage) => {
    setPage(newPage);
  };

  const handleChangeRowsPerPage = (event) => {
    setRowsPerPage(parseInt(event.target.value, 10));
    setPage(0);
  };

  // Sort data
  const sortedData = React.useMemo(() => {
    const comparator = (a, b) => {
      if (b[orderBy] < a[orderBy]) return order === 'asc' ? 1 : -1;
      if (b[orderBy] > a[orderBy]) return order === 'asc' ? -1 : 1;
      return 0;
    };

    return [...data].sort(comparator);
  }, [data, order, orderBy]);

  // Paginate data
  const paginatedData = paginated
    ? sortedData.slice(page * rowsPerPage, page * rowsPerPage + rowsPerPage)
    : sortedData;

  return (
    <Paper>
      <TableContainer>
        <MuiTable aria-label="Data table">
          <TableHead>
            <TableRow>
              {columns.map((column) => (
                <TableCell key={column.id} align={column.align || 'left'}>
                  {sortable && column.sortable !== false ? (
                    <TableSortLabel
                      active={orderBy === column.id}
                      direction={orderBy === column.id ? order : 'asc'}
                      onClick={() => handleSort(column.id)}
                    >
                      {column.label}
                    </TableSortLabel>
                  ) : (
                    column.label
                  )}
                </TableCell>
              ))}
              {(onEdit || onDelete) && <TableCell align="right">Actions</TableCell>}
            </TableRow>
          </TableHead>

          <TableBody>
            {paginatedData.map((row, index) => (
              <TableRow key={row.id || index} hover>
                {columns.map((column) => (
                  <TableCell key={column.id} align={column.align || 'left'}>
                    {column.render ? column.render(row[column.id], row) : row[column.id]}
                  </TableCell>
                ))}

                {(onEdit || onDelete) && (
                  <TableCell align="right">
                    {onEdit && (
                      <Tooltip title="Edit">
                        <IconButton
                          aria-label={`Edit ${row.name || 'row'}`}
                          onClick={() => onEdit(row)}
                          size="small"
                        >
                          <EditIcon />
                        </IconButton>
                      </Tooltip>
                    )}
                    {onDelete && (
                      <Tooltip title="Delete">
                        <IconButton
                          aria-label={`Delete ${row.name || 'row'}`}
                          onClick={() => onDelete(row)}
                          size="small"
                          color="error"
                        >
                          <DeleteIcon />
                        </IconButton>
                      </Tooltip>
                    )}
                  </TableCell>
                )}
              </TableRow>
            ))}
          </TableBody>
        </MuiTable>
      </TableContainer>

      {paginated && (
        <TablePagination
          rowsPerPageOptions={rowsPerPageOptions}
          component="div"
          count={sortedData.length}
          rowsPerPage={rowsPerPage}
          page={page}
          onPageChange={handleChangePage}
          onRowsPerPageChange={handleChangeRowsPerPage}
        />
      )}
    </Paper>
  );
};

Table.propTypes = {
  columns: PropTypes.arrayOf(
    PropTypes.shape({
      id: PropTypes.string.isRequired,
      label: PropTypes.string.isRequired,
      align: PropTypes.oneOf(['left', 'center', 'right']),
      sortable: PropTypes.bool,
      render: PropTypes.func,
    })
  ).isRequired,
  data: PropTypes.array.isRequired,
  onEdit: PropTypes.func,
  onDelete: PropTypes.func,
  sortable: PropTypes.bool,
  paginated: PropTypes.bool,
  rowsPerPageOptions: PropTypes.arrayOf(PropTypes.number),
};

export default Table;
```

### Step 6: Modal Component (Modal.jsx)
```javascript
import React from 'react';
import PropTypes from 'prop-types';
import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  IconButton,
} from '@mui/material';
import CloseIcon from '@mui/icons-material/Close';

/**
 * Accessible Modal Dialog Component
 *
 * Features:
 * - Focus trap (Tab cycles within modal)
 * - Escape key handler (closes modal)
 * - Backdrop click (closes modal)
 * - Focus return (returns focus to trigger element)
 * - ARIA attributes (role="dialog", aria-labelledby)
 *
 * Usage:
 * <Modal open={open} onClose={handleClose} title="Add Employee">
 *   <Form>...</Form>
 * </Modal>
 */

const Modal = ({
  open,
  onClose,
  title,
  children,
  actions = null,
  maxWidth = 'sm',
  fullWidth = true,
}) => {
  return (
    <Dialog
      open={open}
      onClose={onClose}
      maxWidth={maxWidth}
      fullWidth={fullWidth}
      aria-labelledby="modal-title"
      aria-describedby="modal-description"
    >
      <DialogTitle id="modal-title">
        {title}
        <IconButton
          aria-label="Close modal"
          onClick={onClose}
          sx={{
            position: 'absolute',
            right: 8,
            top: 8,
            color: (theme) => theme.palette.grey[500],
          }}
        >
          <CloseIcon />
        </IconButton>
      </DialogTitle>

      <DialogContent id="modal-description">{children}</DialogContent>

      {actions && <DialogActions>{actions}</DialogActions>}
    </Dialog>
  );
};

Modal.propTypes = {
  open: PropTypes.bool.isRequired,
  onClose: PropTypes.func.isRequired,
  title: PropTypes.string.isRequired,
  children: PropTypes.node.isRequired,
  actions: PropTypes.node,
  maxWidth: PropTypes.oneOf(['xs', 'sm', 'md', 'lg', 'xl']),
  fullWidth: PropTypes.bool,
};

export default Modal;
```

### Step 7: Storybook Configuration (.storybook/main.js)
```javascript
module.exports = {
  stories: ['../src/components/**/*.stories.js'],
  addons: [
    '@storybook/addon-links',
    '@storybook/addon-essentials',
    '@storybook/addon-interactions',
    '@storybook/addon-a11y', // Accessibility testing addon
  ],
  framework: '@storybook/react',
  core: {
    builder: '@storybook/builder-webpack5',
  },
};
```

### Step 8: Button Storybook Story (Button.stories.js)
```javascript
import React from 'react';
import Button from './Button';
import AddIcon from '@mui/icons-material/Add';
import SaveIcon from '@mui/icons-material/Save';

export default {
  title: 'Components/Button',
  component: Button,
  argTypes: {
    variant: {
      control: { type: 'select' },
      options: ['primary', 'secondary', 'success', 'danger', 'warning', 'link'],
    },
    size: {
      control: { type: 'select' },
      options: ['small', 'medium', 'large'],
    },
  },
};

const Template = (args) => <Button {...args} />;

export const Primary = Template.bind({});
Primary.args = {
  children: 'Primary Button',
  variant: 'primary',
};

export const Secondary = Template.bind({});
Secondary.args = {
  children: 'Secondary Button',
  variant: 'secondary',
};

export const Success = Template.bind({});
Success.args = {
  children: 'Save',
  variant: 'success',
  startIcon: <SaveIcon />,
};

export const Danger = Template.bind({});
Danger.args = {
  children: 'Delete',
  variant: 'danger',
};

export const Loading = Template.bind({});
Loading.args = {
  children: 'Saving...',
  variant: 'primary',
  loading: true,
};

export const Disabled = Template.bind({});
Disabled.args = {
  children: 'Disabled',
  variant: 'primary',
  disabled: true,
};

export const WithIcon = Template.bind({});
WithIcon.args = {
  children: 'Add Employee',
  variant: 'primary',
  startIcon: <AddIcon />,
};
```

### Step 9: Unit Tests (Button.test.js)
```javascript
import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import '@testing-library/jest-dom';
import Button from './Button';

describe('Button Component', () => {
  test('renders with children text', () => {
    render(<Button>Click Me</Button>);
    expect(screen.getByRole('button', { name: 'Click Me' })).toBeInTheDocument();
  });

  test('calls onClick handler when clicked', () => {
    const handleClick = jest.fn();
    render(<Button onClick={handleClick}>Click Me</Button>);

    fireEvent.click(screen.getByRole('button'));
    expect(handleClick).toHaveBeenCalledTimes(1);
  });

  test('is disabled when disabled prop is true', () => {
    render(<Button disabled>Click Me</Button>);
    expect(screen.getByRole('button')).toBeDisabled();
  });

  test('shows loading spinner when loading prop is true', () => {
    render(<Button loading>Loading</Button>);
    expect(screen.getByRole('button')).toBeDisabled();
    expect(screen.getByRole('progressbar')).toBeInTheDocument();
  });

  test('renders with primary variant styling', () => {
    const { container } = render(<Button variant="primary">Primary</Button>);
    const button = container.querySelector('button');
    expect(button).toHaveClass('MuiButton-containedPrimary');
  });

  test('renders with danger variant styling', () => {
    const { container } = render(<Button variant="danger">Delete</Button>);
    const button = container.querySelector('button');
    expect(button).toHaveClass('MuiButton-containedError');
  });

  test('has accessible aria-label', () => {
    render(<Button ariaLabel="Save employee">💾</Button>);
    expect(screen.getByRole('button', { name: 'Save employee' })).toBeInTheDocument();
  });
});
```

---

## Testing Requirements

### Unit Tests
1. ✅ **Button:** Click handler, disabled state, loading state, variants
2. ✅ **Input:** Value change, validation, error display, password toggle
3. ✅ **Table:** Sorting, pagination, row actions (edit/delete)
4. ✅ **Modal:** Open/close, Escape key, focus trap
5. ✅ **Alert:** Render variants (success/error/warning), dismiss button

### Visual Regression Tests
1. ✅ **Chromatic:** Compare component screenshots to baseline
2. ✅ **Verify:** All variants render correctly (primary, secondary, etc.)
3. ✅ **Verify:** Responsive design on mobile, tablet, desktop

### Accessibility Tests
1. ✅ **axe-core:** 0 violations for all components
2. ✅ **Keyboard Navigation:** Tab order, focus indicators
3. ✅ **Screen Reader:** ARIA labels announced correctly

---

## Rollback Plan

If component library causes issues:
1. **Revert to Legacy:** Use old HTML/CSS temporarily
2. **Disable Storybook:** Remove if blocking deployment
3. **Keep Components:** Keep working components, revert problematic ones
4. **Document Issues:** Create GitHub issues for each problem

---

## Definition of Done

- [ ] Component library created (Button, Input, Select, Table, Modal, Alert, Card, Spinner)
- [ ] Theme configuration with design tokens (colors, typography, spacing)
- [ ] Storybook deployed with all component examples
- [ ] Unit tests written for all components (>80% coverage)
- [ ] Visual regression tests configured (Chromatic or Percy)
- [ ] Accessibility tests pass (axe-core, 0 violations)
- [ ] Documentation created (component API, usage examples)
- [ ] All components responsive (mobile, tablet, desktop)
- [ ] All components WCAG 2.1 AA compliant
- [ ] Dark mode support implemented
- [ ] Cross-browser testing passed (Chrome, Firefox, Safari)
- [ ] Code reviewed and approved
- [ ] Merged to main branch

---

## References

- [Material-UI Documentation](https://mui.com/material-ui/getting-started/)
- [Storybook Documentation](https://storybook.js.org/docs/react/get-started/introduction)
- [React Testing Library](https://testing-library.com/docs/react-testing-library/intro/)
- [Chromatic Visual Testing](https://www.chromatic.com/docs/)

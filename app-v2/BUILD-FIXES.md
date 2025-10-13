# Build Fixes - October 13, 2025

> **Note:** For complete build status and next steps, see [BUILD-STATUS.md](BUILD-STATUS.md)

## Issues Fixed

### 1. Java Version Mismatch
**Problem:** Maven was using Java 25 by default, but the project requires Java 17. This caused a compiler initialization error:
```
Fatal error compiling: java.lang.ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN
```

**Solution:** Set `JAVA_HOME` to Java 17 before running Maven commands:
```bash
export JAVA_HOME=/Users/rahulchauhan/Library/Java/JavaVirtualMachines/corretto-17.0.15/Contents/Home
mvn clean install
```

**Helper Script Created:** Use `./mvnw-java17.sh` instead of `mvn` to automatically use the correct Java version:
```bash
./mvnw-java17.sh clean install
./mvnw-java17.sh test
./mvnw-java17.sh clean package
```

### 2. Missing PasswordEncoder Bean
**Problem:** All integration tests were failing with:
```
No qualifying bean of type 'org.springframework.security.crypto.password.PasswordEncoder' available
```

This was causing the `EmployeeManagementService` bean creation to fail because it requires a `PasswordEncoder` dependency for password hashing.

**Solution:** Created `SecurityConfig.java` class that provides:
- `PasswordEncoder` bean using BCrypt algorithm
- Basic Spring Security configuration
- Security filter chain with CSRF disabled for initial development

**File Created:** `src/main/java/com/hospital/common/config/SecurityConfig.java`

## Test Results

### Before Fixes
- **Tests run:** 42
- **Failures:** 0
- **Errors:** 29
- **Status:** FAILED

### After Fixes
- **Tests run:** 42
- **Failures:** 0
- **Errors:** 0
- **Status:** SUCCESS ✅

## Quick Start

### Option 1: Using the helper script
```bash
./mvnw-java17.sh clean install
./mvnw-java17.sh test
```

### Option 2: Setting JAVA_HOME manually
```bash
export JAVA_HOME=/Users/rahulchauhan/Library/Java/JavaVirtualMachines/corretto-17.0.15/Contents/Home
mvn clean install
mvn test
```

### Option 3: Setting default Java version (permanent)
Add this to your `~/.zshrc` or `~/.bash_profile`:
```bash
export JAVA_HOME=/Users/rahulchauhan/Library/Java/JavaVirtualMachines/corretto-17.0.15/Contents/Home
export PATH=$JAVA_HOME/bin:$PATH
```

Then reload your shell:
```bash
source ~/.zshrc  # or source ~/.bash_profile
```

## Build Commands

### Clean and compile
```bash
./mvnw-java17.sh clean compile
```

### Run all tests
```bash
./mvnw-java17.sh test
```

### Package application
```bash
./mvnw-java17.sh clean package
```

### Skip tests during build
```bash
./mvnw-java17.sh clean package -DskipTests
```

## Verification

To verify the fixes are working:
```bash
# Check Java version being used
./mvnw-java17.sh -version

# Run tests
./mvnw-java17.sh test

# Expected output should end with:
# Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
# BUILD SUCCESS
```

## Notes

- The `SecurityConfig` is currently configured to permit all requests for development purposes
- TODO: Implement proper authentication and authorization rules based on user roles (Admin, Doctor, Nurse, etc.)
- The BCrypt password encoder will automatically salt and hash passwords during employee creation/update

# HMS-INF-007: Code Quality Gates

## Story Information

- **Story ID:** HMS-INF-007
- **Title:** Code Quality Gates and Static Analysis Setup
- **Module:** Infrastructure
- **Phase:** 1 (Foundation Setup)
- **Priority:** High
- **Estimated Effort:** 4 hours
- **Dependencies:** HMS-INF-001 (Spring Boot Project Setup), HMS-INF-005 (CI/CD Pipeline)

## Description

As a development team lead, I want to enforce code quality standards through automated static analysis tools, so that code maintainability is high, bugs are detected early, and the team follows consistent coding standards.

## Current State (Legacy Code)

The legacy codebase has no automated quality enforcement:
- No code style checking
- No static analysis for bugs
- Inconsistent coding standards across the team
- Manual code reviews catch issues late
- No automated security vulnerability detection
- Technical debt accumulates untracked

## Target State

### Checkstyle Configuration

```xml
<!-- checkstyle.xml -->
<?xml version="1.0"?>
<!DOCTYPE module PUBLIC
  "-//Checkstyle//DTD Checkstyle Configuration 1.3//EN"
  "https://checkstyle.org/dtds/configuration_1_3.dtd">

<module name="Checker">
    <property name="severity" value="error"/>
    <property name="fileExtensions" value="java"/>

    <!-- Whitespace -->
    <module name="FileTabCharacter">
        <property name="eachLine" value="true"/>
    </module>

    <module name="TreeWalker">
        <!-- Naming Conventions -->
        <module name="ConstantName"/>
        <module name="LocalFinalVariableName"/>
        <module name="LocalVariableName"/>
        <module name="MemberName"/>
        <module name="MethodName"/>
        <module name="PackageName"/>
        <module name="ParameterName"/>
        <module name="StaticVariableName"/>
        <module name="TypeName"/>

        <!-- Imports -->
        <module name="AvoidStarImport"/>
        <module name="IllegalImport"/>
        <module name="RedundantImport"/>
        <module name="UnusedImports"/>

        <!-- Size Violations -->
        <module name="MethodLength">
            <property name="max" value="150"/>
        </module>
        <module name="ParameterNumber">
            <property name="max" value="7"/>
        </module>

        <!-- Coding -->
        <module name="EmptyStatement"/>
        <module name="EqualsHashCode"/>
        <module name="IllegalInstantiation"/>
        <module name="InnerAssignment"/>
        <module name="MissingSwitchDefault"/>
        <module name="SimplifyBooleanExpression"/>
        <module name="SimplifyBooleanReturn"/>

        <!-- Class Design -->
        <module name="FinalClass"/>
        <module name="HideUtilityClassConstructor"/>
        <module name="InterfaceIsType"/>
        <module name="VisibilityModifier"/>

        <!-- Miscellaneous -->
        <module name="ArrayTypeStyle"/>
        <module name="UpperEll"/>

        <!-- Javadoc -->
        <module name="JavadocType">
            <property name="scope" value="public"/>
        </module>
        <module name="JavadocMethod">
            <property name="scope" value="public"/>
        </module>
    </module>
</module>
```

### PMD Configuration

```xml
<!-- pmd-ruleset.xml -->
<?xml version="1.0"?>
<ruleset name="Hospital Management Custom Rules"
    xmlns="http://pmd.sourceforge.net/ruleset/2.0.0"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://pmd.sourceforge.net/ruleset/2.0.0
    https://pmd.sourceforge.io/ruleset_2_0_0.xsd">

    <description>PMD rules for Hospital Management System</description>

    <!-- Best Practices -->
    <rule ref="category/java/bestpractices.xml">
        <exclude name="JUnitAssertionsShouldIncludeMessage"/>
        <exclude name="JUnitTestContainsTooManyAsserts"/>
    </rule>

    <!-- Code Style -->
    <rule ref="category/java/codestyle.xml">
        <exclude name="AtLeastOneConstructor"/>
        <exclude name="OnlyOneReturn"/>
        <exclude name="ShortVariable"/>
        <exclude name="LongVariable"/>
        <exclude name="CommentDefaultAccessModifier"/>
    </rule>

    <!-- Design -->
    <rule ref="category/java/design.xml">
        <exclude name="LawOfDemeter"/>
        <exclude name="LoosePackageCoupling"/>
    </rule>

    <!-- Custom rule: method length -->
    <rule ref="category/java/design.xml/ExcessiveMethodLength">
        <properties>
            <property name="minimum" value="100"/>
        </properties>
    </rule>

    <!-- Documentation -->
    <rule ref="category/java/documentation.xml">
        <exclude name="CommentRequired"/>
    </rule>

    <!-- Error Prone -->
    <rule ref="category/java/errorprone.xml"/>

    <!-- Multithreading -->
    <rule ref="category/java/multithreading.xml"/>

    <!-- Performance -->
    <rule ref="category/java/performance.xml"/>

    <!-- Security -->
    <rule ref="category/java/security.xml"/>
</ruleset>
```

### SpotBugs Configuration

```xml
<!-- spotbugs-exclude.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<FindBugsFilter>
    <!-- Exclude generated code -->
    <Match>
        <Package name="~.*\.generated\..*"/>
    </Match>

    <!-- Exclude test code from certain checks -->
    <Match>
        <Class name="~.*Test$"/>
        <Bug pattern="DMI_HARDCODED_ABSOLUTE_FILENAME"/>
    </Match>

    <!-- Exclude entity classes from serialization warnings -->
    <Match>
        <Class name="~com\.hospital\.module\..*\.entity\..*"/>
        <Bug pattern="SE_NO_SERIALVERSIONID"/>
    </Match>
</FindBugsFilter>
```

### SonarQube Properties

```properties
# sonar-project.properties
sonar.projectKey=hospital-management-system
sonar.projectName=Hospital Management System
sonar.projectVersion=1.0.0

# Source code
sonar.sources=src/main/java
sonar.tests=src/test/java

# Encoding
sonar.sourceEncoding=UTF-8

# Java version
sonar.java.source=21
sonar.java.target=21

# Coverage
sonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml

# Exclusions
sonar.exclusions=**/generated/**,**/config/**

# Quality Gates
sonar.qualitygate.wait=true
sonar.qualitygate.timeout=300

# Rules
sonar.java.coveragePlugin=jacoco
sonar.dynamicAnalysis=reuseReports

# Duplications
sonar.cpd.exclusions=**/entity/**,**/dto/**
```

### EditorConfig

```ini
# .editorconfig
root = true

[*]
charset = utf-8
end_of_line = lf
insert_final_newline = true
trim_trailing_whitespace = true

[*.java]
indent_style = space
indent_size = 4
max_line_length = 120

[*.{xml,yaml,yml}]
indent_style = space
indent_size = 2

[*.md]
max_line_length = off
trim_trailing_whitespace = false

[*.properties]
indent_style = space
indent_size = 2
```

### Maven POM Quality Plugins

```xml
<build>
    <plugins>
        <!-- Checkstyle -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-checkstyle-plugin</artifactId>
            <version>3.3.1</version>
            <dependencies>
                <dependency>
                    <groupId>com.puppycrawl.tools</groupId>
                    <artifactId>checkstyle</artifactId>
                    <version>10.12.7</version>
                </dependency>
            </dependencies>
            <configuration>
                <configLocation>checkstyle.xml</configLocation>
                <consoleOutput>true</consoleOutput>
                <failsOnError>true</failsOnError>
                <violationSeverity>warning</violationSeverity>
            </configuration>
            <executions>
                <execution>
                    <id>validate</id>
                    <phase>validate</phase>
                    <goals>
                        <goal>check</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>

        <!-- PMD -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-pmd-plugin</artifactId>
            <version>3.21.2</version>
            <configuration>
                <rulesets>
                    <ruleset>pmd-ruleset.xml</ruleset>
                </rulesets>
                <printFailingErrors>true</printFailingErrors>
                <failOnViolation>true</failOnViolation>
                <linkXRef>false</linkXRef>
            </configuration>
            <executions>
                <execution>
                    <id>pmd-check</id>
                    <phase>verify</phase>
                    <goals>
                        <goal>check</goal>
                        <goal>cpd-check</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>

        <!-- SpotBugs -->
        <plugin>
            <groupId>com.github.spotbugs</groupId>
            <artifactId>spotbugs-maven-plugin</artifactId>
            <version>4.8.3.0</version>
            <configuration>
                <effort>Max</effort>
                <threshold>Medium</threshold>
                <excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>
                <plugins>
                    <plugin>
                        <groupId>com.h3xstream.findsecbugs</groupId>
                        <artifactId>findsecbugs-plugin</artifactId>
                        <version>1.12.0</version>
                    </plugin>
                </plugins>
            </configuration>
            <executions>
                <execution>
                    <id>spotbugs-check</id>
                    <phase>verify</phase>
                    <goals>
                        <goal>check</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>

        <!-- Enforcer -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-enforcer-plugin</artifactId>
            <version>3.4.1</version>
            <executions>
                <execution>
                    <id>enforce-maven</id>
                    <goals>
                        <goal>enforce</goal>
                    </goals>
                    <configuration>
                        <rules>
                            <requireMavenVersion>
                                <version>3.8.0</version>
                            </requireMavenVersion>
                            <requireJavaVersion>
                                <version>21</version>
                            </requireJavaVersion>
                            <banDuplicatePomDependencyVersions/>
                            <dependencyConvergence/>
                        </rules>
                    </configuration>
                </execution>
            </executions>
        </plugin>

        <!-- Versions -->
        <plugin>
            <groupId>org.codehaus.mojo</groupId>
            <artifactId>versions-maven-plugin</artifactId>
            <version>2.16.2</version>
            <configuration>
                <generateBackupPoms>false</generateBackupPoms>
            </configuration>
        </plugin>
    </plugins>
</build>

<reporting>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-jxr-plugin</artifactId>
            <version>3.3.2</version>
        </plugin>
    </plugins>
</reporting>
```

### Pre-commit Hook

```bash
#!/bin/bash
# .git/hooks/pre-commit

echo "Running pre-commit quality checks..."

# Run Checkstyle
echo "Running Checkstyle..."
mvn checkstyle:check -q
if [ $? -ne 0 ]; then
    echo "❌ Checkstyle violations found. Please fix before committing."
    exit 1
fi

# Run SpotBugs (on staged files only for speed)
echo "Running SpotBugs..."
mvn spotbugs:check -q
if [ $? -ne 0 ]; then
    echo "❌ SpotBugs violations found. Please fix before committing."
    exit 1
fi

# Run unit tests
echo "Running unit tests..."
mvn test -q
if [ $? -ne 0 ]; then
    echo "❌ Unit tests failed. Please fix before committing."
    exit 1
fi

echo "✅ All quality checks passed!"
exit 0
```

## Acceptance Criteria

### 1. Checkstyle Integration

**GIVEN** Checkstyle is configured
**WHEN** I run `mvn checkstyle:check`
**THEN** it should check all Java files
**AND** report violations according to checkstyle.xml rules
**AND** fail build if violations exceed severity threshold

### 2. Code Style Violations Detection

**GIVEN** Java code with style violations (e.g., star imports, missing javadoc)
**WHEN** Checkstyle runs
**THEN** violations should be reported with file, line number, and rule
**AND** build should fail with clear error message
**AND** developer can fix violations and retry

### 3. PMD Bug Detection

**GIVEN** PMD is configured
**WHEN** I run `mvn pmd:check`
**THEN** it should analyze code for common bugs
**AND** detect issues like empty catch blocks, unused variables
**AND** fail build on priority 1 and 2 violations

### 4. Copy-Paste Detection

**GIVEN** duplicated code exists in codebase
**WHEN** PMD CPD runs (`mvn pmd:cpd-check`)
**THEN** it should detect code duplication
**AND** report files and line numbers with duplicates
**AND** fail build if duplication exceeds threshold (e.g., 30 tokens)

### 5. SpotBugs Static Analysis

**GIVEN** SpotBugs is configured
**WHEN** I run `mvn spotbugs:check`
**THEN** it should analyze bytecode for bugs
**AND** detect issues like null pointer risks, resource leaks
**AND** fail build on high and medium priority bugs

### 6. Security Vulnerability Detection

**GIVEN** FindSecBugs plugin is integrated
**WHEN** SpotBugs runs
**THEN** it should scan for security vulnerabilities
**AND** detect issues like SQL injection, XSS, insecure crypto
**AND** report security bugs separately

### 7. Dependency Convergence

**GIVEN** Maven Enforcer plugin is configured
**WHEN** build runs
**THEN** it should check for dependency conflicts
**AND** fail build if multiple versions of same dependency exist
**AND** require explicit dependency management

### 8. Java and Maven Version Enforcement

**GIVEN** project requires Java 21 and Maven 3.8+
**WHEN** build runs on incompatible version
**THEN** Enforcer plugin should fail build immediately
**AND** display clear message about required versions

### 9. SonarQube Integration

**GIVEN** SonarQube server is configured
**WHEN** `mvn sonar:sonar` runs
**THEN** code should be analyzed and results uploaded
**AND** quality gate status should be returned
**AND** build should fail if quality gate fails

### 10. Quality Metrics Dashboard

**GIVEN** SonarQube analysis completes
**WHEN** I access SonarQube dashboard
**THEN** I should see metrics for:
- Code coverage percentage
- Code smells count
- Bugs count
- Security vulnerabilities count
- Technical debt ratio
- Duplication percentage

### 11. IDE Integration

**GIVEN** Checkstyle plugin installed in IntelliJ/Eclipse
**WHEN** developer opens Java file
**THEN** IDE should highlight style violations in real-time
**AND** provide quick fixes for common violations
**AND** match CI pipeline rules exactly

### 12. Pre-commit Hook Enforcement

**GIVEN** pre-commit hook is installed
**WHEN** developer attempts to commit code
**THEN** quality checks should run automatically
**AND** commit should be blocked if checks fail
**AND** developer sees clear feedback on what to fix

### 13. Pull Request Quality Gate

**GIVEN** PR is opened
**WHEN** CI pipeline runs
**THEN** quality report should be posted as PR comment
**AND** PR should be blocked from merge if quality gate fails
**AND** reviewer can see quality metrics before reviewing

### 14. Outdated Dependency Detection

**GIVEN** versions plugin is configured
**WHEN** `mvn versions:display-dependency-updates` runs
**THEN** it should list all outdated dependencies
**AND** show current and latest versions
**AND** help team keep dependencies up-to-date

### 15. Code Quality Reports

**GIVEN** build completes successfully
**WHEN** reports are generated
**THEN** HTML reports should be created in `target/site/`
**AND** reports should include:
- Checkstyle results
- PMD results
- SpotBugs results
- Test coverage (Jacoco)

## Technical Implementation

### IDE Setup Instructions

```markdown
# IntelliJ IDEA Setup

1. Install Checkstyle-IDEA plugin
2. Go to Settings > Tools > Checkstyle
3. Add checkstyle.xml as configuration file
4. Set as active ruleset
5. Enable real-time scanning

# Eclipse Setup

1. Install Checkstyle Plugin from Eclipse Marketplace
2. Right-click project > Properties > Checkstyle
3. Import checkstyle.xml
4. Enable Checkstyle for project

# VS Code Setup

1. Install "Checkstyle for Java" extension
2. Install "SonarLint" extension
3. Extensions will auto-detect checkstyle.xml
```

### Install Pre-commit Hook

```bash
# scripts/install-hooks.sh
#!/bin/bash

HOOK_DIR=".git/hooks"
HOOK_FILE="$HOOK_DIR/pre-commit"

# Create hooks directory if it doesn't exist
mkdir -p "$HOOK_DIR"

# Copy pre-commit hook
cp scripts/pre-commit.sh "$HOOK_FILE"
chmod +x "$HOOK_FILE"

echo "✅ Pre-commit hook installed successfully!"
echo "To bypass hook temporarily: git commit --no-verify"
```

### Quality Check Script

```bash
# scripts/quality-check.sh
#!/bin/bash

set -e

echo "🔍 Running comprehensive quality checks..."

echo "1️⃣ Checkstyle..."
mvn checkstyle:check

echo "2️⃣ PMD..."
mvn pmd:check pmd:cpd-check

echo "3️⃣ SpotBugs..."
mvn spotbugs:check

echo "4️⃣ Unit Tests..."
mvn test

echo "5️⃣ Code Coverage..."
mvn jacoco:check

echo "6️⃣ Dependency Check..."
mvn org.owasp:dependency-check-maven:check

echo "✅ All quality checks passed!"
echo "📊 View reports in target/site/"
```

## Business Rules to Preserve

1. **Zero Tolerance for Critical Bugs:** Build fails on SpotBugs priority 1 bugs
2. **Security First:** Build fails on any security vulnerabilities detected
3. **Code Coverage Threshold:** Minimum 70% coverage required
4. **No Duplicated Code:** Build fails if duplication > 5%
5. **Consistent Style:** All code must follow Checkstyle rules
6. **Documented Public APIs:** Public classes and methods must have Javadoc
7. **Dependency Safety:** Only approved, up-to-date dependencies allowed

## Testing Requirements

### Manual Testing

```bash
# Test Checkstyle on clean code
mvn checkstyle:check
# Expected: BUILD SUCCESS

# Introduce style violation and test
# Add: import java.util.*;
mvn checkstyle:check
# Expected: BUILD FAILURE with "AvoidStarImport" violation

# Test PMD
mvn pmd:check
# Expected: BUILD SUCCESS

# Introduce bug and test
# Add: catch (Exception e) {} // empty catch
mvn pmd:check
# Expected: BUILD FAILURE with "EmptyCatchBlock" violation

# Test SpotBugs
mvn compile spotbugs:check
# Expected: BUILD SUCCESS

# Test SonarQube (requires SonarQube server)
mvn sonar:sonar -Dsonar.host.url=http://localhost:9000
# Expected: Analysis uploaded successfully

# Test pre-commit hook
git add .
git commit -m "test commit"
# Expected: Quality checks run automatically
```

## Rollback Plan

1. **Remove Quality Plugins:**
   ```bash
   # Comment out quality plugins in pom.xml
   # Remove configuration files
   git checkout HEAD~1 -- pom.xml checkstyle.xml pmd-ruleset.xml
   ```

2. **Disable CI Quality Checks:**
   ```yaml
   # In .github/workflows/ci.yml, comment out:
   # - code-quality job
   # - dependency-check job
   ```

3. **Remove Pre-commit Hook:**
   ```bash
   rm .git/hooks/pre-commit
   ```

## Definition of Done

- [ ] checkstyle.xml configuration created
- [ ] pmd-ruleset.xml configuration created
- [ ] spotbugs-exclude.xml configuration created
- [ ] sonar-project.properties created
- [ ] .editorconfig created
- [ ] Maven POM updated with quality plugins
- [ ] Pre-commit hook script created
- [ ] Install hooks script created
- [ ] Quality check script created
- [ ] README updated with quality check instructions
- [ ] Team trained on quality tools
- [ ] IDE setup guide documented
- [ ] Checkstyle passes on current codebase
- [ ] PMD passes on current codebase
- [ ] SpotBugs passes on current codebase
- [ ] CI pipeline enforces quality gates
- [ ] Pre-commit hook tested and working
- [ ] SonarQube project created and configured
- [ ] Quality dashboard accessible to team
- [ ] Documentation reviewed and approved

# HMS-INF-005: CI/CD Pipeline Setup

## Story Information

- **Story ID:** HMS-INF-005
- **Title:** CI/CD Pipeline Setup with GitHub Actions
- **Module:** Infrastructure
- **Phase:** 1 (Foundation Setup)
- **Priority:** High
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-INF-001 (Spring Boot Project Setup)

## Description

As a DevOps engineer, I want to set up a continuous integration and continuous deployment pipeline using GitHub Actions, so that code changes are automatically built, tested, and validated before merging.

## Current State (Legacy Code)

The legacy Java EE application has no automated CI/CD pipeline:
- Manual WAR file packaging (`mvn clean package`)
- Manual deployment to Tomcat/JBoss
- No automated testing on commits
- No code quality checks before merge
- Manual version management

**Problems with Current Approach:**
- Risk of deploying untested code
- Inconsistent build environments
- No enforcement of code quality standards
- Slow feedback loop for developers
- No automated release process

## Target State

```yaml
# .github/workflows/ci.yml
name: CI Pipeline

on:
  push:
    branches: [ main, develop, 'release/**' ]
  pull_request:
    branches: [ main, develop ]

env:
  JAVA_VERSION: '21'
  MAVEN_OPTS: -Xmx1024m

jobs:
  build:
    name: Build and Test
    runs-on: ubuntu-latest

    services:
      mysql:
        image: mysql:8.0
        env:
          MYSQL_ROOT_PASSWORD: testpass
          MYSQL_DATABASE: hospital_test_db
        ports:
          - 3306:3306
        options: >-
          --health-cmd="mysqladmin ping"
          --health-interval=10s
          --health-timeout=5s
          --health-retries=5

    steps:
      - name: Checkout code
        uses: actions/checkout@v4
        with:
          fetch-depth: 0  # Full history for SonarQube

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: ${{ env.JAVA_VERSION }}
          cache: 'maven'

      - name: Cache Maven dependencies
        uses: actions/cache@v4
        with:
          path: ~/.m2/repository
          key: ${{ runner.os }}-maven-${{ hashFiles('**/pom.xml') }}
          restore-keys: |
            ${{ runner.os }}-maven-

      - name: Build with Maven
        run: mvn clean compile -B -V

      - name: Run unit tests
        run: mvn test -B
        env:
          SPRING_PROFILES_ACTIVE: test

      - name: Run integration tests
        run: mvn verify -P integration-tests -B
        env:
          SPRING_PROFILES_ACTIVE: test
          SPRING_DATASOURCE_URL: jdbc:mysql://localhost:3306/hospital_test_db
          SPRING_DATASOURCE_USERNAME: root
          SPRING_DATASOURCE_PASSWORD: testpass

      - name: Generate test coverage report
        run: mvn jacoco:report -B

      - name: Upload coverage to Codecov
        uses: codecov/codecov-action@v4
        with:
          file: ./target/site/jacoco/jacoco.xml
          flags: unittests
          name: codecov-umbrella
          fail_ci_if_error: true

      - name: SonarQube analysis
        if: github.event_name == 'push' || github.event.pull_request.head.repo.full_name == github.repository
        env:
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
          SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
        run: |
          mvn sonar:sonar \
            -Dsonar.projectKey=hospital-management-system \
            -Dsonar.host.url=${{ secrets.SONAR_HOST_URL }} \
            -Dsonar.login=${{ secrets.SONAR_TOKEN }}

      - name: Build Docker image
        if: github.event_name == 'push'
        run: |
          docker build -t hospital-management:${{ github.sha }} .
          docker tag hospital-management:${{ github.sha }} hospital-management:latest

      - name: Run container security scan
        if: github.event_name == 'push'
        uses: aquasecurity/trivy-action@master
        with:
          image-ref: hospital-management:${{ github.sha }}
          format: 'sarif'
          output: 'trivy-results.sarif'

      - name: Upload Trivy results to GitHub Security
        if: github.event_name == 'push'
        uses: github/codeql-action/upload-sarif@v3
        with:
          sarif_file: 'trivy-results.sarif'

      - name: Package application
        if: github.event_name == 'push' && (github.ref == 'refs/heads/main' || github.ref == 'refs/heads/develop')
        run: mvn package -DskipTests -B

      - name: Upload artifact
        if: github.event_name == 'push' && (github.ref == 'refs/heads/main' || github.ref == 'refs/heads/develop')
        uses: actions/upload-artifact@v4
        with:
          name: hospital-management-jar
          path: target/*.jar
          retention-days: 30

  code-quality:
    name: Code Quality Checks
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: ${{ env.JAVA_VERSION }}
          cache: 'maven'

      - name: Run Checkstyle
        run: mvn checkstyle:check -B

      - name: Run SpotBugs
        run: mvn spotbugs:check -B

      - name: Run PMD
        run: mvn pmd:check -B

  dependency-check:
    name: Dependency Security Check
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: ${{ env.JAVA_VERSION }}
          cache: 'maven'

      - name: Run OWASP Dependency Check
        run: mvn org.owasp:dependency-check-maven:check -B

      - name: Upload dependency check report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: dependency-check-report
          path: target/dependency-check-report.html
```

```yaml
# .github/workflows/cd.yml
name: CD Pipeline

on:
  push:
    tags:
      - 'v*.*.*'

env:
  JAVA_VERSION: '21'
  DOCKER_REGISTRY: ghcr.io
  IMAGE_NAME: ${{ github.repository_owner }}/hospital-management

jobs:
  release:
    name: Create Release
    runs-on: ubuntu-latest
    permissions:
      contents: write
      packages: write

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: ${{ env.JAVA_VERSION }}
          cache: 'maven'

      - name: Extract version from tag
        id: version
        run: echo "VERSION=${GITHUB_REF#refs/tags/v}" >> $GITHUB_OUTPUT

      - name: Build application
        run: mvn clean package -DskipTests -B

      - name: Log in to Docker registry
        uses: docker/login-action@v3
        with:
          registry: ${{ env.DOCKER_REGISTRY }}
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}

      - name: Build and push Docker image
        uses: docker/build-push-action@v5
        with:
          context: .
          push: true
          tags: |
            ${{ env.DOCKER_REGISTRY }}/${{ env.IMAGE_NAME }}:${{ steps.version.outputs.VERSION }}
            ${{ env.DOCKER_REGISTRY }}/${{ env.IMAGE_NAME }}:latest

      - name: Create GitHub Release
        uses: softprops/action-gh-release@v1
        with:
          files: |
            target/*.jar
          body: |
            ## Release ${{ steps.version.outputs.VERSION }}

            Docker Image: `${{ env.DOCKER_REGISTRY }}/${{ env.IMAGE_NAME }}:${{ steps.version.outputs.VERSION }}`

            ### Deployment
            ```bash
            docker pull ${{ env.DOCKER_REGISTRY }}/${{ env.IMAGE_NAME }}:${{ steps.version.outputs.VERSION }}
            docker run -p 8080:8080 ${{ env.DOCKER_REGISTRY }}/${{ env.IMAGE_NAME }}:${{ steps.version.outputs.VERSION }}
            ```
          draft: false
          prerelease: false
        env:
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}

  deploy-staging:
    name: Deploy to Staging
    needs: release
    runs-on: ubuntu-latest
    environment:
      name: staging
      url: https://staging.hospital.example.com

    steps:
      - name: Deploy to staging server
        uses: appleboy/ssh-action@v1.0.0
        with:
          host: ${{ secrets.STAGING_HOST }}
          username: ${{ secrets.STAGING_USER }}
          key: ${{ secrets.STAGING_SSH_KEY }}
          script: |
            cd /opt/hospital-management
            docker-compose pull
            docker-compose up -d
            docker-compose ps

      - name: Run smoke tests
        run: |
          sleep 30  # Wait for application to start
          curl -f https://staging.hospital.example.com/actuator/health || exit 1
          curl -f https://staging.hospital.example.com/api/health || exit 1

  deploy-production:
    name: Deploy to Production
    needs: deploy-staging
    runs-on: ubuntu-latest
    environment:
      name: production
      url: https://hospital.example.com

    steps:
      - name: Deploy to production server
        uses: appleboy/ssh-action@v1.0.0
        with:
          host: ${{ secrets.PRODUCTION_HOST }}
          username: ${{ secrets.PRODUCTION_USER }}
          key: ${{ secrets.PRODUCTION_SSH_KEY }}
          script: |
            cd /opt/hospital-management
            docker-compose pull
            docker-compose up -d --no-deps --build app
            docker-compose ps

      - name: Run production smoke tests
        run: |
          sleep 30
          curl -f https://hospital.example.com/actuator/health || exit 1
          curl -f https://hospital.example.com/api/health || exit 1

      - name: Notify deployment success
        uses: 8398a7/action-slack@v3
        with:
          status: ${{ job.status }}
          text: 'Production deployment successful!'
          webhook_url: ${{ secrets.SLACK_WEBHOOK }}
        if: success()
```

## Acceptance Criteria

### 1. CI Pipeline Triggers

**GIVEN** a developer pushes code to main branch
**WHEN** the push is completed
**THEN** the CI pipeline should automatically trigger
**AND** execute build, test, and quality checks

### 2. Build Stage Success

**GIVEN** valid Java source code
**WHEN** the build stage executes
**THEN** it should compile successfully
**AND** produce a JAR artifact
**AND** complete in under 5 minutes

### 3. Test Execution

**GIVEN** the build stage passes
**WHEN** the test stage executes
**THEN** all unit tests should run
**AND** all integration tests should run
**AND** test results should be published
**AND** coverage report should be generated

### 4. Test Coverage Enforcement

**GIVEN** test execution completes
**WHEN** coverage is calculated
**THEN** overall coverage should be >= 70%
**AND** build should fail if coverage drops below threshold

### 5. Code Quality Gates

**GIVEN** the code quality stage executes
**WHEN** Checkstyle, PMD, and SpotBugs run
**THEN** no critical violations should be found
**AND** build should fail on critical issues
**AND** warnings should be reported but not fail build

### 6. SonarQube Analysis

**GIVEN** code is pushed to main branch
**WHEN** SonarQube analysis runs
**THEN** code quality metrics should be calculated
**AND** results should be published to SonarQube server
**AND** quality gate status should be reported

### 7. Dependency Security Scan

**GIVEN** the dependency check stage runs
**WHEN** OWASP Dependency Check executes
**THEN** all dependencies should be scanned for vulnerabilities
**AND** critical vulnerabilities should fail the build
**AND** report should be uploaded as artifact

### 8. Docker Image Build

**GIVEN** all previous stages pass
**WHEN** Docker image build stage runs
**THEN** Docker image should be created successfully
**AND** image should be tagged with commit SHA
**AND** image should be scanned for vulnerabilities

### 9. Container Security Scan

**GIVEN** Docker image is built
**WHEN** Trivy security scan runs
**THEN** image should be scanned for OS and library vulnerabilities
**AND** critical vulnerabilities should be reported
**AND** SARIF results should be uploaded to GitHub Security

### 10. Artifact Publishing

**GIVEN** build succeeds on main or develop branch
**WHEN** artifact publishing stage runs
**THEN** JAR file should be uploaded as GitHub artifact
**AND** artifact should be retained for 30 days
**AND** artifact should be downloadable by authorized users

### 11. Pull Request Checks

**GIVEN** a pull request is opened
**WHEN** CI pipeline runs
**THEN** all checks should complete before merge is allowed
**AND** PR should show pass/fail status for each check
**AND** coverage comparison with base branch should be shown

### 12. CD Pipeline Trigger

**GIVEN** a version tag is pushed (e.g., v1.0.0)
**WHEN** CD pipeline triggers
**THEN** release build should be created
**AND** Docker image should be pushed to registry
**AND** GitHub release should be created with artifacts

### 13. Staging Deployment

**GIVEN** release is created
**WHEN** staging deployment runs
**THEN** application should be deployed to staging environment
**AND** smoke tests should pass
**AND** staging URL should be accessible

### 14. Production Deployment Approval

**GIVEN** staging deployment succeeds
**WHEN** production deployment is requested
**THEN** manual approval should be required
**AND** only authorized users can approve
**AND** deployment should proceed after approval

### 15. Deployment Rollback

**GIVEN** production deployment fails
**WHEN** rollback is triggered
**THEN** previous Docker image should be restored
**AND** application should return to working state
**AND** team should be notified

## Technical Implementation

### Maven POM Updates

```xml
<!-- pom.xml additions -->
<build>
    <plugins>
        <!-- Jacoco for code coverage -->
        <plugin>
            <groupId>org.jacoco</groupId>
            <artifactId>jacoco-maven-plugin</artifactId>
            <version>0.8.11</version>
            <executions>
                <execution>
                    <goals>
                        <goal>prepare-agent</goal>
                    </goals>
                </execution>
                <execution>
                    <id>report</id>
                    <phase>test</phase>
                    <goals>
                        <goal>report</goal>
                    </goals>
                </execution>
                <execution>
                    <id>jacoco-check</id>
                    <goals>
                        <goal>check</goal>
                    </goals>
                    <configuration>
                        <rules>
                            <rule>
                                <element>PACKAGE</element>
                                <limits>
                                    <limit>
                                        <counter>LINE</counter>
                                        <value>COVEREDRATIO</value>
                                        <minimum>0.70</minimum>
                                    </limit>
                                </limits>
                            </rule>
                        </rules>
                    </configuration>
                </execution>
            </executions>
        </plugin>

        <!-- Checkstyle -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-checkstyle-plugin</artifactId>
            <version>3.3.1</version>
            <configuration>
                <configLocation>checkstyle.xml</configLocation>
                <consoleOutput>true</consoleOutput>
                <failsOnError>true</failsOnError>
            </configuration>
        </plugin>

        <!-- SpotBugs -->
        <plugin>
            <groupId>com.github.spotbugs</groupId>
            <artifactId>spotbugs-maven-plugin</artifactId>
            <version>4.8.3.0</version>
            <configuration>
                <effort>Max</effort>
                <threshold>Low</threshold>
            </configuration>
        </plugin>

        <!-- PMD -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-pmd-plugin</artifactId>
            <version>3.21.2</version>
            <configuration>
                <rulesets>
                    <ruleset>/category/java/bestpractices.xml</ruleset>
                    <ruleset>/category/java/errorprone.xml</ruleset>
                </rulesets>
            </configuration>
        </plugin>

        <!-- OWASP Dependency Check -->
        <plugin>
            <groupId>org.owasp</groupId>
            <artifactId>dependency-check-maven</artifactId>
            <version>9.0.9</version>
            <configuration>
                <failBuildOnCVSS>7</failBuildOnCVSS>
            </configuration>
        </plugin>

        <!-- SonarQube -->
        <plugin>
            <groupId>org.sonarsource.scanner.maven</groupId>
            <artifactId>sonar-maven-plugin</artifactId>
            <version>3.10.0.2594</version>
        </plugin>
    </plugins>
</build>
```

### GitHub Secrets Configuration

```bash
# Required secrets (configure in GitHub repository settings)
SONAR_TOKEN                 # SonarQube authentication token
SONAR_HOST_URL             # SonarQube server URL
STAGING_HOST               # Staging server hostname
STAGING_USER               # SSH username for staging
STAGING_SSH_KEY            # SSH private key for staging
PRODUCTION_HOST            # Production server hostname
PRODUCTION_USER            # SSH username for production
PRODUCTION_SSH_KEY         # SSH private key for production
SLACK_WEBHOOK              # Slack notification webhook URL
```

## Business Rules to Preserve

1. **No Untested Code in Main:** Code cannot be merged to main without passing all tests
2. **Coverage Threshold:** Minimum 70% code coverage must be maintained
3. **Security First:** No critical vulnerabilities allowed in dependencies or container images
4. **Code Quality:** No critical Checkstyle, PMD, or SpotBugs violations
5. **Manual Production Approval:** Production deployments require manual approval
6. **Immutable Artifacts:** Once built, artifacts are immutable (no rebuilding same version)
7. **Audit Trail:** All deployments must be logged and traceable

## Testing Requirements

### Pipeline Testing

```bash
# Test CI pipeline locally with act (GitHub Actions runner)
brew install act  # macOS
act -j build      # Run build job locally

# Test pipeline on feature branch
git checkout -b test/ci-pipeline
git push origin test/ci-pipeline
# Verify pipeline runs in GitHub Actions UI

# Test coverage enforcement
# Temporarily reduce coverage below 70% and verify build fails
```

### Integration Testing

```yaml
# Test staging deployment (manual verification)
1. Push tag: git tag v0.1.0-rc1 && git push origin v0.1.0-rc1
2. Verify release is created in GitHub
3. Verify Docker image is pushed to registry
4. Verify staging deployment succeeds
5. Access staging URL and perform smoke tests
6. Check logs for errors
```

### Rollback Testing

```bash
# Test production rollback procedure
1. Deploy version v1.0.0 to production
2. Deploy version v1.1.0 with intentional failure
3. Trigger rollback to v1.0.0
4. Verify application is running v1.0.0
5. Verify no data loss occurred
```

## Rollback Plan

1. **Pipeline Configuration Rollback:**
   - Revert changes to `.github/workflows/*.yml`
   - Push revert commit to trigger new build with old configuration

2. **Deployment Rollback:**
   - Use Docker Compose to revert to previous image tag
   ```bash
   docker-compose down
   docker-compose pull  # Pull previous version
   docker-compose up -d
   ```

3. **Emergency Pipeline Disable:**
   - Disable GitHub Actions in repository settings
   - Resume manual build and deployment process
   - Fix issues offline
   - Re-enable when ready

## Definition of Done

- [ ] CI pipeline YAML created (`.github/workflows/ci.yml`)
- [ ] CD pipeline YAML created (`.github/workflows/cd.yml`)
- [ ] Maven POM updated with quality plugins
- [ ] Checkstyle configuration file created
- [ ] All required GitHub secrets configured
- [ ] Pipeline successfully runs on test branch
- [ ] Build stage passes
- [ ] Test stage passes with >70% coverage
- [ ] Code quality checks pass
- [ ] Dependency security scan passes
- [ ] Docker image builds successfully
- [ ] Container security scan passes
- [ ] Artifacts are published correctly
- [ ] PR checks block merge on failure
- [ ] Staging deployment works end-to-end
- [ ] Production deployment requires approval
- [ ] Rollback procedure tested and documented
- [ ] Team trained on CI/CD usage
- [ ] Documentation updated in README.md

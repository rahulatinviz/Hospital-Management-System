# HMS-OPS-002: Kubernetes Deployment Manifests

## Story Information

- **Story ID**: HMS-OPS-002
- **Title**: Create Production-Ready Kubernetes Deployment Manifests
- **Priority**: HIGH
- **Estimated Effort**: 6 hours
- **Phase**: Phase 10 - DevOps & Deployment
- **Prerequisites**: HMS-OPS-001 (Docker Multi-Stage Build) COMPLETE

---

## Description

**As a** Platform Engineer
**I want** to create production-ready Kubernetes deployment manifests
**So that** the Hospital Management System can be deployed to Kubernetes with high availability, auto-scaling, and zero-downtime updates

**Business Value**: Enables cloud-native deployment, automatic scaling (2-10 replicas based on load), zero-downtime deployments, and 99.9% uptime SLA.

---

## Current State

### Current Deployment
- Docker containers running on single host (docker-compose)
- No orchestration or auto-scaling
- Manual scaling requires editing docker-compose.yml
- No self-healing (crashed containers stay down)
- No load balancing across multiple instances
- Difficult to manage configuration across environments

### Problems
- Single point of failure
- Cannot handle traffic spikes
- Manual intervention required for scaling
- No automated health monitoring
- Downtime during updates
- No resource isolation between services

---

## Target State

### Kubernetes Production Architecture

```
┌────────────────────────────────────────────────────────────┐
│                    KUBERNETES CLUSTER                      │
├────────────────────────────────────────────────────────────┤
│                                                            │
│  ┌──────────────────────────────────────────────────────┐ │
│  │  INGRESS CONTROLLER (NGINX)                          │ │
│  │  - External load balancer                            │ │
│  │  - TLS termination                                   │ │
│  │  - Path-based routing                                │ │
│  └────────────────┬─────────────────────────────────────┘ │
│                   ↓                                        │
│  ┌──────────────────────────────────────────────────────┐ │
│  │  SERVICE: hospital-management-service                │ │
│  │  - Type: ClusterIP                                   │ │
│  │  - Port: 8080                                        │ │
│  └────────────────┬─────────────────────────────────────┘ │
│                   ↓                                        │
│  ┌────────────┬────────────┬────────────┬───────────────┐ │
│  │  POD 1     │  POD 2     │  POD 3     │  POD 4-10     │ │
│  │  (Running) │  (Running) │  (Running) │  (Auto-scale) │ │
│  │  - App     │  - App     │  - App     │  - HPA        │ │
│  │  - Health  │  - Health  │  - Health  │  - CPU-based  │ │
│  │  Checks    │  Checks    │  Checks    │               │ │
│  └────────────┴────────────┴────────────┴───────────────┘ │
│                                                            │
│  ┌──────────────────────────────────────────────────────┐ │
│  │  MYSQL STATEFULSET                                   │ │
│  │  - PersistentVolumeClaim: 10Gi                       │ │
│  │  - Data persistence across restarts                  │ │
│  └──────────────────────────────────────────────────────┘ │
│                                                            │
│  ┌──────────────────────────────────────────────────────┐ │
│  │  CONFIGMAP & SECRETS                                 │ │
│  │  - Non-sensitive config in ConfigMap                 │ │
│  │  - Sensitive data in Secret (base64)                 │ │
│  └──────────────────────────────────────────────────────┘ │
│                                                            │
└────────────────────────────────────────────────────────────┘
```

---

## Acceptance Criteria

### AC1: Namespace Created
**Given** Kubernetes manifests are applied
**When** I run `kubectl get namespaces`
**Then** the namespace `hospital-management-system` should exist
**And** all resources should be deployed in this namespace

### AC2: Deployment Creates Multiple Pods
**Given** the Deployment manifest is applied
**When** I run `kubectl get pods -n hospital-management-system`
**Then** exactly 3 pods should be running
**And** all pods should have status "Running"
**And** all pods should show "1/1" ready status

### AC3: Service Endpoints Accessible
**Given** the Service is created
**When** I run `kubectl get svc -n hospital-management-system`
**Then** the service should have a ClusterIP assigned
**And** the service should route to pod endpoints on port 8080
**And** I can curl the service from within the cluster

### AC4: Ingress Routes External Traffic
**Given** the Ingress is configured
**When** I access https://hospital.example.com
**Then** traffic should be routed to the application pods
**And** TLS certificate should be valid
**And** HTTP requests should redirect to HTTPS

### AC5: ConfigMap Mounted as Environment Variables
**Given** ConfigMap contains application configuration
**When** pods start
**Then** environment variables should be injected from ConfigMap
**And** application should use these values
**And** I can verify values with `kubectl exec -it <pod> -- env`

### AC6: Secrets Mounted Securely
**Given** Secret contains database credentials
**When** pods start
**Then** secrets should NOT be visible as environment variables
**And** secrets should be mounted as files in /etc/secrets/
**And** file permissions should be 0400 (read-only for owner)

### AC7: Persistent Volume Bound for MySQL
**Given** PersistentVolumeClaim is created for MySQL
**When** I check PVC status
**Then** PVC should be in "Bound" state
**And** 10Gi of storage should be allocated
**And** data should persist across MySQL pod restarts

### AC8: HorizontalPodAutoscaler Scales Pods
**Given** HPA is configured with CPU threshold of 70%
**When** CPU usage exceeds 70% (simulated with load test)
**Then** HPA should scale pods from 3 to more replicas
**And** scaling should happen within 30 seconds
**And** when load decreases, pods should scale down to 2 (minReplicas)

### AC9: Rolling Update Without Downtime
**Given** 3 pods are running with version v1
**When** I update the deployment to version v2
**Then** rolling update should start (maxSurge: 1, maxUnavailable: 0)
**And** zero failed requests during update (tested with continuous load)
**And** all pods should eventually run version v2
**And** rollback should work if update fails

### AC10: Resource Limits Enforced
**Given** pods have resource requests (500m CPU, 1Gi memory)
**When** I describe the pods
**Then** resource requests should match specification
**And** resource limits should be 2 CPUs, 2Gi memory
**And** pods should not exceed these limits

### AC11: Liveness Probe Restarts Unhealthy Pods
**Given** a pod becomes unhealthy (health endpoint returns 500)
**When** liveness probe fails 3 consecutive times
**Then** Kubernetes should restart the pod
**And** pod should recover to healthy state
**And** restart count should increment

### AC12: Readiness Probe Prevents Traffic to Unready Pods
**Given** a pod is starting up
**When** readiness probe has not passed yet
**Then** pod should not receive traffic from service
**And** once readiness probe passes, pod should start receiving traffic

### AC13: Pod Disruption Budget Prevents All Pods Terminating
**Given** PodDisruptionBudget with minAvailable: 1
**When** I attempt to drain a node with all 3 pods
**Then** at least 1 pod should remain running
**And** drain operation should wait for pods to reschedule

### AC14: Network Policy Restricts Traffic
**Given** NetworkPolicy is applied
**When** I attempt to connect to pods from unauthorized namespace
**Then** connection should be blocked
**And** only traffic from ingress-nginx namespace should be allowed

### AC15: Helm Chart Alternative Works
**Given** Helm chart is created with values.yaml
**When** I run `helm install hospital-mgmt ./helm-chart`
**Then** all resources should be created successfully
**And** I can customize values (replicas, image tag) via values.yaml
**And** `helm upgrade` should perform rolling updates

---

## Technical Implementation

### Step 1: Create Namespace

**File**: `k8s/00-namespace.yaml`

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: hospital-management-system
  labels:
    name: hospital-management-system
    environment: production
```

### Step 2: Create ConfigMap

**File**: `k8s/01-configmap.yaml`

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: hospital-management-config
  namespace: hospital-management-system
data:
  # Application Configuration
  SERVER_PORT: "8080"
  SPRING_PROFILES_ACTIVE: "production"
  
  # Database Configuration (non-sensitive)
  SPRING_DATASOURCE_URL: "jdbc:mysql://hospital-mysql-service:3306/hospital_db?useSSL=false&serverTimezone=UTC"
  SPRING_JPA_HIBERNATE_DDL_AUTO: "validate"
  SPRING_JPA_SHOW_SQL: "false"
  SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT: "org.hibernate.dialect.MySQL8Dialect"
  
  # Redis Configuration
  SPRING_REDIS_HOST: "hospital-redis-service"
  SPRING_REDIS_PORT: "6379"
  
  # Actuator Configuration
  MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE: "health,info,metrics,prometheus"
  MANAGEMENT_ENDPOINT_HEALTH_SHOW_DETAILS: "always"
  
  # Logging Configuration
  LOGGING_LEVEL_ROOT: "INFO"
  LOGGING_LEVEL_COM_HOSPITAL: "INFO"
  LOGGING_PATTERN_CONSOLE: "%d{yyyy-MM-dd HH:mm:ss} - %msg%n"
```

### Step 3: Create Secret

**File**: `k8s/02-secret.yaml`

```yaml
apiVersion: v1
kind: Secret
metadata:
  name: hospital-management-secret
  namespace: hospital-management-system
type: Opaque
stringData:
  # Database Credentials
  SPRING_DATASOURCE_USERNAME: "root"
  SPRING_DATASOURCE_PASSWORD: "SecurePassword123!"
  
  # JWT Secret Key (256-bit)
  JWT_SECRET_KEY: "your-256-bit-secret-key-change-this-in-production"
  
  # Redis Password (if enabled)
  SPRING_REDIS_PASSWORD: ""
```

**Note**: In production, create secrets using:
```bash
kubectl create secret generic hospital-management-secret \
  --from-literal=SPRING_DATASOURCE_USERNAME=root \
  --from-literal=SPRING_DATASOURCE_PASSWORD='SecurePassword123!' \
  --from-literal=JWT_SECRET_KEY='your-256-bit-secret' \
  -n hospital-management-system
```

### Step 4: Create Deployment

**File**: `k8s/03-deployment.yaml`

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: hospital-management-app
  namespace: hospital-management-system
  labels:
    app: hospital-management
    tier: backend
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0  # Zero-downtime deployments
  selector:
    matchLabels:
      app: hospital-management
      tier: backend
  template:
    metadata:
      labels:
        app: hospital-management
        tier: backend
      annotations:
        prometheus.io/scrape: "true"
        prometheus.io/port: "8080"
        prometheus.io/path: "/actuator/prometheus"
    spec:
      # Security Context
      securityContext:
        runAsNonRoot: true
        runAsUser: 1001
        fsGroup: 1001
      
      containers:
      - name: hospital-management
        image: ghcr.io/your-org/hospital-management-system:latest
        imagePullPolicy: Always
        
        ports:
        - name: http
          containerPort: 8080
          protocol: TCP
        
        # Environment Variables from ConfigMap
        envFrom:
        - configMapRef:
            name: hospital-management-config
        - secretRef:
            name: hospital-management-secret
        
        # Resource Requests and Limits
        resources:
          requests:
            cpu: 500m
            memory: 1Gi
          limits:
            cpu: 2000m
            memory: 2Gi
        
        # Liveness Probe (restarts container if unhealthy)
        livenessProbe:
          httpGet:
            path: /actuator/health/liveness
            port: 8080
          initialDelaySeconds: 60
          periodSeconds: 10
          timeoutSeconds: 5
          failureThreshold: 3
        
        # Readiness Probe (removes from service if not ready)
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 5
          timeoutSeconds: 3
          failureThreshold: 3
        
        # Startup Probe (allows slow startup without killing pod)
        startupProbe:
          httpGet:
            path: /actuator/health
            port: 8080
          initialDelaySeconds: 10
          periodSeconds: 5
          timeoutSeconds: 3
          failureThreshold: 30  # 30 * 5s = 150s max startup time
        
        # Security Context
        securityContext:
          allowPrivilegeEscalation: false
          readOnlyRootFilesystem: false
          capabilities:
            drop:
            - ALL
      
      # Graceful Shutdown
      terminationGracePeriodSeconds: 30
```

### Step 5: Create Service

**File**: `k8s/04-service.yaml`

```yaml
apiVersion: v1
kind: Service
metadata:
  name: hospital-management-service
  namespace: hospital-management-system
  labels:
    app: hospital-management
spec:
  type: ClusterIP
  selector:
    app: hospital-management
    tier: backend
  ports:
  - name: http
    port: 8080
    targetPort: 8080
    protocol: TCP
  sessionAffinity: None
```

### Step 6: Create Ingress

**File**: `k8s/05-ingress.yaml`

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: hospital-management-ingress
  namespace: hospital-management-system
  annotations:
    # NGINX Ingress Controller Annotations
    nginx.ingress.kubernetes.io/rewrite-target: /
    nginx.ingress.kubernetes.io/ssl-redirect: "true"
    nginx.ingress.kubernetes.io/force-ssl-redirect: "true"
    
    # Rate Limiting
    nginx.ingress.kubernetes.io/limit-rps: "100"
    
    # Timeouts
    nginx.ingress.kubernetes.io/proxy-connect-timeout: "30"
    nginx.ingress.kubernetes.io/proxy-send-timeout: "30"
    nginx.ingress.kubernetes.io/proxy-read-timeout: "30"
    
    # Body Size
    nginx.ingress.kubernetes.io/proxy-body-size: "50m"
    
    # cert-manager for automatic TLS
    cert-manager.io/cluster-issuer: "letsencrypt-prod"
spec:
  ingressClassName: nginx
  tls:
  - hosts:
    - hospital.example.com
    secretName: hospital-management-tls
  rules:
  - host: hospital.example.com
    http:
      paths:
      - path: /
        pathType: Prefix
        backend:
          service:
            name: hospital-management-service
            port:
              number: 8080
```

### Step 7: Create HorizontalPodAutoscaler

**File**: `k8s/06-hpa.yaml`

```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: hospital-management-hpa
  namespace: hospital-management-system
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: hospital-management-app
  minReplicas: 2
  maxReplicas: 10
  metrics:
  - type: Resource
    resource:
      name: cpu
      target:
        type: Utilization
        averageUtilization: 70
  - type: Resource
    resource:
      name: memory
      target:
        type: Utilization
        averageUtilization: 80
  behavior:
    scaleUp:
      stabilizationWindowSeconds: 60
      policies:
      - type: Percent
        value: 100
        periodSeconds: 60
    scaleDown:
      stabilizationWindowSeconds: 300
      policies:
      - type: Percent
        value: 50
        periodSeconds: 60
```

### Step 8: Create PodDisruptionBudget

**File**: `k8s/07-pdb.yaml`

```yaml
apiVersion: policy/v1
kind: PodDisruptionBudget
metadata:
  name: hospital-management-pdb
  namespace: hospital-management-system
spec:
  minAvailable: 1
  selector:
    matchLabels:
      app: hospital-management
      tier: backend
```

### Step 9: Create MySQL StatefulSet

**File**: `k8s/08-mysql-statefulset.yaml`

```yaml
apiVersion: v1
kind: Service
metadata:
  name: hospital-mysql-service
  namespace: hospital-management-system
spec:
  ports:
  - port: 3306
  clusterIP: None
  selector:
    app: mysql
---
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: hospital-mysql
  namespace: hospital-management-system
spec:
  serviceName: hospital-mysql-service
  replicas: 1
  selector:
    matchLabels:
      app: mysql
  template:
    metadata:
      labels:
        app: mysql
    spec:
      containers:
      - name: mysql
        image: mysql:8.0
        ports:
        - containerPort: 3306
          name: mysql
        env:
        - name: MYSQL_ROOT_PASSWORD
          valueFrom:
            secretKeyRef:
              name: hospital-management-secret
              key: SPRING_DATASOURCE_PASSWORD
        - name: MYSQL_DATABASE
          value: "hospital_db"
        volumeMounts:
        - name: mysql-persistent-storage
          mountPath: /var/lib/mysql
        resources:
          requests:
            cpu: 500m
            memory: 1Gi
          limits:
            cpu: 1000m
            memory: 2Gi
        livenessProbe:
          exec:
            command:
            - mysqladmin
            - ping
            - -h
            - localhost
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          exec:
            command:
            - mysqladmin
            - ping
            - -h
            - localhost
          initialDelaySeconds: 10
          periodSeconds: 5
  volumeClaimTemplates:
  - metadata:
      name: mysql-persistent-storage
    spec:
      accessModes: ["ReadWriteOnce"]
      resources:
        requests:
          storage: 10Gi
```

### Step 10: Create NetworkPolicy

**File**: `k8s/09-network-policy.yaml`

```yaml
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: hospital-management-network-policy
  namespace: hospital-management-system
spec:
  podSelector:
    matchLabels:
      app: hospital-management
  policyTypes:
  - Ingress
  - Egress
  ingress:
  # Allow traffic from ingress controller
  - from:
    - namespaceSelector:
        matchLabels:
          name: ingress-nginx
    ports:
    - protocol: TCP
      port: 8080
  egress:
  # Allow DNS
  - to:
    - namespaceSelector:
        matchLabels:
          name: kube-system
    ports:
    - protocol: UDP
      port: 53
  # Allow MySQL
  - to:
    - podSelector:
        matchLabels:
          app: mysql
    ports:
    - protocol: TCP
      port: 3306
  # Allow Redis
  - to:
    - podSelector:
        matchLabels:
          app: redis
    ports:
    - protocol: TCP
      port: 6379
  # Allow external HTTPS
  - to:
    - namespaceSelector: {}
    ports:
    - protocol: TCP
      port: 443
```

### Step 11: Create Helm Chart

**File**: `helm-chart/Chart.yaml`

```yaml
apiVersion: v2
name: hospital-management-system
description: A Helm chart for Hospital Management System
type: application
version: 1.0.0
appVersion: "1.0.0"
keywords:
  - hospital
  - healthcare
  - management
maintainers:
  - name: DevOps Team
    email: devops@example.com
```

**File**: `helm-chart/values.yaml`

```yaml
# Default values for hospital-management-system

replicaCount: 3

image:
  repository: ghcr.io/your-org/hospital-management-system
  pullPolicy: Always
  tag: "latest"

service:
  type: ClusterIP
  port: 8080

ingress:
  enabled: true
  className: nginx
  annotations:
    cert-manager.io/cluster-issuer: letsencrypt-prod
  hosts:
    - host: hospital.example.com
      paths:
        - path: /
          pathType: Prefix
  tls:
    - secretName: hospital-management-tls
      hosts:
        - hospital.example.com

resources:
  requests:
    cpu: 500m
    memory: 1Gi
  limits:
    cpu: 2000m
    memory: 2Gi

autoscaling:
  enabled: true
  minReplicas: 2
  maxReplicas: 10
  targetCPUUtilizationPercentage: 70
  targetMemoryUtilizationPercentage: 80

mysql:
  enabled: true
  persistence:
    enabled: true
    size: 10Gi
  auth:
    rootPassword: "SecurePassword123!"
    database: "hospital_db"

redis:
  enabled: true

config:
  springProfilesActive: production
  logLevel: INFO
```

**File**: `helm-chart/templates/deployment.yaml`

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: {{ include "hospital-management.fullname" . }}
  labels:
    {{- include "hospital-management.labels" . | nindent 4 }}
spec:
  replicas: {{ .Values.replicaCount }}
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0
  selector:
    matchLabels:
      {{- include "hospital-management.selectorLabels" . | nindent 6 }}
  template:
    metadata:
      labels:
        {{- include "hospital-management.selectorLabels" . | nindent 8 }}
    spec:
      containers:
      - name: {{ .Chart.Name }}
        image: "{{ .Values.image.repository }}:{{ .Values.image.tag | default .Chart.AppVersion }}"
        imagePullPolicy: {{ .Values.image.pullPolicy }}
        ports:
        - name: http
          containerPort: 8080
        envFrom:
        - configMapRef:
            name: {{ include "hospital-management.fullname" . }}-config
        - secretRef:
            name: {{ include "hospital-management.fullname" . }}-secret
        resources:
          {{- toYaml .Values.resources | nindent 12 }}
        livenessProbe:
          httpGet:
            path: /actuator/health/liveness
            port: 8080
          initialDelaySeconds: 60
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 5
```

---

## Testing Requirements

### Deployment Tests

```bash
# Test 1: Apply all manifests
kubectl apply -f k8s/

# Test 2: Verify namespace
kubectl get namespace hospital-management-system

# Test 3: Verify pods
kubectl get pods -n hospital-management-system
# Expected: 3 pods running

# Test 4: Verify service
kubectl get svc -n hospital-management-system

# Test 5: Verify ingress
kubectl get ingress -n hospital-management-system

# Test 6: Test service connectivity (from within cluster)
kubectl run test-pod --rm -it --image=curlimages/curl -n hospital-management-system -- \
  curl http://hospital-management-service:8080/actuator/health

# Test 7: Verify HPA
kubectl get hpa -n hospital-management-system
# Expected: 3/3 current/desired replicas

# Test 8: Test auto-scaling (generate load)
kubectl run load-generator --rm -it --image=busybox -n hospital-management-system -- \
  /bin/sh -c "while true; do wget -q -O- http://hospital-management-service:8080; done"

# Wait 2 minutes and check HPA again
kubectl get hpa -n hospital-management-system
# Expected: Should scale up to 4-5 replicas

# Test 9: Test rolling update
kubectl set image deployment/hospital-management-app \
  hospital-management=ghcr.io/your-org/hospital-management-system:v2 \
  -n hospital-management-system

# Watch rollout
kubectl rollout status deployment/hospital-management-app -n hospital-management-system

# Test 10: Test rollback
kubectl rollout undo deployment/hospital-management-app -n hospital-management-system
```

### Helm Tests

```bash
# Test 1: Lint Helm chart
helm lint ./helm-chart

# Test 2: Dry-run install
helm install hospital-mgmt ./helm-chart --dry-run --debug

# Test 3: Install chart
helm install hospital-mgmt ./helm-chart -n hospital-management-system --create-namespace

# Test 4: Verify installation
helm list -n hospital-management-system

# Test 5: Upgrade chart
helm upgrade hospital-mgmt ./helm-chart -n hospital-management-system \
  --set replicaCount=5

# Test 6: Rollback
helm rollback hospital-mgmt 1 -n hospital-management-system

# Test 7: Uninstall
helm uninstall hospital-mgmt -n hospital-management-system
```

---

## Rollback Plan

### Immediate Rollback

```bash
# Rollback deployment to previous version
kubectl rollout undo deployment/hospital-management-app -n hospital-management-system

# Verify rollback
kubectl rollout status deployment/hospital-management-app -n hospital-management-system
```

### Complete Rollback

```bash
# Delete all resources
kubectl delete namespace hospital-management-system

# Revert to Docker Compose
docker-compose up -d
```

---

## Definition of Done

### Code Quality
- [ ] All K8s manifests created (namespace, deployment, service, ingress, etc.)
- [ ] Helm chart created with templates and values
- [ ] ConfigMap separates non-sensitive config
- [ ] Secrets used for sensitive data
- [ ] NetworkPolicy restricts traffic

### Testing
- [ ] Namespace created successfully
- [ ] 3 pods running and healthy
- [ ] Service routes traffic to pods
- [ ] Ingress accessible externally
- [ ] HPA scales pods (2-10 replicas)
- [ ] Rolling update works without downtime
- [ ] Rollback works correctly
- [ ] PDB prevents all pods terminating

### Performance
- [ ] Pods start in < 60 seconds
- [ ] Health checks pass within 30 seconds
- [ ] HPA scales up in < 30 seconds
- [ ] Zero downtime during updates
- [ ] Resource limits enforced

### Security
- [ ] Non-root security context
- [ ] Secrets not in environment variables
- [ ] NetworkPolicy restricts traffic
- [ ] TLS enabled on ingress
- [ ] Image pulled from secure registry

### Documentation
- [ ] K8s manifests documented
- [ ] Helm chart README created
- [ ] Deployment guide written
- [ ] Troubleshooting guide created
- [ ] Rollback procedures documented

### Deployment
- [ ] kubectl apply works
- [ ] Helm install works
- [ ] All resources healthy
- [ ] External access works via ingress
- [ ] MySQL data persists

### Monitoring
- [ ] Prometheus scrapes metrics
- [ ] Grafana dashboards show metrics
- [ ] Health checks visible in K8s
- [ ] Logs accessible via kubectl

### Acceptance
- [ ] Platform team approves
- [ ] Security team approves
- [ ] All acceptance criteria pass

---

## Dependencies

### Required
- HMS-OPS-001: Docker Multi-Stage Build (COMPLETE)
- Kubernetes cluster 1.28+
- kubectl CLI
- Helm 3.x
- NGINX Ingress Controller
- cert-manager (for TLS)

### Blocks
- Production deployment
- Auto-scaling in production

---

## Business Value

### Quantified Benefits
1. **High Availability**: 99.9% uptime (vs 95% single server)
2. **Auto-Scaling**: Handles 10x traffic spikes automatically
3. **Zero Downtime**: Deployments with zero failed requests
4. **Resource Efficiency**: 50% cost savings through auto-scaling down
5. **Faster Deployments**: 5-minute deployments (vs 30 minutes manual)

### Strategic Benefits
- Cloud-agnostic (works on any K8s cluster)
- Production-ready infrastructure
- Self-healing capabilities
- Easy scaling for growth
- Industry-standard deployment

---

## References

- [Kubernetes Documentation](https://kubernetes.io/docs/)
- [Helm Documentation](https://helm.sh/docs/)
- [NGINX Ingress Controller](https://kubernetes.github.io/ingress-nginx/)
- [cert-manager](https://cert-manager.io/docs/)

---

**Story Status**: READY FOR IMPLEMENTATION
**Last Updated**: 2025-10-13
**Estimated Completion**: 6 hours

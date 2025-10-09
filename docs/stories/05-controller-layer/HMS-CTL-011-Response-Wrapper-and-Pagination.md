# HMS-CTL-011: Response Wrapper and Pagination

## Story Information
- **Story ID:** HMS-CTL-011
- **Title:** Response Wrapper and Pagination
- **Module:** API Standards
- **Phase:** 5 (Controller Layer)
- **Priority:** High
- **Estimated Effort:** 3-4 hours
- **Dependencies:** Phase 4 (Service Layer)

## Description
Implement RESTful controller for API Standards with proper HTTP methods, status codes, validation, error handling, and API documentation.

## REST API Endpoints
- GET /api/v1/resource - List all
- GET /api/v1/resource/{id} - Get by ID
- POST /api/v1/resource - Create new
- PUT /api/v1/resource/{id} - Update existing
- DELETE /api/v1/resource/{id} - Delete (soft)
- GET /api/v1/resource/search - Search with filters

## Controller Implementation
```java
@RestController
@RequestMapping("/api/v1/resource")
@RequiredArgsConstructor
@Validated
@Tag(name = "Resource API", description = "API Standards endpoints")
public class ResourceController {

    private final ResourceService service;

    @GetMapping
    @Operation(summary = "List all resources")
    public ResponseEntity<Page<ResourceDTO>> listAll(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        Page<ResourceDTO> result = service.findAll(pageable);
        return ResponseEntity.ok(result);
    }

    @PostMapping
    @Operation(summary = "Create resource")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ResourceDTO> create(
            @Valid @RequestBody CreateResourceRequest request,
            @AuthenticationPrincipal UserDetails user) {
        ResourceDTO created = service.create(request, user.getUsername());
        return ResponseEntity
            .created(URI.create("/api/v1/resource/" + created.getId()))
            .body(created);
    }
}
```

## Acceptance Criteria
1. RESTful URL design
2. Proper HTTP methods and status codes
3. Request/Response DTOs
4. @Valid for input validation
5. Pagination for list endpoints
6. Security with @PreAuthorize
7. OpenAPI documentation
8. Exception handling
9. HATEOAS links (optional)
10. API versioning in URL

## Testing
```java
@WebMvcTest(ResourceController.class)
@Import(SecurityConfig.class)
class ResourceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ResourceService service;

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_WithValidData_ShouldReturn201() throws Exception {
        mockMvc.perform(post("/api/v1/resource")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").exists());
    }
}
```

## Definition of Done
- [ ] Controller class created with REST endpoints
- [ ] All CRUD operations implemented
- [ ] Input validation with @Valid
- [ ] Proper HTTP status codes
- [ ] OpenAPI annotations added
- [ ] Security annotations configured
- [ ] Exception handling tested
- [ ] Unit tests passing (80%+ coverage)
- [ ] Integration tests passing
- [ ] API documentation generated
- [ ] Postman collection created
- [ ] Code review approved

package com.kyc.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.authenticity.TemplateRegistry;
import com.kyc.authenticity.TemplateRegistry.SpecimenFile;
import com.kyc.config.KycProperties;
import com.kyc.dto.admin.StaffReadResponses.AmlFloor;
import com.kyc.dto.admin.StaffReadResponses.AuthenticationFloor;
import com.kyc.dto.admin.StaffReadResponses.AuthenticationItem;
import com.kyc.dto.admin.StaffReadResponses.AuthenticationList;
import com.kyc.dto.admin.StaffReadResponses.Balance;
import com.kyc.dto.admin.StaffReadResponses.Billing;
import com.kyc.dto.admin.StaffReadResponses.Bound;
import com.kyc.dto.admin.StaffReadResponses.Consumption;
import com.kyc.dto.admin.StaffReadResponses.Counts;
import com.kyc.dto.admin.StaffReadResponses.DocumentDetail;
import com.kyc.dto.admin.StaffReadResponses.DocumentFieldItem;
import com.kyc.dto.admin.StaffReadResponses.DocumentItem;
import com.kyc.dto.admin.StaffReadResponses.DocumentList;
import com.kyc.dto.admin.StaffReadResponses.DocumentRuleItem;
import com.kyc.dto.admin.StaffReadResponses.DocumentVersionItem;
import com.kyc.dto.admin.StaffReadResponses.EnrollmentItem;
import com.kyc.dto.admin.StaffReadResponses.EnrollmentList;
import com.kyc.dto.admin.StaffReadResponses.Floors;
import com.kyc.dto.admin.StaffReadResponses.Home;
import com.kyc.dto.admin.StaffReadResponses.HitItem;
import com.kyc.dto.admin.StaffReadResponses.LiveToday;
import com.kyc.dto.admin.StaffReadResponses.IdentityFloor;
import com.kyc.dto.admin.StaffReadResponses.IntBound;
import com.kyc.dto.admin.StaffReadResponses.IntegrationItem;
import com.kyc.dto.admin.StaffReadResponses.IntegrationList;
import com.kyc.dto.admin.StaffReadResponses.LedgerItem;
import com.kyc.dto.admin.StaffReadResponses.Member;
import com.kyc.dto.admin.StaffReadResponses.OrganizationDetail;
import com.kyc.dto.admin.StaffReadResponses.OrganizationItem;
import com.kyc.dto.admin.StaffReadResponses.OrganizationList;
import com.kyc.dto.admin.StaffReadResponses.ScreeningItem;
import com.kyc.dto.admin.StaffReadResponses.ScreeningList;
import com.kyc.dto.admin.StaffReadResponses.TemplateDetail;
import com.kyc.dto.admin.StaffReadResponses.TemplateItem;
import com.kyc.dto.admin.StaffReadResponses.TemplateList;
import com.kyc.dto.admin.StaffReadResponses.TemplateZone;
import com.kyc.dto.admin.StaffReadResponses.VerificationItem;
import com.kyc.dto.admin.StaffReadResponses.VerificationList;
import com.kyc.dto.admin.StaffReadResponses.WebhookItem;
import com.kyc.dto.admin.StaffReadResponses.WebhookList;
import com.kyc.entities.ApiKey;
import com.kyc.entities.AuthenticityEntry;
import com.kyc.entities.AuthenticationSession;
import com.kyc.entities.CreditAccount;
import com.kyc.entities.CreditLedgerEntry;
import com.kyc.entities.DocumentDefinition;
import com.kyc.entities.DocumentDefinitionVersion;
import com.kyc.entities.Enrollment;
import com.kyc.entities.Integration;
import com.kyc.entities.Membership;
import com.kyc.entities.Organization;
import com.kyc.entities.Screening;
import com.kyc.entities.ScreeningHit;
import com.kyc.entities.User;
import com.kyc.entities.Verification;
import com.kyc.entities.WebhookDelivery;
import com.kyc.enums.AuthenticationStatus;
import com.kyc.enums.EnrollmentStatus;
import com.kyc.enums.LedgerEntryType;
import com.kyc.enums.OrganizationStatus;
import com.kyc.enums.SchemaStatus;
import com.kyc.enums.ScreeningStatus;
import com.kyc.enums.VerificationStatus;
import com.kyc.enums.WebhookDeliveryStatus;
import com.kyc.repositories.AuthenticityEntryRepository;
import com.kyc.repositories.CreditAccountRepository;
import com.kyc.repositories.DocumentDefinitionRepository;
import com.kyc.repositories.DocumentDefinitionVersionRepository;
import com.kyc.repositories.MembershipRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.UserRepository;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffReadService {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 100;

    private final EntityManager entityManager;
    private final OrganizationRepository organizations;
    private final CreditAccountRepository credits;
    private final MembershipRepository memberships;
    private final UserRepository users;
    private final DocumentDefinitionRepository definitions;
    private final DocumentDefinitionVersionRepository versions;
    private final AuthenticityEntryRepository authenticityEntries;
    private final TemplateRegistry templates;
    private final PlatformFloorService floors;
    private final KycProperties properties;
    private final ObjectMapper objectMapper;

    private static final Comparator<DocumentDefinitionVersion> VERSION_ORDER = Comparator
            .comparingInt((DocumentDefinitionVersion version) -> switch (version.getStatus()) {
                case ACTIVE -> 0;
                case DRAFT -> 1;
                case RETIRED -> 2;
            })
            .thenComparing(DocumentDefinitionVersion::getActivatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(DocumentDefinitionVersion::getVersion, Comparator.reverseOrder());

    public StaffReadService(
            EntityManager entityManager,
            OrganizationRepository organizations,
            CreditAccountRepository credits,
            MembershipRepository memberships,
            UserRepository users,
            DocumentDefinitionRepository definitions,
            DocumentDefinitionVersionRepository versions,
            AuthenticityEntryRepository authenticityEntries,
            TemplateRegistry templates,
            PlatformFloorService floors,
            KycProperties properties,
            ObjectMapper objectMapper) {
        this.entityManager = entityManager;
        this.organizations = organizations;
        this.credits = credits;
        this.memberships = memberships;
        this.users = users;
        this.definitions = definitions;
        this.versions = versions;
        this.authenticityEntries = authenticityEntries;
        this.templates = templates;
        this.floors = floors;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public OrganizationList organizations(String status, Integer limit) {
        Filter filter = new Filter();
        filter.eq("e.status", "status", parseStatus(status, OrganizationStatus::parse, "status"));
        List<OrganizationItem> items = query(Organization.class, filter, limit).stream()
                .map(org -> new OrganizationItem(
                        org.getId(),
                        org.getName(),
                        org.getSlug(),
                        org.getStatus().value(),
                        org.getCreatedAt(),
                        balance(org.getId()),
                        count("Integration", org.getId())))
                .toList();
        return new OrganizationList(items);
    }

    @Transactional(readOnly = true)
    public OrganizationDetail organization(UUID id) {
        Organization org = organizations.findById(id).orElseThrow(() -> ApiException.notFound("Organization not found"));
        List<UUID> userIds = memberships.findByOrganizationIdOrderByCreatedAtAsc(id).stream()
                .map(Membership::getUserId)
                .toList();
        Map<UUID, String> emails = users.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getEmail));
        List<Member> members = memberships.findByOrganizationIdOrderByCreatedAtAsc(id).stream()
                .map(member -> new Member(emails.get(member.getUserId()), member.getRole(), code(member.getStatus())))
                .toList();
        CreditAccount account = credits.findById(id).orElse(null);
        List<LedgerItem> ledger = entityManager
                .createQuery(
                        "select e from CreditLedgerEntry e where e.organizationId = :id order by e.createdAt desc",
                        CreditLedgerEntry.class)
                .setParameter("id", id)
                .setMaxResults(10)
                .getResultList()
                .stream()
                .map(entry -> new LedgerItem(
                        code(entry.getEntryType()),
                        entry.getAmountMinor(),
                        entry.getBalanceAfterMinor(),
                        code(entry.getProduct()),
                        entry.getCreatedAt(),
                        entry.getReason()))
                .toList();
        return new OrganizationDetail(
                org.getId(),
                org.getName(),
                org.getSlug(),
                org.getStatus().value(),
                org.getCreatedAt(),
                account == null ? 0L : account.getBalanceMinor(),
                account == null ? properties.billing().currency() : account.getCurrency(),
                members,
                integrationRows(id, names()),
                new Counts(count("Verification", id), count("AuthenticationSession", id), count("Screening", id)),
                ledger);
    }

    @Transactional(readOnly = true)
    public VerificationList verifications(UUID organizationId, UUID integrationId, String status, Instant before, Integer limit) {
        Filter filter = new Filter();
        filter.eq("e.organizationId", "organizationId", organizationId);
        filter.eq("e.integrationId", "integrationId", integrationId);
        filter.eq("e.status", "status", parseStatus(status, VerificationStatus::valueOf, "status"));
        filter.before(before);
        Map<UUID, String> names = names();
        return new VerificationList(query(Verification.class, filter, limit).stream()
                .map(row -> verification(row, names))
                .toList());
    }

    @Transactional(readOnly = true)
    public VerificationItem verification(UUID id) {
        Verification row = one(Verification.class, id, "Verification not found");
        return verification(row, names());
    }

    @Transactional(readOnly = true)
    public AuthenticationList authentications(
            UUID organizationId, UUID integrationId, String status, Instant before, Integer limit) {
        Filter filter = new Filter();
        filter.eq("e.organizationId", "organizationId", organizationId);
        filter.eq("e.integrationId", "integrationId", integrationId);
        filter.eq("e.status", "status", parseStatus(status, AuthenticationStatus::valueOf, "status"));
        filter.before(before);
        Map<UUID, String> names = names();
        return new AuthenticationList(query(AuthenticationSession.class, filter, limit).stream()
                .map(row -> authentication(row, names))
                .toList());
    }

    @Transactional(readOnly = true)
    public AuthenticationItem authentication(UUID id) {
        return authentication(one(AuthenticationSession.class, id, "Authentication not found"), names());
    }

    @Transactional(readOnly = true)
    public EnrollmentList enrollments(UUID organizationId, String status, Instant before, Integer limit) {
        Filter filter = new Filter();
        filter.eq("e.organizationId", "organizationId", organizationId);
        filter.eq("e.status", "status", parseStatus(status, EnrollmentStatus::valueOf, "status"));
        filter.before(before);
        Map<UUID, String> names = names();
        return new EnrollmentList(query(Enrollment.class, filter, limit).stream()
                .map(row -> enrollment(row, names))
                .toList());
    }

    @Transactional(readOnly = true)
    public EnrollmentItem enrollment(UUID id) {
        return enrollment(one(Enrollment.class, id, "Enrollment not found"), names());
    }

    @Transactional(readOnly = true)
    public ScreeningList screenings(UUID organizationId, UUID integrationId, String status, Instant before, Integer limit) {
        Filter filter = new Filter();
        filter.eq("e.organizationId", "organizationId", organizationId);
        filter.eq("e.integrationId", "integrationId", integrationId);
        filter.eq("e.status", "status", parseStatus(status, ScreeningStatus::valueOf, "status"));
        filter.before(before);
        Map<UUID, String> names = names();
        return new ScreeningList(query(Screening.class, filter, limit).stream()
                .map(row -> screening(row, names, false))
                .toList());
    }

    @Transactional(readOnly = true)
    public ScreeningItem screening(UUID id) {
        return screening(one(Screening.class, id, "Screening not found"), names(), true);
    }

    @Transactional(readOnly = true)
    public IntegrationList integrations(Integer limit) {
        return new IntegrationList(integrationRows(null, names()).stream().limit(size(limit)).toList());
    }

    @Transactional(readOnly = true)
    public WebhookList webhooks(UUID organizationId, String status, Instant before, Integer limit) {
        Filter filter = new Filter();
        filter.eq("e.organizationId", "organizationId", organizationId);
        WebhookDeliveryStatus parsed = status == null || status.isBlank()
                ? WebhookDeliveryStatus.FAILED
                : parseStatus(status, WebhookDeliveryStatus::valueOf, "status");
        filter.eq("e.status", "status", parsed);
        filter.before(before);
        Map<UUID, String> names = names();
        Map<UUID, String> statuses = organizations.findAll().stream()
                .collect(Collectors.toMap(Organization::getId, organization -> organization.getStatus().value()));
        return new WebhookList(query(WebhookDelivery.class, filter, limit).stream()
                .map(row -> new WebhookItem(
                        row.getId(),
                        row.getOrganizationId(),
                        names.get(row.getOrganizationId()),
                        row.getIntegrationId(),
                        code(row.getEventType()),
                        row.getAttempt(),
                        code(row.getStatus()),
                        row.getLastErrorCode(),
                        row.getCreatedAt(),
                        statuses.get(row.getOrganizationId())))
                .toList());
    }

    @Transactional(readOnly = true)
    public Billing billing() {
        List<Balance> balances = organizations.findAll().stream()
                .sorted(Comparator.comparing(Organization::getCreatedAt))
                .map(org -> new Balance(org.getId(), org.getName(), balance(org.getId())))
                .toList();
        List<Object[]> rows = entityManager
                .createQuery(
                        "select e.product, count(e), coalesce(sum(e.amountMinor), 0) from CreditLedgerEntry e "
                                + "where e.entryType = :type group by e.product",
                        Object[].class)
                .setParameter("type", LedgerEntryType.DEBIT)
                .getResultList();
        List<Consumption> consumption = new ArrayList<>();
        for (Object[] row : rows) {
            consumption.add(new Consumption(code((Enum<?>) row[0]), ((Number) row[1]).longValue(), ((Number) row[2]).longValue()));
        }
        return new Billing(
                properties.billing().currency(),
                properties.billing().identityAmountMinor(),
                properties.billing().packs(),
                balances,
                consumption);
    }

    @Transactional(readOnly = true)
    public DocumentList documents() {
        Map<UUID, String> active = new HashMap<>();
        for (DocumentDefinitionVersion version : versions.findAll()) {
            if (version.getStatus() == SchemaStatus.ACTIVE) {
                active.putIfAbsent(version.getDefinitionId(), version.getVersion());
            }
        }
        List<DocumentItem> items = definitions.findAll().stream()
                .sorted(Comparator.comparing(DocumentDefinition::getCode).thenComparing(DocumentDefinition::getSide))
                .map(row -> new DocumentItem(
                        row.getId(),
                        row.getCode(),
                        row.getCountry(),
                        row.getDocumentType(),
                        row.getSide(),
                        row.getMrzFormat().name(),
                        active.get(row.getId()),
                        row.isEnabled()))
                .toList();
        return new DocumentList(items);
    }

    @Transactional(readOnly = true)
    public DocumentDetail document(UUID id) {
        DocumentDefinition definition = definitions
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        List<DocumentVersionItem> items = versions.findByDefinitionId(id).stream()
                .sorted(VERSION_ORDER)
                .map(this::versionItem)
                .toList();
        return new DocumentDetail(
                definition.getId(),
                definition.getCode(),
                definition.getCountry(),
                definition.getDocumentType(),
                definition.getSide(),
                definition.getMrzFormat().name(),
                definition.isEnabled(),
                definition.getCreatedAt(),
                definition.getUpdatedAt(),
                items);
    }

    @Transactional(readOnly = true)
    public TemplateList templateList() {
        List<TemplateItem> items = new ArrayList<>();
        for (AuthenticityEntry entry : authenticityEntries.findAll()) {
            items.add(new TemplateItem(
                    entry.getDocumentId(),
                    entry.getVersion(),
                    entry.isChecksumPresent(),
                    entry.getId(),
                    false,
                    AuthenticityEntry.ACTIVE.equals(entry.getStatus()) ? "active" : "draft",
                    null));
        }
        items.sort(Comparator.comparing(TemplateItem::documentId));
        return new TemplateList(items);
    }

    @Transactional(readOnly = true)
    public TemplateDetail template(UUID id) {
        AuthenticityEntry entry = authenticityEntries
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("Template not found"));
        String[] parts = entry.getDocumentId().split(":", -1);
        String code = parts.length == 3 ? parts[0] : entry.getDocumentId();
        String side = parts.length == 3 ? parts[2] : "";
        UUID definitionId = side.isBlank()
                ? null
                : definitions.findByCodeAndSide(code, side).map(DocumentDefinition::getId).orElse(null);
        int[] size = imageSize(entry.getCocoJson());
        return new TemplateDetail(
                entry.getId(),
                entry.getDocumentId(),
                code,
                side,
                entry.getVersion(),
                AuthenticityEntry.ACTIVE.equals(entry.getStatus()) ? "active" : "draft",
                entry.isChecksumPresent(),
                entry.getSha256(),
                size[0] == 0 ? null : size[0],
                size[1] == 0 ? null : size[1],
                definitionId,
                entry.getCreatedAt(),
                entry.getUpdatedAt(),
                zones(entry.getCocoJson()));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> templatePhoto(UUID id) {
        AuthenticityEntry entry = authenticityEntries
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("Template not found"));
        SpecimenFile photo = templates
                .specimen(entry.getDocumentId(), entry.getSha256())
                .orElseThrow(() -> ApiException.notFound("Template photo not found"));
        MediaType type = "image/png".equals(photo.contentType()) ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).cacheControl(CacheControl.noStore()).body(photo.body());
    }

    @Transactional(readOnly = true)
    public Home home() {
        Instant start = Instant.now().truncatedTo(ChronoUnit.DAYS);
        Number balance = entityManager
                .createQuery("select sum(a.balanceMinor) from CreditAccount a", Number.class)
                .getSingleResult();
        return new Home(
                countStatus(OrganizationStatus.ACTIVE),
                countStatus(OrganizationStatus.SUSPENDED),
                new LiveToday(
                        liveToday("Verification", start),
                        liveToday("AuthenticationSession", start),
                        liveToday("Screening", start)),
                entityManager
                        .createQuery(
                                "select count(w) from WebhookDelivery w where w.status = com.kyc.enums.WebhookDeliveryStatus.FAILED",
                                Long.class)
                        .getSingleResult(),
                balance == null ? 0L : balance.longValue());
    }

    @Transactional(readOnly = true)
    public Floors floors() {
        PlatformFloorService.Snapshot snapshot = floors.current();
        PlatformFloorService.Identity identity = snapshot.identity();
        PlatformFloorService.Authentication authentication = snapshot.authentication();
        PlatformFloorService.Aml aml = snapshot.aml();
        return new Floors(
                new IdentityFloor(
                        new Bound(IdvPolicyService.OCR_MIN, IdvPolicyService.OCR_MAX, identity.ocr()),
                        new Bound(IdvPolicyService.LIVENESS_MIN, IdvPolicyService.LIVENESS_MAX, identity.liveness()),
                        new Bound(IdvPolicyService.FACE_FAIL_MIN, IdvPolicyService.FACE_FAIL_MAX, identity.faceFail()),
                        new Bound(IdvPolicyService.FACE_PASS_MIN, IdvPolicyService.FACE_PASS_MAX, identity.facePass()),
                        new IntBound(IdvPolicyService.TTL_MIN, IdvPolicyService.TTL_MAX, identity.ttl()),
                        new IntBound(IdvPolicyService.ATTEMPTS_MIN, IdvPolicyService.ATTEMPTS_MAX, identity.captureAttempts()),
                        new IntBound(IdvPolicyService.ATTEMPTS_MIN, IdvPolicyService.ATTEMPTS_MAX, identity.livenessAttempts())),
                new AuthenticationFloor(
                        authentication.approval(), authentication.review(), authentication.liveness(), authentication.livenessDisableable()),
                new AmlFloor(
                        new BigDecimal("0.500"),
                        new BigDecimal("0.850"),
                        aml.review(),
                        aml.confirmFloor(),
                        aml.confirm(),
                        aml.sanctionRequired()));
    }

    private DocumentVersionItem versionItem(DocumentDefinitionVersion version) {
        JsonNode schema = readSchema(version.getSchemaJson());
        return new DocumentVersionItem(
                version.getId(),
                version.getVersion(),
                version.getStatus().name(),
                version.getActivatedAt(),
                version.getRetiredAt(),
                schemaText(schema, "issuingJurisdiction"),
                schemaText(schema, "reading"),
                schemaMarks(schema),
                fieldItems(schema),
                ruleItems(schema));
    }

    private JsonNode readSchema(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            if (node != null && node.isObject()) {
                return node;
            }
        } catch (Exception ignored) {
            // A stored schema that cannot be read still leaves the version visible.
        }
        return objectMapper.createObjectNode();
    }

    private static List<String> schemaMarks(JsonNode schema) {
        JsonNode nodes = schema.get("marks");
        if (nodes == null || !nodes.isArray()) {
            return List.of();
        }
        List<String> marks = new ArrayList<>();
        for (JsonNode node : nodes) {
            if (node.isTextual() && !node.asText().isBlank()) {
                marks.add(node.asText());
            }
        }
        return List.copyOf(marks);
    }

    private static List<DocumentFieldItem> fieldItems(JsonNode schema) {
        JsonNode nodes = schema.get("fields");
        if (nodes == null || !nodes.isArray()) {
            return List.of();
        }
        List<DocumentFieldItem> items = new ArrayList<>();
        for (JsonNode field : nodes) {
            if (!field.isObject()) {
                continue;
            }
            String name = schemaText(field, "name");
            String type = schemaText(field, "type");
            if (name == null || type == null) {
                continue;
            }
            items.add(new DocumentFieldItem(
                    name,
                    type,
                    field.path("required").asBoolean(false),
                    schemaText(field, "normalizer"),
                    formats(field.get("formats")),
                    schemaText(field, "hint")));
        }
        return List.copyOf(items);
    }

    private static List<DocumentRuleItem> ruleItems(JsonNode schema) {
        JsonNode nodes = schema.get("rules");
        if (nodes == null || !nodes.isArray()) {
            return List.of();
        }
        List<DocumentRuleItem> items = new ArrayList<>();
        for (JsonNode rule : nodes) {
            if (!rule.isObject()) {
                continue;
            }
            String level = schemaText(rule, "level");
            String code = schemaText(rule, "code");
            String expression = schemaText(rule, "expression");
            String severity = schemaText(rule, "severity");
            if (level == null || code == null || expression == null || severity == null) {
                continue;
            }
            items.add(new DocumentRuleItem(level, code, expression, severity));
        }
        return List.copyOf(items);
    }

    private static List<String> formats(JsonNode node) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonNode item : node) {
            if (item.isTextual() && !item.asText().isBlank()) {
                values.add(item.asText());
            }
        }
        return List.copyOf(values);
    }

    private static String schemaText(JsonNode node, String name) {
        JsonNode value = node.get(name);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            return null;
        }
        return value.asText();
    }

    private long countStatus(OrganizationStatus status) {
        return entityManager
                .createQuery("select count(o) from Organization o where o.status = :status", Long.class)
                .setParameter("status", status)
                .getSingleResult();
    }

    private long liveToday(String entity, Instant start) {
        return entityManager
                .createQuery(
                        "select count(e) from " + entity
                                + " e, Integration i where e.integrationId = i.id and i.mode = com.kyc.enums.IntegrationMode.LIVE and e.createdAt >= :start",
                        Long.class)
                .setParameter("start", start)
                .getSingleResult();
    }

    private VerificationItem verification(Verification row, Map<UUID, String> names) {
        return new VerificationItem(
                row.getId(),
                row.getOrganizationId(),
                names.get(row.getOrganizationId()),
                row.getIntegrationId(),
                row.getExternalId(),
                code(row.getStatus()),
                code(row.getDecision()),
                row.getDecisionReasons(),
                row.getRulesVersion(),
                row.getDecidedAt(),
                row.getVerificationMethod(),
                row.getVisionVersion(),
                row.getBioVersion(),
                row.getPolicyVersion(),
                row.getSandboxScenario(),
                row.getAuthenticityVerdict(),
                row.getAuthenticityScore(),
                row.getAuthenticityZoneCount(),
                row.getAuthenticityDocumentId(),
                row.getAuthenticityVersion(),
                row.getAmlScreeningId(),
                row.getCreatedAt(),
                row.getUpdatedAt());
    }

    private AuthenticationItem authentication(AuthenticationSession row, Map<UUID, String> names) {
        return new AuthenticationItem(
                row.getId(),
                row.getOrganizationId(),
                names.get(row.getOrganizationId()),
                row.getIntegrationId(),
                row.getEnrollmentId(),
                row.getExternalId(),
                code(row.getStatus()),
                row.getReasons(),
                row.getFailureReason(),
                row.getMatchScore(),
                row.getPolicyVersion(),
                row.getEngine(),
                row.getAttempts(),
                row.getCreatedAt(),
                row.getDecidedAt());
    }

    private EnrollmentItem enrollment(Enrollment row, Map<UUID, String> names) {
        return new EnrollmentItem(
                row.getId(),
                row.getOrganizationId(),
                names.get(row.getOrganizationId()),
                row.getExternalId(),
                code(row.getStatus()),
                code(row.getSource()),
                row.getSourceVerificationId(),
                row.getCreatedAt(),
                row.getEndedAt());
    }

    private ScreeningItem screening(Screening row, Map<UUID, String> names, boolean withHits) {
        List<HitItem> hits = withHits
                ? entityManager
                        .createQuery("select h from ScreeningHit h where h.screeningId = :id", ScreeningHit.class)
                        .setParameter("id", row.getId())
                        .getResultList()
                        .stream()
                        .map(hit -> new HitItem(hit.getCategory().json(), hit.getScore(), code(hit.getDisposition())))
                        .toList()
                : List.of();
        return new ScreeningItem(
                row.getId(),
                row.getOrganizationId(),
                names.get(row.getOrganizationId()),
                row.getIntegrationId(),
                row.getVerificationId(),
                row.getExternalId(),
                code(row.getStatus()),
                code(row.getOutcome()),
                row.getFailureReason(),
                row.getEngine(),
                row.getPolicyVersion(),
                row.getCorpusVersion(),
                row.getCreatedAt(),
                hits);
    }

    private List<IntegrationItem> integrationRows(UUID organizationId, Map<UUID, String> names) {
        Filter filter = new Filter();
        filter.eq("e.organizationId", "organizationId", organizationId);
        List<Integration> rows = query(Integration.class, filter, MAX_LIMIT);
        TypedQuery<ApiKey> keyQuery = organizationId == null
                ? entityManager.createQuery("select k from ApiKey k", ApiKey.class)
                : entityManager
                        .createQuery("select k from ApiKey k where k.organizationId = :id", ApiKey.class)
                        .setParameter("id", organizationId);
        List<ApiKey> keys = keyQuery.getResultList();
        Map<UUID, List<ApiKey>> byIntegration = keys.stream().collect(Collectors.groupingBy(ApiKey::getIntegrationId));
        List<IntegrationItem> items = new ArrayList<>();
        for (Integration integration : rows) {
            List<ApiKey> owned = byIntegration.getOrDefault(integration.getId(), List.of());
            if (owned.isEmpty()) {
                items.add(integrationItem(integration, null, names));
                continue;
            }
            for (ApiKey key : owned) {
                items.add(integrationItem(integration, key, names));
            }
        }
        return items;
    }

    private IntegrationItem integrationItem(Integration integration, ApiKey key, Map<UUID, String> names) {
        return new IntegrationItem(
                key == null ? integration.getId() : key.getId(),
                integration.getOrganizationId(),
                names.get(integration.getOrganizationId()),
                integration.getId(),
                code(integration.getProduct()),
                code(integration.getMode()),
                integration.getName(),
                key == null ? null : key.getKeyPrefix(),
                key != null && key.isRevoked(),
                key == null ? integration.getCreatedAt() : key.getCreatedAt());
    }

    private int[] imageSize(String coco) {
        JsonNode images = cocoRoot(coco).path("images");
        if (!images.isArray() || images.isEmpty()) {
            return new int[] {0, 0};
        }
        JsonNode image = images.get(0);
        return new int[] {image.path("width").asInt(0), image.path("height").asInt(0)};
    }

    private List<TemplateZone> zones(String coco) {
        JsonNode categories = cocoRoot(coco).path("categories");
        if (!categories.isArray()) {
            return List.of();
        }
        List<TemplateZone> zones = new ArrayList<>();
        for (JsonNode category : categories) {
            String name = category.path("name").asText("");
            if (name.isBlank()) {
                continue;
            }
            zones.add(new TemplateZone(name, category.path("role").asText("")));
        }
        zones.sort(Comparator.comparingInt((TemplateZone zone) -> zoneRank(zone.role())).thenComparing(TemplateZone::name));
        return zones;
    }

    private JsonNode cocoRoot(String coco) {
        if (coco == null || coco.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(coco);
        } catch (Exception ex) {
            return objectMapper.createObjectNode();
        }
    }

    private static int zoneRank(String role) {
        return switch (role) {
            case "document" -> 0;
            case "fixed" -> 1;
            case "value" -> 2;
            case "region" -> 3;
            default -> 4;
        };
    }

    private Map<UUID, String> names() {
        return organizations.findAll().stream().collect(Collectors.toMap(Organization::getId, Organization::getName));
    }

    private long balance(UUID organizationId) {
        return credits.findById(organizationId).map(CreditAccount::getBalanceMinor).orElse(0L);
    }

    private long count(String entity, UUID organizationId) {
        return entityManager
                .createQuery("select count(e) from " + entity + " e where e.organizationId = :id", Long.class)
                .setParameter("id", organizationId)
                .getSingleResult();
    }

    private <T> T one(Class<T> type, UUID id, String missing) {
        T found = entityManager.find(type, id);
        if (found == null) {
            throw ApiException.notFound(missing);
        }
        return found;
    }

    private <T> List<T> query(Class<T> type, Filter filter, Integer limit) {
        String jpql = "select e from " + type.getSimpleName() + " e" + filter.clause() + " order by e.createdAt desc";
        TypedQuery<T> query = entityManager.createQuery(jpql, type);
        filter.params.forEach(query::setParameter);
        query.setMaxResults(size(limit));
        return query.getResultList();
    }

    private static int size(Integer limit) {
        return limit == null ? DEFAULT_LIMIT : Math.min(MAX_LIMIT, Math.max(1, limit));
    }

    private static String code(Enum<?> value) {
        return value == null ? null : value.name().toLowerCase(Locale.ROOT);
    }

    private static <E> E parseStatus(String raw, java.util.function.Function<String, E> parser, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return parser.apply(raw.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException ex) {
            throw ApiException.validation("Invalid " + field, List.of(new ErrorDetail(field, "invalid")));
        }
    }

    private static final class Filter {
        private final List<String> clauses = new ArrayList<>();
        private final Map<String, Object> params = new HashMap<>();

        void eq(String path, String name, Object value) {
            if (value == null) {
                return;
            }
            clauses.add(path + " = :" + name);
            params.put(name, value);
        }

        void before(Instant before) {
            if (before == null) {
                return;
            }
            clauses.add("e.createdAt < :before");
            params.put("before", before);
        }

        String clause() {
            return clauses.isEmpty() ? "" : " where " + String.join(" and ", clauses);
        }
    }
}

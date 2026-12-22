const API_BASE = process.env.API_BASE_URL ?? "http://127.0.0.1:8080";

/** URL publique copiée dans les extraits d'installation. */
export const DEPLOYED_API_URL = "https://recogniz-me-api.onrender.com";

export type Me = {
  email: string;
  first_name?: string | null;
  last_name?: string | null;
  role: string;
  permissions: string[];
  organization: { id: string; name: string; slug: string };
  currency?: string;
  balance_minor?: number;
  sandbox_count?: number;
  live_count?: number;
  live_unlocked?: boolean;
  identity_amount_minor?: number;
  aml_amount_minor?: number;
  authentication_amount_minor?: number;
  two_factor_enabled?: boolean;
};

export type TwoFactorChallenge = {
  two_factor_required: boolean;
  challenge_token: string;
  expires_at: string;
};

export type ApiKeyItem = {
  id: string;
  integration_id?: string | null;
  key_prefix: string;
  created_at: string;
  revoked: boolean;
  key?: string | null;
};

export type IssuedApiKey = {
  id: string | null;
  key: string | null;
  key_prefix: string | null;
  integration_id?: string | null;
};

export type IntegrationListItem = {
  id: string;
  product: string;
  mode: string;
  name: string;
  created_at: string;
};

export type IntegrationResponse = IntegrationListItem & {
  keys: ApiKeyItem[];
  key?: string | null;
};

export type TeamMember = {
  id: string;
  email: string;
  first_name?: string | null;
  last_name?: string | null;
  role: string;
  status: string;
  created_at: string;
};

export type Team = {
  members: TeamMember[];
  invites: { id: string; email: string; role: string; expires_at: string }[];
};

export type AuditEvent = {
  id: number;
  action: string;
  actor_type: string;
  actor_id: string | null;
  resource_type: string;
  resource_id: string;
  payload: Record<string, unknown>;
  ip_address: string | null;
  created_at: string;
};

export type AuditList = {
  events: AuditEvent[];
  next_cursor: string | null;
};

export type BillingUsage = {
  product: string;
  sandbox_count: number;
  live_count: number;
  live_debit_minor: number;
};

export type LedgerEntry = {
  id: string;
  entry_type: string;
  amount_minor: number;
  balance_after_minor: number;
  product?: string | null;
  resource_type?: string | null;
  resource_id?: string | null;
  reason?: string | null;
  created_at: string;
};

export type Billing = {
  currency: string;
  balance_minor: number;
  unit_amount_minor: number;
  identity_amount_minor?: number;
  identity_screening_amount_minor?: number;
  aml_amount_minor?: number;
  authentication_amount_minor?: number;
  live_unlocked: boolean;
  packs: number[];
  usage: BillingUsage[];
  ledger: { entries: LedgerEntry[]; next_cursor: string | null };
};

export type CheckoutSession = {
  url: string;
};

export type ApiResult<T> =
  | { ok: true; data: T }
  | { ok: false; status: number; code: string; message: string; details?: { field: string; code: string }[] };

function errorBody(status: number, code: string, message: string): ApiResult<never> {
  return { ok: false, status, code, message };
}

async function parseError(response: Response): Promise<ApiResult<never>> {
  const body = (await response.json().catch(() => ({}))) as {
    error?: { code?: string; message?: string; details?: { field?: string; code?: string }[] };
  };
  const details = (body.error?.details ?? [])
    .filter((item): item is { field: string; code: string } => Boolean(item.field && item.code))
    .map((item) => ({ field: item.field, code: item.code }));
  return {
    ok: false,
    status: response.status,
    code: body.error?.code ?? "error",
    message: body.error?.message ?? "Une erreur s’est produite",
    details,
  };
}

async function readBody<T>(response: Response): Promise<ApiResult<T>> {
  if (response.status === 204) {
    return { ok: true, data: undefined as T };
  }
  const text = await response.text();
  if (!text) {
    return { ok: true, data: undefined as T };
  }
  return { ok: true, data: JSON.parse(text) as T };
}

export async function accountApi<T>(path: string, init?: RequestInit): Promise<ApiResult<T>> {
  try {
    const response = await fetch(`${API_BASE}${path}`, {
      ...init,
      cache: "no-store",
      headers: {
        "Content-Type": "application/json",
        ...(init?.headers ?? {}),
      },
    });
    if (!response.ok) {
      return parseError(response);
    }
    return readBody<T>(response);
  } catch {
    return errorBody(503, "dependency_unavailable", "API indisponible");
  }
}

export async function accountApiWithCookies<T>(
  path: string,
  init?: RequestInit,
): Promise<ApiResult<T> & { setCookie?: string | null }> {
  try {
    const response = await fetch(`${API_BASE}${path}`, {
      ...init,
      cache: "no-store",
      headers: {
        "Content-Type": "application/json",
        ...(init?.headers ?? {}),
      },
    });
    const setCookies =
      typeof response.headers.getSetCookie === "function" ? response.headers.getSetCookie() : [];
    const setCookie =
      setCookies.find((value) => value.startsWith("rm_session=")) ?? response.headers.get("set-cookie");
    if (!response.ok) {
      return { ...(await parseError(response)), setCookie };
    }
    return { ...(await readBody<T>(response)), setCookie };
  } catch {
    return errorBody(503, "dependency_unavailable", "API indisponible");
  }
}

async function consoleFetch(path: string, cookieHeader: string, init?: RequestInit): Promise<Response> {
  return fetch(`${API_BASE}${path}`, {
    ...init,
    cache: "no-store",
    headers: {
      "Content-Type": "application/json",
      Cookie: cookieHeader,
      ...(init?.headers ?? {}),
    },
  });
}

export async function consoleApi<T>(path: string, cookieHeader: string, init?: RequestInit): Promise<ApiResult<T>> {
  if (!cookieHeader) {
    return errorBody(401, "unauthorized", "Session expirée");
  }
  try {
    const response = await consoleFetch(path, cookieHeader, init);
    if (response.status === 401 || response.status === 404) {
      return parseError(response);
    }
    if (!response.ok) {
      return parseError(response);
    }
    return readBody<T>(response);
  } catch {
    return errorBody(503, "dependency_unavailable", "API indisponible");
  }
}

export type IdvPolicyDocument = {
  code: string;
  document_type: string;
  country: string;
  sides: string[];
  enabled: boolean;
};

export type IdvPolicy = {
  source: "platform" | "organization";
  version: number | null;
  published_at: string | null;
  published_by_name: string | null;
  profile: {
    expired_outcome: "DECLINED" | "REVIEW";
    attempts_outcome: "DECLINED" | "REVIEW";
    ocr_review_at: number;
    liveness_pass_at: number;
    face_match_fail_at: number;
    face_match_pass_at: number;
  };
  documents: IdvPolicyDocument[];
  flow: {
    link_ttl_seconds: number;
    max_capture_attempts: number;
    max_liveness_attempts: number;
    consent_text_version: string;
  };
  screening: {
    enabled: boolean;
    on_match: "ignore" | "review" | "block";
  };
  enrollment: {
    enabled: boolean;
  };
  device: {
    velocity_window_seconds: number;
    velocity_device_max: number;
    velocity_ip_max: number;
    velocity_account_max: number;
  };
  bounds: {
    ocr_review_at: number[];
    liveness_pass_at: number[];
    face_match_fail_at: number[];
    face_match_pass_at: number[];
    link_ttl_seconds: number[];
    max_capture_attempts: number[];
    max_liveness_attempts: number[];
    velocity_window_seconds: number[];
    velocity_device_max: number[];
    velocity_ip_max: number[];
    velocity_account_max: number[];
    retention_months: number[];
  };
  retention_months: number;
};

export type IdvPolicyVersions = {
  versions: { version: number; published_at: string; active: boolean }[];
};

export type ScreeningHit = {
  id: string;
  entity_id: string;
  category: string;
  categories?: string[] | null;
  score: number;
  matched_name?: string | null;
  listed_name?: string | null;
  features?: string[] | null;
  disposition: string;
  reason?: string | null;
  prior_disposition?: string | null;
};

export type Screening = {
  id: string;
  integration_id?: string | null;
  external_id?: string | null;
  status: string;
  outcome?: string | null;
  failure_reason?: string | null;
  engine?: string | null;
  policy_version?: string | null;
  corpus_version?: string | null;
  hit_count: number;
  hits?: ScreeningHit[] | null;
  subject?: {
    first_name?: string | null;
    last_name?: string | null;
    middle_name?: string | null;
    date_of_birth?: string | null;
    nationality?: string | null;
    id_number?: string | null;
  } | null;
  created_at: string;
  updated_at?: string | null;
  provider_response?: string | null;
  retained_until?: string | null;
};

export type ScreeningList = {
  data: Screening[];
  next_cursor?: string | null;
};

export type AmlPolicy = {
  version: string;
  review_threshold: number;
  confirm_threshold: number;
  categories: string[];
  attach_to_identity: boolean;
  on_match: string;
  test_integration_id?: string | null;
  live_integration_id?: string | null;
  published: boolean;
  active?: boolean;
  published_at?: string | null;
  published_by_name?: string | null;
  retention_months?: number;
};

export type AmlPolicyVersions = {
  versions: AmlPolicy[];
};

export type Verification = {
  id: string;
  status: string;
  integration_id?: string | null;
  integration_mode?: string | null;
  hosted_url?: string | null;
  expires_at: string;
  applicant?: { first_name?: string | null; last_name?: string | null; email?: string | null } | null;
  metadata?: Record<string, unknown> | null;
  decision?: string | null;
  decision_reasons?: string[] | null;
  aml_screening_id?: string | null;
  screening?: {
    status: string;
    outcome?: string | null;
    failure_reason?: string | null;
    subject?: {
      first_name?: string | null;
      middle_name?: string | null;
      last_name?: string | null;
      date_of_birth?: string | null;
      nationality?: string | null;
      id_number?: string | null;
    } | null;
    hits?: {
      entity_id?: string | null;
      category: string;
      categories?: string[] | null;
      score: number;
      listed_name?: string | null;
      matched_name?: string | null;
      aliases?: string[] | null;
      birth_dates?: string[] | null;
      countries?: string[] | null;
      datasets?: string[] | null;
      features?: string[] | null;
    }[] | null;
  } | null;
  rules_version?: string | null;
  decided_at?: string | null;
  retained_until?: string | null;
  verification_method?: string | null;
  vision_version?: string | null;
  bio_version?: string | null;
  policy_version?: number | null;
  signals?: { code: string; outcome: string; score?: number | null }[] | null;
  authenticity_verdict?: string | null;
  authenticity_document_id?: string | null;
  authenticity_version?: string | null;
  authenticity_score?: number | null;
  face_confirmed_by?: string | null;
  face_confirmed_at?: string | null;
  extracted_identity?: {
    first_name?: string;
    last_name?: string;
    birth_date?: string;
    document_type?: string;
    document_code?: string;
    document_country?: string;
    document_number?: string;
    issuing_jurisdiction?: string;
  } | null;
  created_at: string;
  updated_at: string;
};

export type VerificationList = {
  items: Verification[];
  next_cursor?: string | null;
};

export type AuthPolicy = {
  version: string;
  approval_threshold: number | string;
  review_threshold: number | string;
  on_borderline: string;
  max_capture_attempts: number;
  liveness_required: boolean;
  published: boolean;
  active?: boolean;
  published_at?: string | null;
  published_by_name?: string | null;
  retention_months?: number;
};

export type AuthPolicyVersions = {
  versions: AuthPolicy[];
};

export type Enrollment = {
  id?: string | null;
  status: string;
  source?: string | null;
  external_id?: string | null;
  source_verification_id?: string | null;
  created_at?: string | null;
  ended_at?: string | null;
};

export type AuthenticationSession = {
  id: string;
  integration_id?: string | null;
  integration_mode?: string | null;
  external_id?: string | null;
  enrollment_id?: string | null;
  status: string;
  reasons?: string[] | null;
  failure_reason?: string | null;
  match_score?: number | null;
  engine?: string | null;
  policy_version?: string | null;
  hosted_url?: string | null;
  expires_at?: string | null;
  created_at: string;
  decided_at?: string | null;
  retained_until?: string | null;
};

export type AuthenticationList = {
  data: AuthenticationSession[];
  next_cursor?: string | null;
};

export type MediaUrl = {
  url: string;
  expires_at: string;
};

export type InvitePreview = {
  email: string;
  role: string;
  expires_at: string;
  organization_name: string;
  invited_by_name: string;
};

export function peekInvite(token: string): Promise<ApiResult<InvitePreview>> {
  return accountApi(`/v1/account/invites?token=${encodeURIComponent(token)}`);
}

export function getMeWithCookie(cookieHeader: string): Promise<ApiResult<Me>> {
  return consoleApi<Me>("/v1/console/me", cookieHeader);
}

export { API_BASE };

/** Headless : user agent « Headless », ou fenêtre sans taille (outerWidth et outerHeight à 0). */
export function detectHeadless(): boolean {
  const agent = navigator.userAgent || "";
  if (/Headless/i.test(agent)) {
    return true;
  }
  return window.outerWidth === 0 && window.outerHeight === 0;
}

export function deviceSheet(): Record<string, unknown> {
  const agent = navigator.userAgent || "";
  const sheet: Record<string, unknown> = {
    browser: browserFamily(agent),
    browser_version: browserVersion(agent),
    os: operatingSystem(agent),
    language: (navigator.language || "en").toLowerCase().slice(0, 16),
    timezone: (Intl.DateTimeFormat().resolvedOptions().timeZone || "UTC").slice(0, 64),
    screen_width: Math.min(10000, Math.max(0, Math.round(window.screen?.width || 0))),
    screen_height: Math.min(10000, Math.max(0, Math.round(window.screen?.height || 0))),
    pixel_ratio: Math.min(10, Math.max(0, window.devicePixelRatio || 0)),
    touch: navigator.maxTouchPoints > 0,
    hardware_concurrency: Math.min(256, Math.max(0, navigator.hardwareConcurrency || 0)),
    device_memory_gb: Math.min(64, Math.max(0, deviceMemory())),
    webgl_renderer: webglRenderer(),
    camera_count: 0,
    webdriver: navigator.webdriver === true,
    headless: detectHeadless(),
  };
  const installation = installationId();
  if (installation) {
    sheet.installation_id = installation;
  }
  return sheet;
}

function installationId(): string | undefined {
  try {
    const key = "kyc.installation";
    const existing = window.localStorage.getItem(key);
    if (existing && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(existing)) {
      return existing.toLowerCase();
    }
    const created = crypto.randomUUID().toLowerCase();
    window.localStorage.setItem(key, created);
    return created;
  } catch {
    return undefined;
  }
}

export async function cameraLabels(): Promise<string[]> {
  const devices = await navigator.mediaDevices.enumerateDevices().catch(() => []);
  return devices
    .filter((device) => device.kind === "videoinput" && device.label)
    .map((device) => device.label.slice(0, 128))
    .slice(0, 16);
}

function deviceMemory(): number {
  const memory = (navigator as Navigator & { deviceMemory?: number }).deviceMemory;
  return typeof memory === "number" && Number.isFinite(memory) ? Math.round(memory) : 0;
}

function browserFamily(agent: string): string {
  if (/Edg\//.test(agent)) {
    return "edge";
  }
  if (/Firefox\//.test(agent)) {
    return "firefox";
  }
  if (/Chrome\//.test(agent) && !/Edg\//.test(agent)) {
    return "chrome";
  }
  if (/Safari\//.test(agent)) {
    return "safari";
  }
  return "other";
}

function browserVersion(agent: string): string {
  const match = agent.match(/(?:Edg|Chrome|Firefox|Version)\/(\d+(?:\.\d+)*)/);
  const version = match?.[1] ?? "0";
  return version.split(".").slice(0, 2).join(".").slice(0, 32);
}

function operatingSystem(agent: string): string {
  if (/iPhone|iPad|iPod/.test(agent)) {
    return "ios";
  }
  if (/Android/.test(agent)) {
    return "android";
  }
  if (/Windows/.test(agent)) {
    return "windows";
  }
  if (/Mac OS/.test(agent)) {
    return "macos";
  }
  if (/Linux/.test(agent)) {
    return "linux";
  }
  return "other";
}

function webglRenderer(): string {
  try {
    const canvas = document.createElement("canvas");
    const gl = canvas.getContext("webgl") || canvas.getContext("experimental-webgl");
    if (!gl || !(gl instanceof WebGLRenderingContext)) {
      return "";
    }
    const info = gl.getExtension("WEBGL_debug_renderer_info");
    if (!info) {
      return "";
    }
    const value = gl.getParameter(info.UNMASKED_RENDERER_WEBGL);
    return typeof value === "string" ? value.trim().slice(0, 128) : "";
  } catch {
    return "";
  }
}

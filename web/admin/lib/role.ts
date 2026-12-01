const LABELS: Record<string, string> = {
  support: "Support",
  conformite: "Conformité",
  administrateur: "Administrateur",
};

export function roleLabel(role: string): string {
  return LABELS[role] ?? role;
}

export function canOpenExtracts(role: string): boolean {
  return role === "conformite" || role === "administrateur";
}

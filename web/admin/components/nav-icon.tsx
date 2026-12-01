type IconName =
  | "home"
  | "building"
  | "folder"
  | "key"
  | "webhook"
  | "billing"
  | "book"
  | "journal"
  | "team"
  | "logout";

const PATHS: Record<IconName, string> = {
  home: "M2.5 7.2 8 2.8l5.5 4.4V13a1 1 0 0 1-1 1H3.5a1 1 0 0 1-1-1V7.2Z M6.2 14v-4.2h3.6V14",
  building: "M2.4 13.6h11.2 M3.2 13.6V4.8h4.2v8.8 M8.4 13.6V7.2h4.4v6.4 M4.4 6.8h1.4 M4.4 8.8h1.4 M4.4 10.8h1.4 M9.4 9.2h1.4 M9.4 11.2h1.4",
  folder: "M2.4 6.2V4.4h4.2l1.2 1.8H13.6V12.8H2.4V6.2Z",
  key: "M9.6 7.2a3.2 3.2 0 1 0-2.3 2.3L10.8 13l1.6-1.6-1.1-1.1 1.1-1.1Z",
  webhook: "M2.6 8h4.4 M5.2 5.8 8 8 5.2 10.2 M10 5.2a3.4 3.4 0 0 1 0 5.6 M12.2 3.4a5.6 5.6 0 0 1 0 9.2",
  billing: "M2.4 4.2h11.2A1.2 1.2 0 0 1 14.8 5.4v6.2a1.2 1.2 0 0 1-1.2 1.2H2.4A1.2 1.2 0 0 1 1.2 11.6V5.4A1.2 1.2 0 0 1 2.4 4.2ZM1.2 7.2h13.6M4 10.2h3.2",
  book: "M8 3.2v9.6 M8 3.2C6.6 4.4 5 4.8 2.8 4.2v8.4c2.2.6 3.8.2 5.2-1 M8 3.2c1.4 1.2 3 1.6 5.2 1v8.4c-2.2.6-3.8.2-5.2-1",
  journal: "M4 2.8h8v10.4H4V2.8Z M6 5.8h4 M6 8h4 M6 10.2h2.4",
  team: "M5.2 7.2a1.8 1.8 0 1 0 0-3.6 1.8 1.8 0 0 0 0 3.6ZM10.8 7.2a1.8 1.8 0 1 0 0-3.6 1.8 1.8 0 0 0 0 3.6ZM2.8 13v-.6A2.6 2.6 0 0 1 5.4 9.8h.4M13.2 13v-.6A2.6 2.6 0 0 0 10.6 9.8h-.4M6.2 13v-.8A2.6 2.6 0 0 1 8.8 9.6h.4",
  logout: "M6.2 3.2H4.2a1 1 0 0 0-1 1v7.6a1 1 0 0 0 1 1h2M9 11.2 12.8 8 9 4.8M12.8 8H6.2",
};

export function NavIcon({ name }: { name: IconName }) {
  return (
    <svg className="rm-shell-glyph" width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">
      <path
        d={PATHS[name]}
        fill="none"
        stroke="currentColor"
        strokeWidth="1.4"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

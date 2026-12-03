"use client";

import { useMemo, useState, type ReactNode } from "react";

export type PagedRow = { key: string; cells: ReactNode[]; text?: string[]; action?: ReactNode };

const PAGE_SIZES = [10, 25, 50] as const;

function searchable(row: PagedRow, index: number): string {
  const provided = row.text?.[index];
  if (provided != null) {
    return provided;
  }
  const cell = row.cells[index];
  return typeof cell === "string" || typeof cell === "number" ? String(cell) : "";
}

export function PagedTable({
  columns,
  rows,
  unfiltered = [],
}: {
  columns: string[];
  rows: PagedRow[];
  unfiltered?: number[];
}) {
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState<(typeof PAGE_SIZES)[number]>(10);
  const [filters, setFilters] = useState<string[]>(() => columns.map(() => ""));

  const filtered = useMemo(() => {
    return rows.filter((row) =>
      filters.every((filter, index) => {
        const needle = filter.trim().toLowerCase();
        return needle.length === 0 || searchable(row, index).toLowerCase().includes(needle);
      }),
    );
  }, [filters, rows]);

  const pageCount = Math.max(1, Math.ceil(filtered.length / pageSize));
  const currentPage = Math.min(page, pageCount);
  const from = filtered.length === 0 ? 0 : (currentPage - 1) * pageSize + 1;
  const to = Math.min(currentPage * pageSize, filtered.length);
  const pageRows = filtered.slice((currentPage - 1) * pageSize, currentPage * pageSize);
  const filtersActive = filters.some((filter) => filter.trim().length > 0);

  function setFilter(index: number, value: string) {
    setFilters((current) => current.map((filter, filterIndex) => (filterIndex === index ? value : filter)));
    setPage(1);
  }

  return (
    <div className="rm-rich-table">
      <div className="rm-table-wrap">
        <table className="rm-table">
          <thead>
            <tr>
              {columns.map((column) => (
                <th key={column}>{column}</th>
              ))}
              {rows.some((row) => row.action) ? <th>Action</th> : null}
            </tr>
            <tr className="rm-rich-table-filters">
              {columns.map((column, index) => (
                <th key={column}>
                  {unfiltered.includes(index) ? null : (
                    <input
                      type="search"
                      value={filters[index] ?? ""}
                      onChange={(event) => setFilter(index, event.target.value)}
                      aria-label={`Filtrer ${column}`}
                      placeholder={`Filtrer ${column}`}
                    />
                  )}
                </th>
              ))}
              {rows.some((row) => row.action) ? <th /> : null}
            </tr>
          </thead>
          <tbody>
            {pageRows.length === 0 ? (
              <tr>
                <td colSpan={columns.length + (rows.some((row) => row.action) ? 1 : 0)} className="rm-rich-table-empty">
                  Aucun résultat.
                </td>
              </tr>
            ) : (
              pageRows.map((row) => (
                <tr key={row.key}>
                  {row.cells.map((cell, cellIndex) => (
                    <td key={columns[cellIndex]}>{cell}</td>
                  ))}
                  {row.action ? <td>{row.action}</td> : null}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
      <div className="rm-rich-table-foot">
        <p>
          {from}–{to} sur {filtered.length}
        </p>
        <label className="rm-rich-table-pagesize">
          <span>Par page</span>
          <select
            value={pageSize}
            onChange={(event) => {
              setPageSize(Number(event.target.value) as (typeof PAGE_SIZES)[number]);
              setPage(1);
            }}
          >
            {PAGE_SIZES.map((size) => (
              <option key={size} value={size}>
                {size}
              </option>
            ))}
          </select>
        </label>
        <div className="rm-pager">
          <button type="button" disabled={currentPage <= 1} onClick={() => setPage((value) => Math.max(1, value - 1))}>
            Précédent
          </button>
          <span>
            Page {currentPage} / {pageCount}
          </span>
          <button
            type="button"
            disabled={currentPage >= pageCount}
            onClick={() => setPage((value) => Math.min(pageCount, value + 1))}
          >
            Suivant
          </button>
        </div>
        {filtersActive ? (
          <button
            type="button"
            data-variant="secondary"
            onClick={() => {
              setFilters(columns.map(() => ""));
              setPage(1);
            }}
          >
            Réinitialiser les filtres
          </button>
        ) : null}
      </div>
    </div>
  );
}

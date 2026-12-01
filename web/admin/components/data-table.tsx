import type { ReactNode } from "react";

export function DataTable({
  columns,
  rows,
  widths,
}: {
  columns: string[];
  rows: ReactNode[][];
  widths?: string[];
}) {
  if (rows.length === 0) {
    return <p>Aucun résultat.</p>;
  }
  return (
    <div className="rm-table-wrap">
      <table className={widths ? "rm-table rm-table-fixed" : "rm-table"}>
        {widths ? (
          <colgroup>
            {widths.map((width, index) => (
              <col key={columns[index] ?? index} style={{ width }} />
            ))}
          </colgroup>
        ) : null}
        <thead>
          <tr>
            {columns.map((column) => (
              <th key={column}>{column}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, index) => (
            <tr key={index}>
              {row.map((cell, cellIndex) => (
                <td key={cellIndex}>{cell}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function LoadError({ message }: { message?: string }) {
  return (
    <p role="alert" className="rm-alert">
      {message || "La lecture n’a pas pu aboutir."}
    </p>
  );
}

import Link from "next/link";
import type { ReactNode } from "react";
import type { LegalBlock, LegalInline } from "../lib/legal";

function Inline({ nodes }: { nodes: LegalInline[] }): ReactNode {
  return nodes.map((node, index) => {
    switch (node.type) {
      case "strong":
        return <strong key={index}>{node.value}</strong>;
      case "em":
        return <em key={index}>{node.value}</em>;
      case "code":
        return <code key={index}>{node.value}</code>;
      case "link":
        if (node.href.startsWith("/")) {
          return (
            <Link key={index} href={node.href}>
              {node.label}
            </Link>
          );
        }
        return (
          <a key={index} href={node.href}>
            {node.label}
          </a>
        );
      case "text":
        return <span key={index}>{node.value}</span>;
    }
  });
}

function Block({ block }: { block: LegalBlock }) {
  switch (block.type) {
    case "h1":
      return (
        <h1 className="rm-reader-title">
          <Inline nodes={block.text} />
        </h1>
      );
    case "h2":
      return (
        <h2>
          <Inline nodes={block.text} />
        </h2>
      );
    case "h3":
      return (
        <h3>
          <Inline nodes={block.text} />
        </h3>
      );
    case "p":
      return (
        <p>
          <Inline nodes={block.text} />
        </p>
      );
    case "ul":
      return (
        <ul>
          {block.items.map((item, index) => (
            <li key={index}>
              <Inline nodes={item} />
            </li>
          ))}
        </ul>
      );
    case "ol":
      return (
        <ol>
          {block.items.map((item, index) => (
            <li key={index}>
              <Inline nodes={item} />
            </li>
          ))}
        </ol>
      );
    case "quote":
      return (
        <blockquote>
          <Inline nodes={block.text} />
        </blockquote>
      );
    case "table":
      return (
        <div className="rm-table-wrap">
          <table className="rm-table">
            <thead>
              <tr>
                {block.headers.map((cell, index) => (
                  <th key={index} scope="col">
                    <Inline nodes={cell} />
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {block.rows.map((row, rowIndex) => (
                <tr key={rowIndex}>
                  {row.map((cell, cellIndex) => (
                    <td key={cellIndex}>
                      <Inline nodes={cell} />
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      );
    case "hr":
      return <hr />;
  }
}

export function LegalBody({ blocks }: { blocks: LegalBlock[] }) {
  return (
    <div className="rm-reader-copy">
      {blocks.map((block, index) => (
        <div className="rm-reader-block" data-legal-block={index} key={index}>
          <Block block={block} />
        </div>
      ))}
    </div>
  );
}

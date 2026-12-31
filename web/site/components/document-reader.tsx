"use client";

import { useEffect, useRef, useState, type ReactNode, type RefObject } from "react";

export type ReaderLabels = {
  toolbar: string;
  previous: string;
  next: string;
  page: string;
  of: string;
  zoomIn: string;
  zoomOut: string;
  fitWidth: string;
  fitPage: string;
  search: string;
  searchPlaceholder: string;
  noMatch: string;
};

const MIN_ZOOM = 0.75;
const MAX_ZOOM = 1.5;
const ZOOM_STEP = 0.1;

function samePages(current: number[][] | null, next: number[][]): boolean {
  if (!current || current.length !== next.length) {
    return false;
  }
  return current.every(
    (group, index) =>
      group.length === next[index].length && group.every((value, offset) => value === next[index][offset]),
  );
}

function paginate(heights: number[], pageHeight: number): number[][] {
  const pages: number[][] = [];
  let current: number[] = [];
  let used = 0;

  heights.forEach((height, index) => {
    if (current.length > 0 && used + height > pageHeight) {
      pages.push(current);
      current = [index];
      used = height;
      return;
    }
    current.push(index);
    used += height;
  });

  if (current.length > 0) {
    pages.push(current);
  }
  return pages.length > 0 ? pages : [[]];
}

export function DocumentReader({
  labels,
  children,
}: {
  labels: ReaderLabels;
  children: ReactNode;
}) {
  const stageRef = useRef<HTMLDivElement>(null);
  const measureRef = useRef<HTMLDivElement>(null);
  const [page, setPage] = useState(0);
  const [pages, setPages] = useState<number[][] | null>(null);
  const [zoom, setZoom] = useState(1);
  const [fitWidth, setFitWidth] = useState(true);
  const [query, setQuery] = useState("");
  const [matchNote, setMatchNote] = useState("");

  const pageCount = pages?.length ?? 1;

  useEffect(() => {
    const measure = () => {
      const stage = stageRef.current;
      const source = measureRef.current;
      if (!stage || !source) {
        return;
      }
      const blocks = [...source.querySelectorAll<HTMLElement>("[data-legal-block]")];
      const pageHeight = Math.max(640, Math.round(stage.clientHeight - 48));
      const next = paginate(
        blocks.map((block) => block.getBoundingClientRect().height),
        pageHeight,
      );
      setPages((current) => (samePages(current, next) ? current : next));
      setPage((current) => Math.min(current, next.length - 1));
    };

    const frame = window.requestAnimationFrame(measure);
    const observer = new ResizeObserver(measure);
    if (stageRef.current) {
      observer.observe(stageRef.current);
    }
    window.addEventListener("resize", measure);
    return () => {
      window.cancelAnimationFrame(frame);
      observer.disconnect();
      window.removeEventListener("resize", measure);
    };
  }, [fitWidth, zoom, pages]);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null;
      if (target && (target.tagName === "INPUT" || target.tagName === "TEXTAREA")) {
        return;
      }
      if (event.key === "ArrowRight" || event.key === "PageDown") {
        setPage((current) => Math.min(pageCount - 1, current + 1));
      }
      if (event.key === "ArrowLeft" || event.key === "PageUp") {
        setPage((current) => Math.max(0, current - 1));
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [pageCount]);

  const search = () => {
    const needle = query.trim().toLowerCase();
    if (!needle || !pages || !measureRef.current) {
      setMatchNote("");
      return;
    }
    const blocks = [...measureRef.current.querySelectorAll<HTMLElement>("[data-legal-block]")];
    const found = pages.findIndex((group) =>
      group.some((index) => blocks[index]?.textContent?.toLowerCase().includes(needle)),
    );
    if (found === -1) {
      setMatchNote(labels.noMatch);
      return;
    }
    setMatchNote("");
    setPage(found);
  };

  return (
    <section className="rm-reader" aria-label={labels.toolbar}>
      <div className="rm-reader-toolbar" role="toolbar" aria-label={labels.toolbar}>
        <button type="button" onClick={() => setPage((current) => Math.max(0, current - 1))} disabled={page === 0}>
          {labels.previous}
        </button>
        <p className="rm-reader-page">
          <span>{labels.page}</span>
          <input
            type="number"
            min={1}
            max={pageCount}
            value={page + 1}
            aria-label={labels.page}
            onChange={(event) => {
              const next = Number(event.target.value);
              if (Number.isFinite(next)) {
                setPage(Math.min(pageCount, Math.max(1, next)) - 1);
              }
            }}
          />
          <span>
            {labels.of} {pageCount}
          </span>
        </p>
        <button
          type="button"
          onClick={() => setPage((current) => Math.min(pageCount - 1, current + 1))}
          disabled={page >= pageCount - 1}
        >
          {labels.next}
        </button>
        <span className="rm-reader-rule" aria-hidden="true" />
        <button type="button" onClick={() => setZoom((value) => Math.max(MIN_ZOOM, Number((value - ZOOM_STEP).toFixed(2))))}>
          {labels.zoomOut}
        </button>
        <span className="rm-reader-zoom">{Math.round(zoom * 100)}%</span>
        <button type="button" onClick={() => setZoom((value) => Math.min(MAX_ZOOM, Number((value + ZOOM_STEP).toFixed(2))))}>
          {labels.zoomIn}
        </button>
        <button type="button" aria-pressed={fitWidth} onClick={() => setFitWidth((value) => !value)}>
          {fitWidth ? labels.fitPage : labels.fitWidth}
        </button>
        <form
          className="rm-reader-search"
          onSubmit={(event) => {
            event.preventDefault();
            search();
          }}
        >
          <label>
            <span className="rm-sr-only">{labels.search}</span>
            <input
              type="search"
              value={query}
              placeholder={labels.searchPlaceholder}
              onChange={(event) => setQuery(event.target.value)}
            />
          </label>
        </form>
        {matchNote ? <p className="rm-reader-match">{matchNote}</p> : null}
      </div>

      <div className="rm-reader-stage" ref={stageRef} data-fit={fitWidth ? "width" : "page"}>
        {pages ? (
          <div className="rm-reader-measure" ref={measureRef} aria-hidden="true">
            {children}
          </div>
        ) : null}
        <article className="rm-reader-sheet" style={{ transform: `scale(${zoom})` }}>
          {pages ? (
            pages.map((group, pageIndex) => (
              <div key={pageIndex} hidden={pageIndex !== page} className="rm-reader-page-body">
                <PagedCopy source={measureRef} indexes={group} />
              </div>
            ))
          ) : (
            <div ref={measureRef}>{children}</div>
          )}
        </article>
      </div>
    </section>
  );
}

function PagedCopy({
  source,
  indexes,
}: {
  source: RefObject<HTMLDivElement | null>;
  indexes: number[];
}) {
  const [html, setHtml] = useState("");

  useEffect(() => {
    const root = source.current;
    if (!root) {
      return;
    }
    const blocks = [...root.querySelectorAll<HTMLElement>("[data-legal-block]")];
    setHtml(indexes.map((index) => blocks[index]?.outerHTML ?? "").join(""));
  }, [indexes, source]);

  return <div className="rm-reader-copy" dangerouslySetInnerHTML={{ __html: html }} />;
}

"use client";

import { useEffect, useRef, useState, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { DeleteDocument, DocumentEditor, type VersionDetail } from "./document-editor";

export function DocumentActions({
  documentId,
  country,
  documentType,
  mrzFormat,
  enabled,
  version,
}: {
  documentId: string;
  country: string;
  documentType: string;
  mrzFormat: string;
  enabled: boolean;
  version: VersionDetail;
}) {
  const edit = useDrawer();
  const remove = useDrawer();

  return (
    <>
      <div className="rm-page-head-actions">
        <button type="button" onClick={edit.open}>
          Modifier
        </button>
        <button type="button" data-variant="danger" onClick={remove.open}>
          Supprimer
        </button>
      </div>
      {edit.mounted ? (
        <ActionDrawer
          dialogRef={edit.dialogRef}
          titleId="document-edit-title"
          title="Modifier"
          wide
          onClose={edit.close}
        >
          <DocumentEditor
            key={edit.generation}
            documentId={documentId}
            country={country}
            documentType={documentType}
            mrzFormat={mrzFormat}
            enabled={enabled}
            version={version}
            onDone={edit.close}
          />
        </ActionDrawer>
      ) : null}
      {remove.mounted ? (
        <ActionDrawer dialogRef={remove.dialogRef} titleId="document-delete-title" title="Supprimer" onClose={remove.close}>
          <DeleteDocument key={remove.generation} documentId={documentId} onDone={remove.close} />
        </ActionDrawer>
      ) : null}
    </>
  );
}

function useDrawer() {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [mounted, setMounted] = useState(false);
  const [generation, setGeneration] = useState(0);

  useEffect(() => {
    setMounted(true);
  }, []);

  function open() {
    setGeneration((value) => value + 1);
    window.requestAnimationFrame(() => {
      const dialog = dialogRef.current;
      if (dialog && !dialog.open) {
        dialog.showModal();
      }
    });
  }

  function close() {
    dialogRef.current?.close();
  }

  return { dialogRef, mounted, generation, open, close };
}

function ActionDrawer({
  dialogRef,
  titleId,
  title,
  wide,
  onClose,
  children,
}: {
  dialogRef: RefObject<HTMLDialogElement | null>;
  titleId: string;
  title: string;
  wide?: boolean;
  onClose: () => void;
  children: ReactNode;
}) {
  return createPortal(
    <dialog
      ref={dialogRef}
      className={wide ? "rm-drawer rm-drawer-wide" : "rm-drawer"}
      aria-labelledby={titleId}
      onPointerDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div className="rm-drawer-head">
        <div>
          <p className="rm-drawer-kicker">Catalogue</p>
          <h2 id={titleId}>{title}</h2>
        </div>
        <button type="button" className="rm-dialog-close" aria-label="Fermer" onClick={onClose}>
          <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
            <path d="M3 3l8 8M11 3l-8 8" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          </svg>
        </button>
      </div>
      <div className="rm-drawer-body">{children}</div>
    </dialog>,
    document.body,
  );
}

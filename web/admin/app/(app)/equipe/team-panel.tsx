"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { StatusBadge } from "@/brand";
import type { StaffMember, StaffTeam } from "../../../lib/api";
import { roleLabel } from "../../../lib/role";
import { RequiredMark } from "../../../components/required-mark";
import { changeStaffRoleAction, inviteStaffAction, removeStaffAction } from "./actions";

const ROLES = ["support", "conformite", "administrateur"] as const;

const COPY: Record<string, string> = {
  forbidden: "Seul un administrateur peut modifier l’équipe.",
  last_administrator: "Le dernier administrateur ne peut pas être retiré ni changer de rôle.",
  already_member: "Un compte existe déjà pour cet e-mail.",
  not_active: "Ce compte est déjà retiré.",
  validation_error: "Vérifiez l’e-mail et le rôle.",
  not_found: "Compte introuvable.",
};

function when(value: string | null): string {
  if (!value) {
    return "—";
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "short",
    timeStyle: "short",
    timeZone: "UTC",
  }).format(date);
}

function initial(email: string): string {
  return email.trim().charAt(0).toUpperCase() || "A";
}

function message(code: string): string {
  return COPY[code] ?? "Service indisponible.";
}

export function TeamPanel({
  team,
  canManage,
  currentEmail,
}: {
  team: StaffTeam;
  canManage: boolean;
  currentEmail: string;
}) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState<string | null>(null);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const dialogRef = useRef<HTMLDialogElement>(null);
  const activeAdmins = team.members.filter(
    (member) => member.role === "administrateur" && member.status === "active",
  ).length;
  const selected = team.members.find((member) => member.id === selectedId) ?? null;

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) {
      return;
    }
    if (!selected) {
      if (dialog.open) {
        dialog.close();
      }
      return;
    }
    if (!dialog.open) {
      dialog.showModal();
    }
  }, [selected]);

  async function run(key: string, action: () => Promise<{ ok: true } | { ok: false; code: string }>) {
    setPending(key);
    setError(null);
    const result = await action();
    setPending(null);
    if (!result.ok) {
      setError(message(result.code));
      return;
    }
    router.refresh();
  }

  function openMember(member: StaffMember) {
    setSelectedId(member.id);
  }

  function closeMember() {
    dialogRef.current?.close();
  }

  return (
    <>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <section className="rm-section">
        <h2>Membres</h2>
        <div className="rm-table-wrap">
          <table className="rm-table">
            <thead>
              <tr>
                <th>E-mail</th>
                <th>Rôle</th>
                <th>État</th>
                <th>Dernière activité</th>
                {canManage ? <th>Action</th> : null}
              </tr>
            </thead>
            <tbody>
              {team.members.map((member) => {
                const inactive = member.status !== "active";
                const lastAdmin =
                  member.role === "administrateur" && member.status === "active" && activeAdmins <= 1;
                const canEditRole = canManage && !inactive && !lastAdmin;
                const canRemove = canManage && !inactive && !lastAdmin;
                return (
                  <tr
                    key={member.id}
                    className="rm-table-row"
                    tabIndex={0}
                    aria-haspopup="dialog"
                    aria-selected={selectedId === member.id}
                    aria-label={member.email}
                    onClick={(event) => {
                      if (isInteractiveTarget(event.target)) {
                        return;
                      }
                      openMember(member);
                    }}
                    onKeyDown={(event) => {
                      if (event.target !== event.currentTarget) {
                        return;
                      }
                      if (event.key === "Enter" || event.key === " ") {
                        event.preventDefault();
                        openMember(member);
                      }
                    }}
                  >
                    <td>{member.email}</td>
                    <td>
                      {canEditRole ? (
                        <select
                          aria-label={`Rôle de ${member.email}`}
                          value={member.role}
                          disabled={pending === `role:${member.id}`}
                          onChange={(event) => {
                            const next = event.target.value;
                            void run(`role:${member.id}`, () => changeStaffRoleAction(member.id, next));
                          }}
                        >
                          {ROLES.map((role) => (
                            <option key={role} value={role}>
                              {roleLabel(role)}
                            </option>
                          ))}
                        </select>
                      ) : (
                        roleLabel(member.role)
                      )}
                    </td>
                    <td>
                      <StatusBadge
                        label={inactive ? "Retiré" : "Actif"}
                        tone={inactive ? "warning" : "success"}
                      />
                    </td>
                    <td>{when(member.last_seen_at)}</td>
                    {canManage ? (
                      <td>
                        {canRemove ? (
                          <div className="rm-table-actions">
                            <button
                              type="button"
                              data-variant="danger"
                              disabled={pending === `remove:${member.id}`}
                              onClick={() => {
                                if (!window.confirm(`Retirer ${member.email} de l’équipe ?`)) {
                                  return;
                                }
                                void run(`remove:${member.id}`, () => removeStaffAction(member.id));
                              }}
                            >
                              {pending === `remove:${member.id}` ? "Retrait…" : "Retirer"}
                            </button>
                          </div>
                        ) : (
                          "—"
                        )}
                      </td>
                    ) : null}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </section>
      <section className="rm-section">
        <div className="rm-section-head">
          <h2>Invitations</h2>
          {canManage ? <InviteButton /> : null}
        </div>
        {team.invites.length === 0 ? (
          <div className="rm-empty">
            <p>Aucune invitation en cours.</p>
          </div>
        ) : (
          <div className="rm-table-wrap">
            <table className="rm-table">
              <thead>
                <tr>
                  <th>E-mail</th>
                  <th>Rôle</th>
                  <th>Expire le</th>
                </tr>
              </thead>
              <tbody>
                {team.invites.map((invite) => (
                  <tr key={invite.id}>
                    <td>{invite.email}</td>
                    <td>{roleLabel(invite.role)}</td>
                    <td>{when(invite.expires_at)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      <dialog
        ref={dialogRef}
        className="rm-dialog"
        aria-labelledby="member-profile-title"
        onClose={() => setSelectedId(null)}
        onClick={(event) => {
          if (event.target === event.currentTarget) {
            closeMember();
          }
        }}
      >
        {selected ? (
          <MemberProfile
            member={selected}
            self={selected.email === currentEmail}
            onClose={closeMember}
          />
        ) : null}
      </dialog>
    </>
  );
}

function InviteButton() {
  const router = useRouter();
  const dialogRef = useRef<HTMLDialogElement>(null);
  const formRef = useRef<HTMLFormElement>(null);
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  function openDialog() {
    setError(null);
    formRef.current?.reset();
    dialogRef.current?.showModal();
    formRef.current?.querySelector<HTMLInputElement>("input[name='email']")?.focus();
  }

  function closeDialog() {
    dialogRef.current?.close();
  }

  async function onSubmit(formData: FormData) {
    setPending(true);
    setError(null);
    const result = await inviteStaffAction(formData);
    setPending(false);
    if (!result.ok) {
      setError(message(result.code));
      return;
    }
    closeDialog();
    router.refresh();
  }

  return (
    <>
      <button type="button" onClick={openDialog}>
        Inviter
      </button>
      <dialog
        ref={dialogRef}
        className="rm-dialog"
        aria-labelledby="invite-dialog-title"
        onClick={(event) => {
          if (event.target === event.currentTarget) {
            closeDialog();
          }
        }}
        onClose={() => setError(null)}
      >
        <div className="rm-dialog-head">
          <h2 id="invite-dialog-title">Inviter un membre</h2>
          <button type="button" className="rm-dialog-close" aria-label="Fermer" onClick={closeDialog}>
            <CloseIcon />
          </button>
        </div>
        <form ref={formRef} action={onSubmit} className="rm-form">
          <label>
            <span>
              E-mail
              <RequiredMark />
            </span>
            <input name="email" type="email" required maxLength={255} autoComplete="off" />
          </label>
          <label>
            <span>
              Rôle
              <RequiredMark />
            </span>
            <select name="role" defaultValue="support">
              {ROLES.map((role) => (
                <option key={role} value={role}>
                  {roleLabel(role)}
                </option>
              ))}
            </select>
          </label>
          {error ? (
            <p role="alert" className="rm-alert">
              {error}
            </p>
          ) : null}
          <div className="rm-actions">
            <button type="submit" disabled={pending}>
              {pending ? "Invitation…" : "Inviter"}
            </button>
            <button type="button" data-variant="secondary" onClick={closeDialog}>
              Annuler
            </button>
          </div>
        </form>
      </dialog>
    </>
  );
}

function MemberProfile({
  member,
  self,
  onClose,
}: {
  member: StaffMember;
  self: boolean;
  onClose: () => void;
}) {
  const inactive = member.status !== "active";
  const role = roleLabel(member.role);

  return (
    <>
      <div className="rm-dialog-head">
        <h2 id="member-profile-title">Profil du membre</h2>
        <button type="button" className="rm-dialog-close" aria-label="Fermer" onClick={onClose}>
          <CloseIcon />
        </button>
      </div>
      <article className="rm-account-hero">
        <span className="rm-shell-initial rm-account-avatar" aria-hidden="true">
          {initial(member.email)}
        </span>
        <div className="rm-account-hero-body">
          <p className="rm-account-name">{member.email}</p>
          <p className="rm-account-hero-tags">
            <StatusBadge label={role} tone="info" />
            <StatusBadge label={inactive ? "Retiré" : "Actif"} tone={inactive ? "warning" : "success"} />
            {self ? <StatusBadge label="Vous" tone="neutral" /> : null}
          </p>
        </div>
      </article>
      <div className="rm-details">
        <div>
          <span>E-mail</span>
          <strong>{member.email}</strong>
        </div>
        <div>
          <span>Rôle</span>
          <strong>{role}</strong>
        </div>
        <div>
          <span>État</span>
          <strong>{inactive ? "Retiré" : "Actif"}</strong>
        </div>
        <div>
          <span>Dernière activité</span>
          <strong>{when(member.last_seen_at)}</strong>
        </div>
        <div>
          <span>Membre depuis</span>
          <strong>{when(member.created_at)}</strong>
        </div>
      </div>
    </>
  );
}

function CloseIcon() {
  return (
    <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
      <path
        d="M3 3l8 8M11 3l-8 8"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
      />
    </svg>
  );
}

function isInteractiveTarget(target: EventTarget | null): boolean {
  return target instanceof Element && Boolean(target.closest("button, select, option, a, input, textarea, label"));
}

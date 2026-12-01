"use client";

import { logoutAction } from "../app/(auth)/actions";
import { NavIcon } from "./nav-icon";

export function LogoutButton() {
  return (
    <form action={logoutAction}>
      <button type="submit" data-variant="secondary" className="rm-logout" aria-label="Se déconnecter">
        <NavIcon name="logout" />
        <span>Se déconnecter</span>
      </button>
    </form>
  );
}

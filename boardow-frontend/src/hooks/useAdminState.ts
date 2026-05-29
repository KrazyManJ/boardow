"use client";

import { useSession } from "next-auth/react";

export const useAdminState = () => {
  const { data: session } = useSession();

  return Boolean(session?.isAdmin);
};
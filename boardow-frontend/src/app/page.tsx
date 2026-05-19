"use client";

import { useFederatedLogout } from "@/hooks/useFederatedLogout";
import { signIn, useSession } from "next-auth/react";

export default function Home() {
  const { data: session } = useSession();
  const signOut = useFederatedLogout();

  return (    
    <div className="flex justify-between">
      <button onClick={() => signIn("keycloak")} className="p-2 bg-amber-300">Login</button>
      { session && <span>{session.user.name}</span>}
      <button className="bg-red-400 p-4 py-1" onClick={() => signOut()}>Logout</button>
    </div>
  );
}

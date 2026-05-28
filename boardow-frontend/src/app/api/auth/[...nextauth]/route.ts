import NextAuth, { NextAuthOptions } from "next-auth";
import KeycloakProvider from "next-auth/providers/keycloak";
import type { JWT } from "next-auth/jwt";

type KeycloakTokenPayload = {
    realm_access?: {
        roles?: string[];
    };
    resource_access?: Record<
        string,
        {
            roles?: string[];
        }
    >;
};

type KeycloakAccount = {
    access_token?: string;
    refresh_token?: string;
    id_token?: string;
    expires_at?: number;
    expires_in?: number;
};

const ADMIN_ROLE = "admin";

function parseBase64UrlJson<T>(value: string): T | null {
    try {
        const padded = value.replace(/-/g, "+").replace(/_/g, "/");
        const normalized = padded.padEnd(Math.ceil(padded.length / 4) * 4, "=");
        return JSON.parse(Buffer.from(normalized, "base64").toString("utf8")) as T;
    } catch {
        return null;
    }
}

function getKeycloakRoles(accessToken?: string): string[] {
    if (!accessToken) {
        return [];
    }

    const payload = accessToken.split(".")[1];
    if (!payload) {
        return [];
    }

    const decoded = parseBase64UrlJson<KeycloakTokenPayload>(payload);
    if (!decoded) {
        return [];
    }

    const roles = new Set<string>();

    decoded.realm_access?.roles?.forEach((role) => roles.add(role));
    Object.values(decoded.resource_access ?? {}).forEach((resource) => {
        resource.roles?.forEach((role) => roles.add(role));
    });

    return [...roles];
}

function isAdminRole(roles: string[]): boolean {
    return roles.some((role) => role.toLowerCase() === ADMIN_ROLE);
}

export const authOptions: NextAuthOptions = {
    providers: [
        KeycloakProvider({
            clientId: process.env.KEYCLOAK_CLIENT_ID!,
            clientSecret: process.env.KEYCLOAK_CLIENT_SECRET!,
            issuer: process.env.KEYCLOAK_ISSUER!,
        }),
    ],
    secret: process.env.NEXTAUTH_SECRET,
    callbacks: {
        async jwt({ token, account }) {
                // On initial sign in, persist tokens and expiry info
                if (account) {
                    const keycloakAccount = account as KeycloakAccount;
                    const accessToken = keycloakAccount.access_token;
                    const roles = getKeycloakRoles(accessToken);

                    token.accessToken = accessToken;
                    token.refreshToken = keycloakAccount.refresh_token;
                    token.roles = roles;
                    token.isAdmin = isAdminRole(roles);
                    // account.expires_at is seconds since epoch sometimes; account.expires_in is TTL in seconds
                    if (keycloakAccount.expires_at) {
                        token.accessTokenExpires = keycloakAccount.expires_at * 1000;
                    } else if (keycloakAccount.expires_in) {
                        token.accessTokenExpires = Date.now() + keycloakAccount.expires_in * 1000;
                    } else {
                        token.accessTokenExpires = Date.now() + 60 * 60 * 1000;
                    }
                    token.id = token.sub;
                    token.idToken = keycloakAccount.id_token;
                    return token;
                }

                // If access token not expired, return it
                if (token.accessTokenExpires && Date.now() < token.accessTokenExpires) {
                    return token;
                }

                // Access token expired -> try to refresh
                async function refreshAccessToken(oldToken: JWT) {
                    try {
                        if (!oldToken.refreshToken) {
                            throw new Error('Missing refresh token');
                        }

                        const params = new URLSearchParams();
                        params.append('grant_type', 'refresh_token');
                        params.append('refresh_token', oldToken.refreshToken);
                        params.append('client_id', process.env.KEYCLOAK_CLIENT_ID!);
                        if (process.env.KEYCLOAK_CLIENT_SECRET) params.append('client_secret', process.env.KEYCLOAK_CLIENT_SECRET!);

                        const tokenUrl = `${process.env.KEYCLOAK_ISSUER}/protocol/openid-connect/token`;
                        const res = await fetch(tokenUrl, { method: 'POST', body: params });
                        if (!res.ok) {
                            throw new Error('Failed to refresh access token');
                        }
                        const refreshed = await res.json();
                                                const roles = getKeycloakRoles(refreshed.access_token);

                        const newToken: JWT = { ...oldToken };
                        newToken.accessToken = refreshed.access_token;
                        if (refreshed.refresh_token) newToken.refreshToken = refreshed.refresh_token;
                        newToken.accessTokenExpires = Date.now() + (refreshed.expires_in || 3600) * 1000;
                                                newToken.roles = roles;
                                                newToken.isAdmin = isAdminRole(roles);
                        return newToken;
                    } catch {
                        return { ...oldToken, error: 'RefreshAccessTokenError' };
                    }
                }

                // Attempt refresh
                return await refreshAccessToken(token as JWT);
        },
        async session({ session, token }) {
            session.accessToken = token.accessToken;
            session.roles = token.roles ?? [];
            session.isAdmin = Boolean(token.isAdmin);
            if (session.user) {
                session.user.id = token.id;
            }
            session.idToken = token.idToken as string;
            return session;
        },
    },
};

const handler = NextAuth(authOptions);

export { handler as GET, handler as POST };
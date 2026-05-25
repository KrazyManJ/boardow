import NextAuth, { NextAuthOptions } from "next-auth";
import KeycloakProvider from "next-auth/providers/keycloak";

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
                    token.accessToken = account.access_token;
                    token.refreshToken = account.refresh_token;
                    // account.expires_at is seconds since epoch sometimes; account.expires_in is TTL in seconds
                    if ((account as any).expires_at) {
                        token.accessTokenExpires = (account as any).expires_at * 1000;
                    } else if ((account as any).expires_in) {
                        token.accessTokenExpires = Date.now() + (account as any).expires_in * 1000;
                    } else {
                        token.accessTokenExpires = Date.now() + 60 * 60 * 1000;
                    }
                    token.id = token.sub;
                    token.idToken = account.id_token;
                    return token;
                }

                // If access token not expired, return it
                if (token.accessTokenExpires && Date.now() < (token as any).accessTokenExpires) {
                    return token;
                }

                // Access token expired -> try to refresh
                async function refreshAccessToken(oldToken: any) {
                    try {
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

                        const newToken: any = { ...oldToken };
                        newToken.accessToken = refreshed.access_token;
                        if (refreshed.refresh_token) newToken.refreshToken = refreshed.refresh_token;
                        newToken.accessTokenExpires = Date.now() + (refreshed.expires_in || 3600) * 1000;
                        return newToken;
                    } catch (error) {
                        return { ...oldToken, error: 'RefreshAccessTokenError' };
                    }
                }

                // Attempt refresh
                return await refreshAccessToken(token as any);
        },
        async session({ session, token }) {
            session.accessToken = token.accessToken;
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
import { DefaultSession } from "next-auth"

declare module "next-auth" {
  interface Session {
    accessToken?: string
    idToken?: string
    roles?: string[]
    isAdmin?: boolean
    user: {
      id?: string
      idToken?: string
    } & DefaultSession["user"]
  }
}

declare module "next-auth/jwt" {
  interface JWT {
    accessToken?: string
    refreshToken?: string
    id?: string
    idToken?: string
    roles?: string[]
    isAdmin?: boolean
    accessTokenExpires?: number
  }
}
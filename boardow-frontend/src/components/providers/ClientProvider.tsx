"use client";

import { SessionProvider } from 'next-auth/react'
import { ReactNode } from 'react'
import { CartProvider } from '@/components/providers/CartProvider'


export const ClientProvider = ({ children }: { children: ReactNode }) => {
  return (
    <SessionProvider>
      <CartProvider>
        {children}
      </CartProvider>
    </SessionProvider>
  )
}
"use client";

import React, { createContext, useContext, useEffect, useState } from "react";

type CartItem = {
  inventoryId: number;
  boardGameId: number;
  name: string;
  quantity: number;
  pricePerPiecePerDay: number;
  maxStock?: number;
};

type CartContextValue = {
  items: CartItem[];
  returnDate?: string;
  addItem: (item: Omit<CartItem, "quantity"> & { quantity?: number; maxStock?: number }) => boolean;
  removeItem: (inventoryId: number) => void;
  updateQuantity: (inventoryId: number, quantity: number) => void;
  clear: () => void;
  setReturnDate: (d: string) => void;
  totalItems: number;
  totalDue: number;
};

const CartContext = createContext<CartContextValue | undefined>(undefined);

const STORAGE_KEY = "boardow_cart_v1";

export const CartProvider = ({ children }: { children: React.ReactNode }) => {
  const [items, setItems] = useState<CartItem[]>([]);
  const [returnDate, setReturnDateState] = useState<string | undefined>(undefined);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed.items)) setItems(parsed.items);
        if (parsed.returnDate) setReturnDateState(parsed.returnDate);
      }
    } catch (e) {
      // ignore
    }
  }, []);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ items, returnDate }));
    } catch (e) {
      // ignore
    }
  }, [items, returnDate]);

  const addItem = (incoming: Omit<CartItem, "quantity"> & { quantity?: number; maxStock?: number }) => {
    let added = false;
    setItems((prev) => {
      const q = incoming.quantity ?? 1;
      const existing = prev.find((p) => p.inventoryId === incoming.inventoryId);
      if (existing) {
        const allowed = existing.maxStock ?? incoming.maxStock ?? Infinity;
        if (existing.quantity >= (allowed as number)) {
          added = false;
          return prev;
        }
        const newQty = Math.min(existing.quantity + q, allowed as number);
        added = newQty > existing.quantity;
        return prev.map((p) => (p.inventoryId === incoming.inventoryId ? { ...p, quantity: newQty } : p));
      }
      const initialQty = Math.min(q, incoming.maxStock ?? q);
      added = initialQty > 0;
      return [...prev, { ...incoming, quantity: initialQty }];
    });
    return added;
  };

  const removeItem = (inventoryId: number) => setItems((prev) => prev.filter((p) => p.inventoryId !== inventoryId));

  const updateQuantity = (inventoryId: number, quantity: number) => {
    setItems((prev) =>
      prev.map((p) => {
        if (p.inventoryId !== inventoryId) return p;
        const max = p.maxStock ?? Infinity;
        const q = Math.max(0, Math.min(quantity, max as number));
        return { ...p, quantity: q };
      })
    );
  };

  const clear = () => setItems([]);

  const setReturnDate = (d: string) => setReturnDateState(d);

  const totalItems = items.reduce((s, i) => s + i.quantity, 0);
  const totalDue = items.reduce((s, i) => s + i.quantity * i.pricePerPiecePerDay * 1, 0);

  return (
    <CartContext.Provider value={{ items, returnDate, addItem, removeItem, updateQuantity, clear, setReturnDate, totalItems, totalDue }}>
      {children}
    </CartContext.Provider>
  );
};

export const useCart = () => {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error("useCart must be used within CartProvider");
  return ctx;
};

export type { CartItem };

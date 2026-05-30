"use client";

import React, { useEffect } from "react";

type Props = {
  open: boolean;
  message: string;
  duration?: number;
  onClose?: () => void;
};

const Toast: React.FC<Props> = ({ open, message, duration = 2500, onClose }) => {
  useEffect(() => {
    if (!open) return;
    const t = setTimeout(() => onClose && onClose(), duration);
    return () => clearTimeout(t);
  }, [open, duration, onClose]);

  if (!open) return null;

  return (
    <div className="fixed right-4 top-6 z-50">
      <div
        role="status"
        aria-live="polite"
        className="flex items-center gap-3 max-w-md rounded-2xl bg-amber-300 text-slate-900 px-4 py-3 shadow-lg ring-1 ring-slate-200 transform transition-all duration-200"
      >
        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 flex-shrink-0" viewBox="0 0 24 24" fill="none" stroke="currentColor">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="1.5" d="M3 3h2l.4 2M7 13h10l4-8H5.4" />
          <circle cx="10" cy="19" r="1" />
          <circle cx="18" cy="19" r="1" />
        </svg>
        <div className="text-sm font-medium truncate">{message}</div>
      </div>
    </div>
  );
};

export default Toast;

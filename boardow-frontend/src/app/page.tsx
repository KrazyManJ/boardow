"use client";

import { useEffect } from "react";


export default function Home() {
  
  useEffect(() => {
    console.log("Ahoj")
  }, [])

  return (
    <div className="bg-black h-screen text-white p-4 text-2xl">Boardow</div>
  );
}

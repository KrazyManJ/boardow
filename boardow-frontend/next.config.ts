import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  async rewrites() {
    return [
      {
        source: "/api/proxy/:path*",
        destination: "http://localhost:8081/:path*", // Proxy to Backend
      },
    ];
  },
};



export default nextConfig;

import type { NextConfig } from "next";
import { readFileSync } from "node:fs";
import pkg from "./package.json";

// Written by scripts/generate-sw.mjs (predev/prebuild) just before this runs.
const build = (() => {
  try {
    return JSON.parse(readFileSync("./public/version.json", "utf8")).build ?? "";
  } catch {
    return "";
  }
})();

const nextConfig: NextConfig = {
  images: {
    unoptimized: true,
  },
  env: {
    NEXT_PUBLIC_APP_VERSION: pkg.version,
    NEXT_PUBLIC_BUILD_ID: build,
  },
};

export default nextConfig;

#!/usr/bin/env bash
# Start the AtlasPlan frontend (Vite dev server, proxies /api to the backend).
set -e
cd "$(dirname "$0")/frontend"
npm run dev

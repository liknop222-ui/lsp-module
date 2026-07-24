#!/usr/bin/env bash
cd "$(dirname "$0")" || exit 1
trap 'kill 0 2>/dev/null' INT TERM EXIT
npm run server:dev &
npm run dev -- --host 0.0.0.0

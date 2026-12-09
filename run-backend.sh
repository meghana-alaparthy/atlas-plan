#!/usr/bin/env bash
# Start the AtlasPlan backend (Spring Boot, H2 in-memory profile by default).
set -e
cd "$(dirname "$0")/backend"
mvn spring-boot:run

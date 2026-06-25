#!/bin/bash
cd "$(dirname "$0")"
set -a
source .env
set +a
exec /c/Users/86159/.maven/maven-3.9.15/bin/mvn spring-boot:run -q

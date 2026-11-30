#!/usr/bin/env bash
set -e

DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"

echo "================================================================="
echo " Starting AyurvedaCare Multi-Tenant E-Commerce Platform"
echo " IEEE-SRS-AYUR-2026-V1.0 Conforming Architecture"
echo " Backend: Spring Boot 3 + SQLite"
echo " Frontend: AngularJS Single-Page Application (Tailwind CSS)"
echo " Server Address: http://localhost:8080"
echo "================================================================="

cd "$DIR/backend"
../.tools/apache-maven-3.9.9/bin/mvn spring-boot:run -o

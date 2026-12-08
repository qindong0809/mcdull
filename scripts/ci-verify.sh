#!/usr/bin/env bash
set -euo pipefail

# 仓库内唯一验证入口：CI 与本地共用，避免"CI 绿、本地红"。
# 默认执行全量单测 + ArchUnit 架构守护 + JaCoCo 覆盖率报告；禁止在此写死 -DskipTests。
mvn -B clean verify "$@"

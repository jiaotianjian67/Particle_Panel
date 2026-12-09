#!/usr/bin/env bash
# Build ParticlePanel for Minecraft 26.1.2 (Fabric, Mojang official names).
# Requires the local Minecraft 26.1.2 installation and JDK 25 (bundled with the launcher).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
ROOTW="$(cygpath -w "$ROOT")"
JDK="${APPDATA}/.minecraft/runtime/java-runtime-epsilon/bin"
MC_HOME="E:/.minecraft"
MC_JAR="${MC_HOME}/versions/26.1.2/26.1.2.jar"
LIBS="${MC_HOME}/libraries"

if [ ! -x "${JDK}/javac.exe" ]; then
  echo "JDK 25 not found at ${JDK}" >&2
  exit 1
fi
if [ ! -f "${MC_JAR}" ]; then
  echo "Minecraft 26.1.2 jar not found at ${MC_JAR}" >&2
  exit 1
fi

CP="${MC_JAR}"
add() {
  if [ -f "$1" ]; then
    CP="${CP};$(cygpath -w "$1")"
  else
    echo "WARN: missing compile dependency $1" >&2
  fi
}

add "${LIBS}/net/fabricmc/fabric-loader/0.19.3/fabric-loader-0.19.3.jar"
add "${LIBS}/net/fabricmc/sponge-mixin/0.17.3+mixin.0.8.7/sponge-mixin-0.17.3+mixin.0.8.7.jar"
add "${LIBS}/org/lwjgl/lwjgl/3.4.1/lwjgl-3.4.1.jar"
add "${LIBS}/org/lwjgl/lwjgl-glfw/3.4.1/lwjgl-glfw-3.4.1.jar"
add "${LIBS}/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar"
add "${LIBS}/org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar"
add "${LIBS}/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar"
add "${LIBS}/com/mojang/datafixerupper/9.0.19/datafixerupper-9.0.19.jar"
add "${LIBS}/com/mojang/authlib/7.0.63/authlib-7.0.63.jar"
add "${LIBS}/org/joml/joml/1.10.8/joml-1.10.8.jar"
add "${LIBS}/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar"
add "${LIBS}/com/google/guava/guava/33.5.0-jre/guava-33.5.0-jre.jar"
add "${LIBS}/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar"
add "${LIBS}/it/unimi/dsi/fastutil/8.5.18/fastutil-8.5.18.jar"
add "${LIBS}/org/apache/commons/commons-lang3/3.19.0/commons-lang3-3.19.0.jar"
add "${LIBS}/io/netty/netty-buffer/4.2.7.Final/netty-buffer-4.2.7.Final.jar"
add "${LIBS}/io/netty/netty-common/4.2.7.Final/netty-common-4.2.7.Final.jar"
add "${ROOT}/libs/particleex.jar"
for jar in "${ROOT}"/libs/fabric-api/*.jar; do
  CP="${CP};$(cygpath -w "$jar")"
done

rm -rf "${ROOT}/out"
mkdir -p "${ROOT}/out/classes" "${ROOT}/dist"

cd "${ROOT}/src/main/java"
find . -name "*.java" > "${ROOT}/out/sources.txt"
echo "Compiling $(wc -l < "${ROOT}/out/sources.txt") source files..."
"${JDK}/javac.exe" -encoding UTF-8 --release 25 -proc:none -nowarn \
  -cp "${CP}" -d "${ROOTW}\\out\\classes" "@${ROOTW}\\out\\sources.txt"

cp -r "${ROOT}/src/main/resources/." "${ROOT}/out/classes/"
if [ -f "${ROOT}/LICENSE" ]; then
  cp "${ROOT}/LICENSE" "${ROOT}/out/classes/LICENSE"
fi

VERSION="2.0.0-beta.1+26.1.2"
JAR="${ROOTW}\\dist\\particlepanel-${VERSION}.jar"
"${JDK}/jar.exe" cf "${JAR}" -C "${ROOTW}\\out\\classes" .
echo "Built ${JAR}"

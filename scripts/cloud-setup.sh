#!/usr/bin/env bash
set -euo pipefail

JDK_RELEASE="jdk-25.0.5.1+2"
JDK_ARCHIVE="OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz"
JDK_SHA256="760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0"
CMDLINE_TOOLS_ARCHIVE="commandlinetools-linux-16111833_latest.zip"
CMDLINE_TOOLS_SHA1="e025545c62a8e64c7559119566a569fb1dec5f60"
ANDROID_PACKAGES=("platform-tools" "platforms;android-37.0" "build-tools;36.0.0" "build-tools;37.0.0")

JDK_DIR="${FUN_PHONE_JDK_DIR:-/opt/jdk-25}"
ANDROID_SDK_DIR="${FUN_PHONE_ANDROID_SDK_DIR:-/opt/android-sdk}"
PROFILE_SCRIPT="/etc/profile.d/fun-phone-android.sh"

log() {
    printf '[cloud-setup] %s\n' "$*"
}

download() {
    local url="$1"
    local target="$2"
    curl --fail --location --silent --show-error --retry 3 --retry-delay 2 --output "$target" "$url"
}

ensure_tools() {
    local missing=()
    local tool
    for tool in curl unzip tar sha256sum sha1sum; do
        command -v "$tool" >/dev/null 2>&1 || missing+=("$tool")
    done
    if ((${#missing[@]} > 0)); then
        log "Installing missing tools: ${missing[*]}"
        apt-get update -qq
        DEBIAN_FRONTEND=noninteractive apt-get install -y -qq curl unzip tar coreutils ca-certificates >/dev/null
    fi
}

install_jdk() {
    if [[ -x "$JDK_DIR/bin/java" ]] && grep -qF "JAVA_RUNTIME_VERSION=\"${JDK_RELEASE#jdk-}" "$JDK_DIR/release" 2>/dev/null; then
        log "JDK ${JDK_RELEASE} already installed in $JDK_DIR"
        return
    fi
    log "Installing Temurin ${JDK_RELEASE} in $JDK_DIR"
    local archive="$WORK_DIR/$JDK_ARCHIVE"
    download "https://github.com/adoptium/temurin25-binaries/releases/download/${JDK_RELEASE/+/%2B}/$JDK_ARCHIVE" "$archive"
    echo "$JDK_SHA256  $archive" | sha256sum --check --quiet
    rm -rf "$JDK_DIR"
    mkdir -p "$JDK_DIR"
    tar -xzf "$archive" -C "$JDK_DIR" --strip-components=1
}

use_system_truststore() {
    local system_store="/etc/ssl/certs/java/cacerts"
    if [[ -s "$system_store" ]]; then
        log "Using the system Java truststore"
        cp "$system_store" "$JDK_DIR/lib/security/cacerts"
    fi
}

install_android_sdk() {
    local sdkmanager="$ANDROID_SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
    if [[ ! -x "$sdkmanager" ]]; then
        log "Installing Android command-line tools in $ANDROID_SDK_DIR"
        local archive="$WORK_DIR/$CMDLINE_TOOLS_ARCHIVE"
        download "https://dl.google.com/android/repository/$CMDLINE_TOOLS_ARCHIVE" "$archive"
        echo "$CMDLINE_TOOLS_SHA1  $archive" | sha1sum --check --quiet
        rm -rf "$ANDROID_SDK_DIR/cmdline-tools"
        mkdir -p "$ANDROID_SDK_DIR/cmdline-tools"
        unzip -q "$archive" -d "$WORK_DIR/cmdline-tools"
        mv "$WORK_DIR/cmdline-tools/cmdline-tools" "$ANDROID_SDK_DIR/cmdline-tools/latest"
    fi
    log "Installing Android packages: ${ANDROID_PACKAGES[*]}"
    (yes || true) | JAVA_HOME="$JDK_DIR" "$sdkmanager" --sdk_root="$ANDROID_SDK_DIR" --licenses >/dev/null
    JAVA_HOME="$JDK_DIR" "$sdkmanager" --sdk_root="$ANDROID_SDK_DIR" "${ANDROID_PACKAGES[@]}" >/dev/null
    chmod -R a+rwX "$ANDROID_SDK_DIR"
}

set_gradle_java_home() {
    local home="$1"
    local properties="$home/.gradle/gradle.properties"
    mkdir -p "$home/.gradle"
    touch "$properties"
    sed -i '/^org\.gradle\.java\.home=/d' "$properties"
    echo "org.gradle.java.home=$JDK_DIR" >>"$properties"
    if [[ "$home" != "/root" ]]; then
        chown -R "$(stat -c '%u:%g' "$home")" "$home/.gradle"
    fi
}

export_environment() {
    log "Exporting JAVA_HOME and ANDROID_HOME"
    cat >"$PROFILE_SCRIPT" <<EOF
export JAVA_HOME="$JDK_DIR"
export ANDROID_HOME="$ANDROID_SDK_DIR"
export ANDROID_SDK_ROOT="$ANDROID_SDK_DIR"
export PATH="$JDK_DIR/bin:$ANDROID_SDK_DIR/cmdline-tools/latest/bin:$ANDROID_SDK_DIR/platform-tools:\$PATH"
EOF
    chmod 644 "$PROFILE_SCRIPT"

    if [[ -f /etc/bash.bashrc ]] && ! grep -qF "$PROFILE_SCRIPT" /etc/bash.bashrc; then
        echo "[ -r $PROFILE_SCRIPT ] && . $PROFILE_SCRIPT" >>/etc/bash.bashrc
    fi

    touch /etc/environment
    sed -i '/^\(JAVA_HOME\|ANDROID_HOME\|ANDROID_SDK_ROOT\)=/d' /etc/environment
    {
        echo "JAVA_HOME=$JDK_DIR"
        echo "ANDROID_HOME=$ANDROID_SDK_DIR"
        echo "ANDROID_SDK_ROOT=$ANDROID_SDK_DIR"
    } >>/etc/environment

    local home
    for home in /root /home/*; do
        [[ -d "$home" ]] && set_gradle_java_home "$home"
    done
}

main() {
    if [[ "$(uname -s)" != "Linux" || "$(uname -m)" != "x86_64" ]]; then
        log "This script targets the Linux x86_64 cloud VM; found $(uname -s) $(uname -m)."
        exit 1
    fi
    if [[ "$(id -u)" -ne 0 ]]; then
        log "Run this script as root."
        exit 1
    fi

    WORK_DIR="$(mktemp -d)"
    trap 'rm -rf "$WORK_DIR"' EXIT

    ensure_tools
    install_jdk
    use_system_truststore
    install_android_sdk
    export_environment

    log "$("$JDK_DIR/bin/java" -version 2>&1 | head -n 1)"
    log "Android SDK ready in $ANDROID_SDK_DIR"
}

main "$@"

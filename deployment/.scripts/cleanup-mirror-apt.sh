#!/bin/bash

# Mirror APT Cleanup (Container Side)
#
# Removes the mirror APT configuration and restores the Ubuntu sources that
# configure-mirror-apt.sh set aside. Safe to run when the configure step was skipped.
#
# Usage:
# ./cleanup-mirror-apt.sh

SET_ASIDE_DIR=/etc/apt/mirror-sources-original

restore_ubuntu_sources() {
    if [ -e "$SET_ASIDE_DIR/ubuntu.sources" ]; then
        mv -f "$SET_ASIDE_DIR/ubuntu.sources" /etc/apt/sources.list.d/ubuntu.sources
    fi
    if [ -e "$SET_ASIDE_DIR/sources.list" ]; then
        mv -f "$SET_ASIDE_DIR/sources.list" /etc/apt/sources.list
    fi
    rmdir "$SET_ASIDE_DIR" 2>/dev/null || true
}

cleanup_mirror_apt() {
    echo "Removing mirror APT configuration..."

    # Remove mirror source file
    rm -f /etc/apt/sources.list.d/00-mirror.sources

    # Remove priority pinning
    rm -f /etc/apt/preferences.d/00-mirror

    # Remove TLS verification override
    rm -f /etc/apt/apt.conf.d/99mirror-no-verify

    restore_ubuntu_sources

    echo "Mirror cleanup complete. Using default public mirrors."
}

cleanup_mirror_apt

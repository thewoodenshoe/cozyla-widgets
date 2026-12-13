#!/usr/bin/env bash

# Called by push-widget.sh and its tests. Treat ignored configuration as data,
# never as shell commands. An explicit target always wins over saved routing.
read_adb_config() {
  local key value
  [[ -f .env ]] || return 0
  while IFS='=' read -r key value || [[ -n "$key" ]]; do
    value="${value%$'\r'}"
    case "$key" in
      COZYLA_DEVICE_IP) COZYLA_DEVICE_IP="${COZYLA_DEVICE_IP:-$value}" ;;
      COZYLA_ADB_TARGET) COZYLA_ADB_TARGET="${COZYLA_ADB_TARGET:-$value}" ;;
    esac
  done < .env
}

authorized() {
  adb devices | awk -v target="$1" \
    '$1 == target && $2 == "device" { found = 1 } END { exit !found }'
}

resolve_target() {
  local target="${COZYLA_ADB_TARGET:-}" ip="${COZYLA_DEVICE_IP:-}"
  if [[ -z "$target" && -z "$ip" ]]; then
    # Never silently pick an emulator or one of several attached devices.
    adb devices | awk 'NR > 1 && NF >= 2 { n++; id=$1; state=$2 }
      END { if (n != 1 || state != "device" || id ~ /^emulator-/) exit 1; print id }'
    return
  fi
  if [[ -n "$target" ]]; then
    [[ "$target" =~ ^[[:alnum:]_.:-]+$ ]] || return 1
    if ! authorized "$target"; then
      [[ "$target" =~ ^[[:alnum:]_.-]+:[0-9]+$ ]] || return 1
      adb connect "$target" >/dev/null 2>&1 || true
    fi
    if authorized "$target"; then
      printf '%s\n' "$target"
      return
    fi
    [[ "${target%:*}" == "$ip" ]] || return 1
  fi
  # A paired tablet may rotate its connect port. Only follow the same host.
  [[ "$ip" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]] || return 1
  target="$(adb mdns services | awk -v ip="$ip" \
    '$2 == "_adb-tls-connect._tcp" && index($3,ip ":")==1 { print $3; exit }')" || return 1
  [[ "$target" =~ :[0-9]+$ ]] || return 1
  adb connect "$target" >/dev/null 2>&1 || true
  authorized "$target" || return 1
  printf '%s\n' "$target"
}

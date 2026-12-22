# shellcheck shell=bash
# ELORAFOX: EloraFox prebuild steps.
# Sourced by scripts/prebuild-if.sh; uses IronFox's environment (IRONFOX_SED etc.).

# Rename "IronFox" to "EloraFox" in user-visible string resources.
# "IronFox OSS" (the vendor) becomes "EloraFox" too. Occurrences inside
# addresses or identifiers (preceded by / . @ _ or -) are left alone.
# Usage: elorafox_rename_strings FILE...
function elorafox_rename_strings() {
  verify_exec "${IRONFOX_SED}" 'IRONFOX_SED' || return 1
  [[ $# -gt 0 ]] || return 0
  "${IRONFOX_SED}" -i -E \
    -e 's/(^|[^/.@_-])IronFox OSS/\1EloraFox/g' \
    -e 's/(^|[^/.@_-])IronFox/\1EloraFox/g' \
    "$@"
}

#!/usr/bin/env bash
# Lance les suites de tests une à une (ADR 0166), chacune chronométrée ; s'arrête à la première en échec et la nomme.
#
#   scripts/tester.sh                       toutes les suites rapides : analyse unitaires architecture interface
#   scripts/tester.sh integration bdd       les suites nommées, dans l'ordre donné
#   scripts/tester.sh tout                  analyse unitaires architecture integration bdd couverture interface
#
# Suites du serveur : analyse (Checkstyle), unitaires, architecture, integration, bdd, couverture (fusion des traces des
# quatre suites précédentes et portes JaCoCo : lancer après elles). Client : interface (lint, tsc, Vitest, construction).
# E2E : ecrans, parcours (pile démarrée par Playwright, ou fournie par VINAFOOD_E2E_API et VINAFOOD_E2E_CLIENT).
set -euo pipefail

RACINE="$(cd "$(dirname "$0")/.." && pwd)"
RAPIDES=(analyse unitaires architecture interface)
TOUT=(analyse unitaires architecture integration bdd couverture interface)

lancer() {
  case "$1" in
    analyse) (cd "$RACINE/backend" && ./mvnw -q validate) ;;
    unitaires | architecture | integration | bdd | couverture)
      (cd "$RACINE/backend" && ./mvnw -q verify "-P$1" -Dcheckstyle.skip=true) ;;
    interface) (cd "$RACINE/frontend" && npm run verifier) ;;
    ecrans | parcours) (cd "$RACINE/e2e" && npm run "test:$1") ;;
    *) echo "Suite inconnue : $1" >&2; return 2 ;;
  esac
}

if [[ $# -eq 0 ]]; then
  set -- "${RAPIDES[@]}"
elif [[ "$1" == "tout" ]]; then
  set -- "${TOUT[@]}"
fi

for suite in "$@"; do
  debut=$SECONDS
  echo "▶ $suite"
  if ! lancer "$suite"; then
    echo "✘ $suite en échec après $((SECONDS - debut)) s" >&2
    exit 1
  fi
  echo "✔ $suite en $((SECONDS - debut)) s"
done

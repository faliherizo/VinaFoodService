#!/usr/bin/env bash
# Joue un plan contre l'API de mesure (profils local,perf, jeu « volume ») puis rend le verdict SLO.
# Usage : outils/executer.sh <plan> [fils] [duree_s] [-Jpropriete=valeur…]     ex. : outils/executer.sh mt03 10 120
#         outils/executer.sh vf34-charge 50 600 -Jmontee=120   (propriétés supplémentaires transmises à JMeter, VF-34)
set -euo pipefail
RACINE="$(cd "$(dirname "$0")/.." && pwd)"
PLAN="${1:?plan attendu (ex. mt03)}"; FILS="${2:-10}"; DUREE="${3:-120}"
TENANT_VOLUME="0f3c2b1a-0000-4000-8000-0000000001f0"
JETON="$("$RACINE/../backend/outils/jeton-dev.sh" "$TENANT_VOLUME")"
JETON_PLATEFORME="$("$RACINE/../backend/outils/jeton-dev.sh" --plateforme)"
# Approbatrice de mesure, autre personne que l'auteur (quatre yeux : menus de VF-08, identite volume-031).
JETON_APPROBATEUR="$(SUJET=perf-approbateur "$RACINE/../backend/outils/jeton-dev.sh" "$TENANT_VOLUME")"
JETON_FOURNISSEUR="$(SUJET=perf-fournisseur "$RACINE/../backend/outils/jeton-dev.sh" "$TENANT_VOLUME")"
JETON_CHEF_SITE="$(SUJET=perf-chef-site "$RACINE/../backend/outils/jeton-dev.sh" "$TENANT_VOLUME")"
TIR="$(date +%M)"   # deux chiffres : rend uniques les codes créés pendant ce tir (PERF + tir + compteur)
SORTIE="$RACINE/rapports/$(date +%Y-%m-%d_%H%M%S)_$PLAN"
mkdir -p "$SORTIE"
curl -fsS "http://${HOTE:-localhost}:${PORT:-8121}/actuator/health" >/dev/null || { echo "API de mesure injoignable" >&2; exit 2; }
jmeter -n -t "$RACINE/plans/$PLAN.jmx" -l "$SORTIE/resultats.jtl" -j "$SORTIE/jmeter.log" -e -o "$SORTIE/tableau-de-bord" \
  -Jjeton="$JETON" -JjetonPlateforme="$JETON_PLATEFORME" -JjetonApprobateur="$JETON_APPROBATEUR" -JjetonFournisseur="$JETON_FOURNISSEUR" -JjetonChefSite="$JETON_CHEF_SITE" -Jtir="$TIR" -Jfils="$FILS" -Jduree="$DUREE" -Jdonnees="$RACINE/donnees" \
  -Jhote="${HOTE:-localhost}" -Jport="${PORT:-8121}" -Jjmeter.save.saveservice.output_format=csv "${@:4}"
"$RACINE/outils/verifier-slo" "$SORTIE/resultats.jtl" "$SORTIE/verdict.md"

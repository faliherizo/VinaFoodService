#!/usr/bin/env bash
# Jeton HS256 de DÉVELOPPEMENT pour le profil « local » (secret public de application-local.yml, jamais en production).
# Usage : outils/jeton-dev.sh [tenant] [permissions séparées par des virgules]
#         outils/jeton-dev.sh --plateforme [permissions]   jeton d'opérateur de la console plateforme (ADR 0011)
#         SUJET=jtremblay outils/jeton-dev.sh [tenant]       jeton d'un autre utilisateur du tenant (défaut : developpeur-local)
# Jeton de tenant : ses permissions viennent des rôles attribués au sujet dans le tenant (MT-07), la liste ci-dessous est ignorée.
set -euo pipefail
SECRET="secret-de-developpement-vinafood-local-non-confidentiel-32o"
if [ "${1:-}" = "--plateforme" ]; then
  PORTEE='"portee":"plateforme"'; LOCATAIRE=""
  PERMISSIONS="${2:-plateforme.locataires.lire,plateforme.locataires.administrer,plateforme.offres.lire,plateforme.offres.administrer,plateforme.facturation.lire,plateforme.facturation.administrer}"
else
  PORTEE=""; LOCATAIRE="${1:-0f3c2b1a-0000-4000-8000-00000000d3a0}"
fi
PERMISSIONS="${PERMISSIONS:-${2:-patient.lire,patient.creer,patient.identifiant.demasquer,referentiel.lire,referentiel.administrer,organisation.lire,organisation.administrer}}"
b64() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
MAINTENANT=$(date +%s)
ENTETE=$(printf '{"alg":"HS256","typ":"JWT"}' | b64)
LISTE=$(printf '"%s",' ${PERMISSIONS//,/ }); LISTE="[${LISTE%,}]"
if [ -n "$PORTEE" ]; then CIBLE="$PORTEE"; else CIBLE="\"locataire\":\"$LOCATAIRE\""; fi
CHARGE=$(printf '{"sub":"%s",%s,"permissions":%s,"iat":%s,"exp":%s}' \
  "${SUJET:-developpeur-local}" "$CIBLE" "$LISTE" "$MAINTENANT" "$((MAINTENANT + 28800))" | b64)
SIGNATURE=$(printf '%s.%s' "$ENTETE" "$CHARGE" | openssl dgst -sha256 -hmac "$SECRET" -binary | b64)
printf '%s.%s.%s\n' "$ENTETE" "$CHARGE" "$SIGNATURE"

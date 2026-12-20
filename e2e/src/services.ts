/**
 * Services externes que joint la pile visée (VF-57), déclarés par `VINAFOOD_E2E_SERVICES`, liste séparée par des virgules :
 * - « oidc » : fournisseur d'identité de démonstration (Keycloak) fédéré à l'annuaire LDAP fictif (ST-14), servi sous /oidc par le
 *   client ; présent dans la pile conteneurisée (services identite-oidc et annuaire de docker-compose.yml) ;
 * - « entra » : bac à sable Entra ID (MT-12 a), démarré par le profil compose « entra » ; adresses dans `VINAFOOD_E2E_ENTRA` (navigateur)
 *   et `VINAFOOD_E2E_ENTRA_API` (API).
 * Aucun par défaut : la pile de poste (API et client Vite) n'en joint aucun. Une spec qui en dépend est alors sautée, motif affiché,
 * au lieu d'échouer sur un délai d'attente. Une valeur inconnue arrête le tir (faute de frappe qui sauterait une spec en silence).
 */
const CONNUS = ["oidc", "entra"] as const;

export type ServiceExterne = (typeof CONNUS)[number];

const DECLARES = (process.env["VINAFOOD_E2E_SERVICES"] ?? "").split(",").map((service) => service.trim()).filter((service) => service !== "");
const INCONNUS = DECLARES.filter((service) => !(CONNUS as readonly string[]).includes(service));
if (INCONNUS.length > 0) {
  throw new Error(`VINAFOOD_E2E_SERVICES : service inconnu ${INCONNUS.join(", ")} (attendu : ${CONNUS.join(", ")})`);
}

/** Vrai si la pile visée joint ce service. */
export function estJoint(service: ServiceExterne): boolean {
  return DECLARES.includes(service);
}

/** Motif affiché d'une spec sautée faute de ce service. */
export function motifSansService(service: ServiceExterne): string {
  return `service externe « ${service} » absent de la pile visée : VINAFOOD_E2E_SERVICES=${CONNUS.join(",")} pour le jouer (pile conteneurisée)`;
}

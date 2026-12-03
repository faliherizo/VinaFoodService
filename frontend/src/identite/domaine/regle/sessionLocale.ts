import { revendicationsJeton } from "./renouvellement";

/**
 * Revendication que seule une session locale porte : la génération du compte (VM-02, ADR 0039). Le client reconnaît la session par
 * elle, jamais par l'émetteur, que l'exploitation peut renommer côté serveur.
 */
export const REVENDICATION_GENERATION = "generation";

/**
 * Session ouverte par compte local ? Sa déconnexion et son renouvellement passent par l'API de la plateforme, et non par le
 * fournisseur d'identité de l'organisation.
 */
export function estSessionLocale(jeton: string): boolean {
  return typeof revendicationsJeton(jeton)[REVENDICATION_GENERATION] === "number";
}

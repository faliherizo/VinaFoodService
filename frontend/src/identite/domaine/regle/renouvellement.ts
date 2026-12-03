/** Instantané d'une session ouverte par le fournisseur d'identité (ST-14, B.8.3), en millisecondes depuis l'époque. */
export interface EtatRenouvellement {
  readonly maintenant: number;
  readonly derniereActivite: number;
  /** Délai d'inactivité du royaume, tel que donné par le fournisseur à la dernière ouverture ou au dernier renouvellement. */
  readonly inactivite: number;
  readonly expirationJeton: number;
}

/** Marge avant l'échéance du jeton d'accès sous laquelle il est renouvelé. */
export const MARGE_RENOUVELLEMENT = 60_000;

/**
 * Fin de session par inactivité (B.8.3, ADR 0026) : au-delà du délai d'inactivité de l'organisme sans activité, la session est
 * fermée ; sinon le jeton est renouvelé à l'approche de son échéance — seule une activité prolonge la session.
 */
export function decisionRenouvellement(etat: EtatRenouvellement): "fermer" | "renouveler" | "attendre" {
  if (etat.maintenant - etat.derniereActivite >= etat.inactivite) return "fermer";
  return etat.expirationJeton - etat.maintenant <= MARGE_RENOUVELLEMENT ? "renouveler" : "attendre";
}

/**
 * Délai d'inactivité applicable (ST-25) : le plus court de celui du fournisseur d'identité et de celui du tenant ; `null` si aucun n'est
 * connu (rien à contrôler).
 */
export function delaiApplicable(fournisseur: number | null, tenant: number | null): number | null {
  const delais = [fournisseur, tenant].filter((delai): delai is number => delai !== null);
  return delais.length === 0 ? null : Math.min(...delais);
}

/** Revendications d'un jeton JWT, lues sans vérifier la signature (seul le serveur en juge) ; `{}` si la charge est illisible. */
export function revendicationsJeton(jeton: string): Readonly<Record<string, unknown>> {
  try {
    const charge: unknown = JSON.parse(atob((jeton.split(".")[1] ?? "").replace(/-/g, "+").replace(/_/g, "/")));
    return typeof charge === "object" && charge !== null ? charge as Record<string, unknown> : {};
  } catch {
    return {};
  }
}

/** Échéance (ms) d'un jeton JWT d'après sa revendication `exp` ; 0 si elle est illisible (le jeton est alors tenu pour échu). */
export function expirationJeton(jeton: string): number {
  const exp = revendicationsJeton(jeton)["exp"];
  return typeof exp === "number" ? exp * 1000 : 0;
}

/** Erreur d'un champ renvoyée par l'API : chemin et code stable, traduit par le client. */
export interface ErreurDeChamp {
  readonly champ: string;
  readonly code: string;
}

/**
 * Édition concurrente (EF-03, ADR 0040) : la ressource a été modifiée depuis sa lecture. Seuls l'auteur (nom affiché) et l'instant
 * (ISO 8601) de la version courante sont connus ; son contenu se relit.
 */
export interface ConflitVersion {
  readonly auteur: string;
  readonly modifieLe: string;
}

/** Problème RFC 9457 reçu de l'API ; le `code` est traduit côté client, jamais le titre affiché tel quel. */
export class ErreurApi extends Error {
  constructor(
    readonly statut: number,
    readonly code: string,
    readonly erreurs: readonly ErreurDeChamp[] = [],
    readonly conflit: ConflitVersion | null = null,
  ) {
    super(code);
    this.name = "ErreurApi";
  }

  erreurDuChamp(champ: string): string | undefined {
    return this.erreurs.find((erreur) => erreur.champ === champ)?.code;
  }

  /** Tous les codes d'erreur d'un champ, dans l'ordre reçu (un mot de passe peut enfreindre plusieurs règles à la fois). */
  erreursDuChamp(champ: string): readonly string[] {
    return this.erreurs.filter((erreur) => erreur.champ === champ).map((erreur) => erreur.code);
  }
}

/** Refus pour débit (429) dont le serveur fixe l'attente avant un nouvel essai (`Retry-After`, VF-77). */
export class RefusDebit extends ErreurApi {
  constructor(code: string, readonly reessayerDansMs: number) {
    super(429, code);
    this.name = "RefusDebit";
  }
}

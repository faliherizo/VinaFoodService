import type { FichierTelecharge } from "../../domaine/modele/FichierTelecharge";

/** Transport HTTP vers l'API : seuls les adaptateurs de `infrastructure/http` l'utilisent. */
export interface ClientHttp {
  lire<T>(chemin: string): Promise<T>;
  /** Envoi (POST). `version` : version lue, envoyée en `If-Match` pour une action sur une ressource versionnée (ADR 0040). */
  envoyer<T>(chemin: string, corps?: unknown, version?: number): Promise<T>;
  /**
   * Remplacement (PUT) d'une ressource existante. `version` : version lue, envoyée en `If-Match` (ADR 0040) ; la ressource
   * versionnée refuse un remplacement sans elle (428) ou sur une version dépassée (409, `ErreurApi.conflit`).
   */
  remplacer<T>(chemin: string, corps: unknown, version?: number): Promise<T>;
  /**
   * Dépôt (POST) d'un fichier tel quel : le corps est le contenu brut, de type `typeMedia` (ex. `text/csv`), jamais sérialisé en
   * JSON ; la réponse est lue comme celle d'un envoi.
   */
  deposer<T>(chemin: string, contenu: Blob, typeMedia: string): Promise<T>;
  /** Suppression (DELETE) d'une ressource ; 204 sans corps. */
  supprimer(chemin: string): Promise<void>;
  /** Fichier rendu par l'API : lu (GET) sans corps, demandé (POST) avec un corps. */
  telecharger(chemin: string, corps?: unknown): Promise<FichierTelecharge>;
}

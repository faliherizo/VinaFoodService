import type { FichierTelecharge } from "../../domaine/modele/FichierTelecharge";

/** Événement nommé d'un flux `text/event-stream` : son nom (`message` s'il n'en a pas) et sa donnée, telle que reçue. */
export interface EvenementFlux {
  readonly nom: string;
  readonly donnees: string;
}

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
  /**
   * Flux d'événements (GET, `text/event-stream`) lu avec le jeton porteur comme toute requête, jamais dans l'adresse (ADR 0194) :
   * chaque événement porteur d'une donnée est rendu à `surEvenement`, dans l'ordre. La promesse se résout quand le serveur ferme le
   * flux et se rejette sur un refus (`ErreurApi`), une coupure ou l'interruption par `signal`.
   */
  ecouter(chemin: string, surEvenement: (evenement: EvenementFlux) => void, signal: AbortSignal): Promise<void>;
}

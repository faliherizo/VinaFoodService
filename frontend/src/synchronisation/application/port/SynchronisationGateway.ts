import type {
  OperationLocale, PaquetSite, ResultatSynchronisation, SiteSynchronisable,
} from "../../domaine/modele/Synchronisation";

/** Synchronisation de la tablette (VF-15) : sites permis, données d'un site, rejeu idempotent d'un lot de saisies. */
export interface SynchronisationGateway {
  sites(): Promise<readonly SiteSynchronisable[]>;
  telechargerPaquet(siteId: string): Promise<PaquetSite>;
  /** Rejoue les saisies dans l'ordre ; un résultat par saisie (au plus 100 par lot). */
  envoyerLot(operations: readonly OperationLocale[]): Promise<readonly ResultatSynchronisation[]>;
}

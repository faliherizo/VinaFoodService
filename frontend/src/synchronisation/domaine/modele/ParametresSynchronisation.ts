/**
 * Durée de vie hors ligne des données d'un site (VF-40 ; EF-58, ENF-15 ; ADR 0168) : paramètre du tenant, borné par le serveur, en
 * heures ; elle fixe aussi la fenêtre du journal des clés d'idempotence, purgé au-delà.
 */
export interface ParametresSynchronisation {
  readonly dureeHorsLigneHeures: number;
  readonly dureeMinimumHeures: number;
  readonly dureeMaximumHeures: number;
  readonly version: number;
}

/** Horloge et générateur des clés d'idempotence, injectés (essais déterministes). */
export interface OutilsSynchronisation {
  cle(): string;
  maintenant(): Date;
}

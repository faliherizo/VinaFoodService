/** Consultation sensible consignée (MT-09 c) : acteur, nature, personne et élément (identifiants internes), motif, moment. */
export interface Consultation {
  readonly id: string;
  readonly acteur: string;
  readonly nature: string;
  readonly personne: string;
  readonly element: string;
  readonly motif: string | null;
  readonly horodatage: string;
}

/** Filtres saisis : une valeur vide n'est pas envoyée. */
export interface CriteresConsultations {
  readonly acteur: string;
  readonly debut: string;
  readonly fin: string;
}

export interface TableIsolement {
  readonly table: string;
  readonly rlsActive: boolean;
  readonly rlsForcee: boolean;
  readonly politique: boolean;
  readonly suppression: boolean;
}

/** Attestation d'isolement calculée sur la base (MT-09 c, règle 2). */
export interface AttestationIsolement {
  readonly estConforme: boolean;
  readonly roleSansContournement: boolean;
  readonly tables: readonly TableIsolement[];
  readonly inspecteLe: string;
}

/** Une table est isolée si sa RLS est activée, forcée et dotée d'une politique. */
export function estIsolee(table: TableIsolement): boolean {
  return table.rlsActive && table.rlsForcee && table.politique;
}

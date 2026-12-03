/** Export complet consigné (MT-09 a) : acteur, motif, moment de la demande. */
export interface ExportConsigne {
  readonly id: string;
  readonly acteur: string;
  readonly motif: string;
  readonly demandeeLe: string;
}

export interface PageExports {
  readonly elements: readonly ExportConsigne[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

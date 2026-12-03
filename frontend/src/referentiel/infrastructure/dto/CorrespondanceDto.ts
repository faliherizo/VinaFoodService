export interface CorrespondanceDto {
  readonly id: string;
  readonly catalogueId: string;
  readonly systemeSource: string;
  readonly codeSource: string;
  readonly valeurId: string;
  readonly codeValeur: string;
  readonly effetDu: string;
  readonly effetAu?: string | null;
  readonly estEnVigueur: boolean;
}

import type {
  ContenuArchive, Disposition, DocumentArchive, DureesRetention, PageListe, PagePurges,
} from "../../domaine/modele/Retention";

/** Conservation du tenant (MT-08 b et c) : durées, registre, dispositions approuvées, archive. */
export interface RetentionGateway {
  lireDurees(): Promise<DureesRetention>;
  definirDurees(durees: Readonly<Record<string, number>>, archivages: Readonly<Record<string, number>>): Promise<void>;
  listerPurges(page: number): Promise<PagePurges>;
  listerDispositions(page: number): Promise<PageListe<Disposition>>;
  demanderDisposition(categorie: string): Promise<string>;
  /** Rend le nombre d'archives détruites. */
  approuverDisposition(disposition: string): Promise<number>;
  listerArchives(categorie: string, page: number): Promise<PageListe<DocumentArchive>>;
  consulterArchive(document: string): Promise<ContenuArchive>;
}

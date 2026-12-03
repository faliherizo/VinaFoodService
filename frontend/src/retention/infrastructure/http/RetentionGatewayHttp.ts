import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { RetentionGateway } from "../../application/port/RetentionGateway";
import type {
  ContenuArchive, Disposition, DocumentArchive, DureesRetention, PageListe, PagePurges,
} from "../../domaine/modele/Retention";

const RACINE = "/api/v1/retention";
const TAILLE = 20;

/** Pagination côté serveur ; une catégorie vide n'est pas transmise (toute l'archive). */
function pagination(page: number, categorie = ""): string {
  const parametres = new URLSearchParams({ page: String(page), taille: String(TAILLE) });
  if (categorie !== "") parametres.set("categorie", categorie);
  return parametres.toString();
}

export class RetentionGatewayHttp implements RetentionGateway {
  constructor(private readonly http: ClientHttp) {}

  lireDurees(): Promise<DureesRetention> {
    return this.http.lire<DureesRetention>(`${RACINE}/politique`);
  }

  async definirDurees(durees: Readonly<Record<string, number>>, archivages: Readonly<Record<string, number>>): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/politique`, { durees, archivages });
  }

  listerPurges(page: number): Promise<PagePurges> {
    return this.http.lire<PagePurges>(`${RACINE}/purges?${pagination(page)}`);
  }

  listerDispositions(page: number): Promise<PageListe<Disposition>> {
    return this.http.lire<PageListe<Disposition>>(`${RACINE}/dispositions?${pagination(page)}`);
  }

  async demanderDisposition(categorie: string): Promise<string> {
    return (await this.http.envoyer<{ readonly id: string }>(`${RACINE}/dispositions`, { categorie })).id;
  }

  async approuverDisposition(disposition: string): Promise<number> {
    return (await this.http.envoyer<{ readonly volume: number }>(`${RACINE}/dispositions/${encodeURIComponent(disposition)}/approbation`))
      .volume;
  }

  listerArchives(categorie: string, page: number): Promise<PageListe<DocumentArchive>> {
    return this.http.lire<PageListe<DocumentArchive>>(`${RACINE}/archives?${pagination(page, categorie)}`);
  }

  consulterArchive(document: string): Promise<ContenuArchive> {
    return this.http.lire<ContenuArchive>(`${RACINE}/archives/${encodeURIComponent(document)}`);
  }
}

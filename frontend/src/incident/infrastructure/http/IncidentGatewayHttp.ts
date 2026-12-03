import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { IncidentGateway } from "../../application/port/IncidentGateway";
import type { EvenementSecurite, PageEvenements, Rapport, RubriquesSaisies, Seuils } from "../../domaine/modele/Incident";

const RACINE = "/api/v1/securite";
const EVENEMENTS = `${RACINE}/evenements`;
const TAILLE = 20;

const evenement = (id: string) => `${EVENEMENTS}/${encodeURIComponent(id)}`;

export class IncidentGatewayHttp implements IncidentGateway {
  constructor(private readonly http: ClientHttp) {}

  seuils(): Promise<Seuils> {
    return this.http.lire<Seuils>(`${RACINE}/seuils`);
  }

  async definirSeuils(seuil: number, fenetreMinutes: number): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/seuils`, { seuil, fenetreMinutes });
  }

  lister(page: number): Promise<PageEvenements> {
    return this.http.lire<PageEvenements>(`${EVENEMENTS}?page=${String(page)}&taille=${String(TAILLE)}`);
  }

  lire(id: string): Promise<EvenementSecurite> {
    return this.http.lire<EvenementSecurite>(evenement(id));
  }

  async completer(id: string, rubriques: RubriquesSaisies): Promise<void> {
    await this.http.envoyer<unknown>(`${evenement(id)}/rubriques`, rubriques);
  }

  async clore(id: string, rapport: Rapport): Promise<void> {
    await this.http.envoyer<unknown>(`${evenement(id)}/cloture`, rapport);
  }
}

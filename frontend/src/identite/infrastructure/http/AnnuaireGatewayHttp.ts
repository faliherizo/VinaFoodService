import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { AnnuaireGateway } from "../../application/port/AnnuaireGateway";
import type {
  CorrespondanceGroupe, NouvelleCorrespondance, NouvellePlage, PageListe, ParametresAnnuaire, PlageReseau, SaisieParametresAnnuaire,
} from "../../domaine/modele/Annuaire";
import type { IdentifiantCreeDto } from "../dto/AccesDto";
import type { CorrespondanceGroupeDto, PageDto, ParametresAnnuaireDto, PlageReseauDto } from "../dto/AnnuaireDto";
import { versDemandeParametresAnnuaire, versPageListe, versParametresAnnuaire } from "../mappeur/mappeurAnnuaire";

const ANNUAIRE = "/api/v1/acces/annuaire";
const GROUPES = `${ANNUAIRE}/groupes`;
const RESEAUX = "/api/v1/acces/reseaux-internes";

function pagine(chemin: string, page: number): string {
  return `${chemin}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`;
}

/** Administration de l'annuaire, des correspondances de groupes et des plages internes (VM-06 §4). */
export class AnnuaireGatewayHttp implements AnnuaireGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireParametres(): Promise<ParametresAnnuaire> {
    return versParametresAnnuaire(await this.http.lire<ParametresAnnuaireDto>(ANNUAIRE));
  }

  async definirParametres(saisie: SaisieParametresAnnuaire, version: number): Promise<void> {
    await this.http.remplacer<unknown>(ANNUAIRE, versDemandeParametresAnnuaire(saisie), version);
  }

  async listerCorrespondances(page: number): Promise<PageListe<CorrespondanceGroupe>> {
    return versPageListe(await this.http.lire<PageDto<CorrespondanceGroupeDto>>(pagine(GROUPES, page)));
  }

  async ajouterCorrespondance(nouvelle: NouvelleCorrespondance): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(GROUPES, { groupe: nouvelle.groupe, roleId: nouvelle.roleId })).id;
  }

  retirerCorrespondance(id: string): Promise<void> {
    return this.http.supprimer(`${GROUPES}/${encodeURIComponent(id)}`);
  }

  async listerPlages(page: number): Promise<PageListe<PlageReseau>> {
    return versPageListe(await this.http.lire<PageDto<PlageReseauDto>>(pagine(RESEAUX, page)));
  }

  async ajouterPlage(nouvelle: NouvellePlage): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(RESEAUX, { plage: nouvelle.plage, libelle: nouvelle.libelle })).id;
  }

  retirerPlage(id: string): Promise<void> {
    return this.http.supprimer(`${RESEAUX}/${encodeURIComponent(id)}`);
  }

  reinitialiserSecondFacteur(utilisateur: string): Promise<void> {
    return this.http.supprimer(`/api/v1/acces/utilisateurs/${encodeURIComponent(utilisateur)}/second-facteur`);
  }
}

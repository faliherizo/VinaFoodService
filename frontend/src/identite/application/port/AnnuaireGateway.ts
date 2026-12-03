import type {
  CorrespondanceGroupe, NouvelleCorrespondance, NouvellePlage, PageListe, ParametresAnnuaire, PlageReseau, SaisieParametresAnnuaire,
} from "../../domaine/modele/Annuaire";

/**
 * Administration de l'annuaire et du second facteur du tenant (VM-06) : lecture sous `identite.lire`, écritures sous
 * `identite.administrer`. Le secret du compte de service n'y passe jamais.
 */
export interface AnnuaireGateway {
  lireParametres(): Promise<ParametresAnnuaire>;
  /** Remplace les paramètres sur la version lue (`If-Match`, ADR 0040) : 409 nommant l'auteur, 428 sans version. */
  definirParametres(saisie: SaisieParametresAnnuaire, version: number): Promise<void>;
  listerCorrespondances(page: number): Promise<PageListe<CorrespondanceGroupe>>;
  ajouterCorrespondance(nouvelle: NouvelleCorrespondance): Promise<string>;
  retirerCorrespondance(id: string): Promise<void>;
  listerPlages(page: number): Promise<PageListe<PlageReseau>>;
  ajouterPlage(nouvelle: NouvellePlage): Promise<string>;
  retirerPlage(id: string): Promise<void>;
  /** Retire le second facteur d'un utilisateur, qui s'enrôlera de nouveau depuis le réseau de l'établissement. */
  reinitialiserSecondFacteur(utilisateur: string): Promise<void>;
}

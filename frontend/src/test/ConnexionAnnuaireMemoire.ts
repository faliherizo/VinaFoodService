import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { ConnexionAnnuaireGateway } from "../identite/application/port/ConnexionAnnuaireGateway";
import type { IdentifiantsLocaux } from "../identite/domaine/modele/ConnexionLocale";
import type { IssueAuthentification, ModesConnexion } from "../identite/domaine/modele/SecondFacteur";
import { jetonDeTest } from "./ConnexionMemoire";
import { issueApresMotDePasse, ORGANISATION_HORS_RESEAU, ORGANISATION_SANS_ENROLEMENT } from "./SecondFacteurMemoire";

/** Organisation dont l'annuaire ne répond pas (503 `identite.annuaire.indisponible`, CA-6). */
export const ORGANISATION_ANNUAIRE_INDISPONIBLE = "indisponible";

/**
 * Doublure de la connexion par l'annuaire : les organisations « cisss » et celles du second facteur offrent les deux modes, « ad »
 * l'annuaire seul, toute autre la locale seule (comme une organisation inconnue) ; « panne » simule une API en erreur. Même refus
 * unique (401) pour tout compte inconnu ou mot de passe faux.
 */
export class ConnexionAnnuaireMemoire implements ConnexionAnnuaireGateway {
  comptes = new Map<string, string>([["cisss/jad", "Secret-AD-1"], ["ad/jad", "Secret-AD-1"],
    [`${ORGANISATION_HORS_RESEAU}/jad`, "Secret-AD-1"], [`${ORGANISATION_SANS_ENROLEMENT}/jad`, "Secret-AD-1"]]);
  readonly ouvertures: IdentifiantsLocaux[] = [];

  modes(organisation: string): Promise<ModesConnexion> {
    if (organisation === "panne") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    if (organisation === "ad") return Promise.resolve({ locale: false, annuaire: true });
    const deux = ["cisss", ORGANISATION_HORS_RESEAU, ORGANISATION_SANS_ENROLEMENT, ORGANISATION_ANNUAIRE_INDISPONIBLE];
    return Promise.resolve({ locale: true, annuaire: deux.includes(organisation) });
  }

  ouvrirSession(identifiants: IdentifiantsLocaux): Promise<IssueAuthentification> {
    this.ouvertures.push(identifiants);
    if (identifiants.organisation === ORGANISATION_ANNUAIRE_INDISPONIBLE) {
      return Promise.reject(new ErreurApi(503, "identite.annuaire.indisponible", []));
    }
    if (this.comptes.get(`${identifiants.organisation}/${identifiants.identifiant}`) !== identifiants.motDePasse) {
      return Promise.reject(new ErreurApi(401, "identite.connexion.refusee", []));
    }
    return issueApresMotDePasse(identifiants.organisation, jetonDeTest({ generation: 1, sub: identifiants.identifiant, locataire: "tenant-a" }));
  }
}

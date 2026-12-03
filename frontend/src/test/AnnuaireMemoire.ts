import { decouper } from "../commun/domaine/regle/pagination";
import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import type { AnnuaireGateway } from "../identite/application/port/AnnuaireGateway";
import type {
  CorrespondanceGroupe, NouvelleCorrespondance, NouvellePlage, PageListe, ParametresAnnuaire, PlageReseau, SaisieParametresAnnuaire,
} from "../identite/domaine/modele/Annuaire";

/** Paramètres d'un organisme sans annuaire configuré : rien de renseigné, secret absent du coffre. */
export const PARAMETRES_VIDES: ParametresAnnuaire = { estActif: false, url: "", baseRecherche: "", attributIdentifiant: "", baseGroupes: "",
  compteService: "", certificatAutorite: "", secretServiceConfigure: false, version: 0 };

function refus(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
}

/** Règle de saisie de l'URL (VM-06 §4) : `ldaps://` seulement. */
function erreurUrl(url: string): ErreurDeChamp | null {
  if (url.startsWith("ldap://")) return { champ: "url", code: "identite.annuaire.url-non-chiffree" };
  return /^ldaps:\/\/[a-z0-9.-]+(:\d+)?$/u.test(url) ? null : { champ: "url", code: "identite.annuaire.url-invalide" };
}

/** Certificat d'autorité : vide (aucun), ou au moins un bloc PEM. */
function erreurCertificat(certificat: string): ErreurDeChamp | null {
  return certificat === "" || certificat.startsWith("-----BEGIN CERTIFICATE-----") ? null
    : { champ: "certificatAutorite", code: "identite.annuaire.certificat-invalide" };
}

function erreurPlage(plage: string): ErreurApi | null {
  if (!/^[0-9a-f.:]+\/\d{1,3}$/u.test(plage)) return refus("plage", "identite.reseau.plage-invalide");
  return Number(plage.split("/")[1]) < 8 ? refus("plage", "identite.reseau.plage-trop-large") : null;
}

/**
 * Doublure de l'administration de l'annuaire : paramètres versionnés (ADR 0040 : une version dépassée vaut 409 nommant l'auteur),
 * correspondances et plages paginées par dix, doublons refusés (409), saisies refusées sur leur champ (400) comme le fait l'API.
 */
export class AnnuaireMemoire implements AnnuaireGateway {
  parametres: ParametresAnnuaire = PARAMETRES_VIDES;
  correspondances: CorrespondanceGroupe[] = [];
  plages: PlageReseau[] = [];
  readonly reinitialisations: string[] = [];
  /** Modification concurrente : la prochaine écriture voit une autre version, enregistrée par cette personne. */
  auteurConcurrent: string | null = null;
  private compteur = 0;

  lireParametres(): Promise<ParametresAnnuaire> {
    return Promise.resolve(this.parametres);
  }

  definirParametres(saisie: SaisieParametresAnnuaire, version: number): Promise<void> {
    if (this.auteurConcurrent !== null) {
      this.parametres = { ...this.parametres, version: this.parametres.version + 1 };
      const conflit = { auteur: this.auteurConcurrent, modifieLe: "2026-11-27T14:03:00Z" };
      this.auteurConcurrent = null;
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], conflit));
    }
    const erreurs = [erreurUrl(saisie.url), erreurCertificat(saisie.certificatAutorite)].filter((erreur) => erreur !== null);
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    this.parametres = { ...saisie, secretServiceConfigure: this.parametres.secretServiceConfigure, version: version + 1 };
    return Promise.resolve();
  }

  listerCorrespondances(page: number): Promise<PageListe<CorrespondanceGroupe>> {
    const decoupe = decouper(this.correspondances, page);
    return Promise.resolve({ elements: decoupe.visibles, page: decoupe.page, totalPages: decoupe.totalPages });
  }

  ajouterCorrespondance(nouvelle: NouvelleCorrespondance): Promise<string> {
    if (!nouvelle.groupe.includes("=")) return Promise.reject(refus("groupe", "identite.annuaire.dn-invalide"));
    if (this.correspondances.some((existante) => existante.groupe === nouvelle.groupe && existante.roleId === nouvelle.roleId)) {
      return Promise.reject(new ErreurApi(409, "identite.annuaire.correspondance-existante", []));
    }
    const id = this.identifiant("g");
    this.correspondances = [...this.correspondances, { id, ...nouvelle }];
    return Promise.resolve(id);
  }

  retirerCorrespondance(id: string): Promise<void> {
    if (!this.correspondances.some((correspondance) => correspondance.id === id)) {
      return Promise.reject(new ErreurApi(404, "identite.annuaire.correspondance-introuvable", []));
    }
    this.correspondances = this.correspondances.filter((correspondance) => correspondance.id !== id);
    return Promise.resolve();
  }

  listerPlages(page: number): Promise<PageListe<PlageReseau>> {
    const decoupe = decouper(this.plages, page);
    return Promise.resolve({ elements: decoupe.visibles, page: decoupe.page, totalPages: decoupe.totalPages });
  }

  ajouterPlage(nouvelle: NouvellePlage): Promise<string> {
    const erreur = erreurPlage(nouvelle.plage);
    if (erreur !== null) return Promise.reject(erreur);
    if (this.plages.some((existante) => existante.plage === nouvelle.plage)) {
      return Promise.reject(new ErreurApi(409, "identite.reseau.plage-existante", []));
    }
    const id = this.identifiant("p");
    this.plages = [...this.plages, { id, ...nouvelle }];
    return Promise.resolve(id);
  }

  retirerPlage(id: string): Promise<void> {
    this.plages = this.plages.filter((plage) => plage.id !== id);
    return Promise.resolve();
  }

  reinitialiserSecondFacteur(utilisateur: string): Promise<void> {
    if (utilisateur === "inconnu") return Promise.reject(new ErreurApi(404, "identite.second-facteur.introuvable", []));
    this.reinitialisations.push(utilisateur);
    return Promise.resolve();
  }

  private identifiant(prefixe: string): string {
    this.compteur += 1;
    return `${prefixe}-${String(this.compteur)}`;
  }
}

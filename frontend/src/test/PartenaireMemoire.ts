import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { PartenaireGateway } from "../organisation/application/port/PartenaireGateway";
import {
  NATURES_PARTENAIRE, type Affectation, type EtatAffectation, type NaturePartenaire, type NouveauPartenaire, type NouvelleAffectation, type Partenaire,
} from "../organisation/domaine/modele/Partenaire";

const CODE = /^[A-Z0-9][A-Z0-9_-]{0,29}$/;
const INVALIDE = "commun.validation.invalide";

export interface AffectationRetenue extends Affectation {
  readonly partenaire: string;
}

/** Contenu initial : `panne` fait échouer la lecture des partenaires, `panneAffectations` celle des affectations. */
export interface ContenuPartenaires {
  readonly panne?: Error;
  readonly panneAffectations?: Error;
  readonly affectations?: readonly AffectationRetenue[];
}

/** Jour courant de la doublure : une affectation dont la fin est passée n'est plus en cours. */
const AUJOURDHUI = "2026-11-10";

/** État au jour de la doublure, comme le calcule le serveur (fin exclue). */
function etatLe(periode: { debut: string; fin: string | null }): EtatAffectation {
  if (AUJOURDHUI < periode.debut) return "A_VENIR";
  return periode.fin === null || AUJOURDHUI < periode.fin ? "EN_COURS" : "TERMINEE";
}

function erreur(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, INVALIDE, [{ champ, code }]);
}

/** [debut, fin) et [autre.debut, autre.fin) ont au moins un jour commun ; une fin absente est l'infini. */
function chevauche(periode: { debut: string; fin: string | null }, autre: { debut: string; fin: string | null }): boolean {
  return (autre.fin === null || periode.debut < autre.fin) && (periode.fin === null || autre.debut < periode.fin);
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 404, 409 code ou chevauchement, 422 fournisseur ou fin). */
export class PartenaireMemoire implements PartenaireGateway {
  private readonly partenaires: Partenaire[];
  private readonly affectations: AffectationRetenue[];
  private compteur = 0;

  constructor(partenaires: readonly Partenaire[] = [], private readonly contenu: ContenuPartenaires = {}) {
    this.partenaires = [...partenaires];
    this.affectations = [...(contenu.affectations ?? [])];
  }

  listerPartenaires(): Promise<readonly Partenaire[]> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    return Promise.resolve([...this.partenaires].sort((a, b) => a.code.localeCompare(b.code)));
  }

  inscrirePartenaire(nouveau: NouveauPartenaire): Promise<string> {
    return this.executer(() => {
      const erreurs = [
        ...(CODE.test(nouveau.code) ? [] : [{ champ: "code", code: "organisation.code-invalide" }]),
        ...(nouveau.nom.trim().length >= 2 ? [] : [{ champ: "nom", code: "organisation.nom-invalide" }]),
        ...(NATURES_PARTENAIRE.includes(nouveau.nature as NaturePartenaire)
          ? [] : [{ champ: "nature", code: "organisation.partenaire.nature-invalide" }]),
        ...(nouveau.numeroExterne.length <= 50 ? [] : [{ champ: "numeroExterne", code: "organisation.partenaire.numero-externe-invalide" }]),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
      if (this.partenaires.some((partenaire) => partenaire.code === nouveau.code)) {
        throw new ErreurApi(409, "organisation.partenaire.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.partenaires.push({ id, code: nouveau.code, nom: nouveau.nom, nature: nouveau.nature as NaturePartenaire,
        numeroExterne: nouveau.numeroExterne.trim() || null });
      return id;
    });
  }

  listerAffectations(partenaire: string): Promise<readonly Affectation[]> {
    return this.executer(() => {
      this.trouver(partenaire);
      if (this.contenu.panneAffectations !== undefined) throw this.contenu.panneAffectations;
      return this.affectations.filter((affectation) => affectation.partenaire === partenaire)
        .sort((a, b) => b.debut.localeCompare(a.debut))
        .map(({ id, installationId, debut, fin }) => ({ id, installationId, debut, fin, etat: etatLe({ debut, fin }),
          estOuverte: fin === null }));
    });
  }

  affecter(partenaire: string, nouvelle: NouvelleAffectation): Promise<string> {
    return this.executer(() => {
      if (nouvelle.installationId === "") throw erreur("installationId", "organisation.affectation.site-requis");
      if (nouvelle.debut === "") throw erreur("debut", "organisation.affectation.debut-requis");
      if (nouvelle.fin !== "" && nouvelle.fin <= nouvelle.debut) throw erreur("fin", "organisation.affectation.periode-invalide");
      if (this.trouver(partenaire).nature !== "PRESTATAIRE") throw new ErreurApi(422, "organisation.affectation.fournisseur");
      const periode = { debut: nouvelle.debut, fin: nouvelle.fin || null };
      if (this.affectations.some((existante) => existante.partenaire === partenaire
        && existante.installationId === nouvelle.installationId && chevauche(periode, existante))) {
        throw new ErreurApi(409, "organisation.affectation.chevauchement");
      }
      const id = this.nouvelId();
      this.affectations.push({ id, partenaire, installationId: nouvelle.installationId, ...periode, etat: etatLe(periode),
        estOuverte: periode.fin === null });
      return id;
    });
  }

  terminerAffectation(partenaire: string, affectation: string, date: string): Promise<void> {
    return this.executer(() => {
      if (date === "") throw erreur("date", "organisation.affectation.date-requise");
      this.trouver(partenaire);
      const rang = this.affectations.findIndex((candidate) => candidate.partenaire === partenaire && candidate.id === affectation);
      const existante = this.affectations[rang];
      if (existante === undefined) throw new ErreurApi(404, "organisation.affectation.introuvable");
      if (existante.fin !== null) throw new ErreurApi(422, "organisation.affectation.terminee");
      if (date <= existante.debut) throw new ErreurApi(422, "organisation.affectation.fin-invalide");
      this.affectations[rang] = { ...existante, fin: date, estOuverte: false };
    });
  }

  private trouver(id: string): Partenaire {
    const partenaire = this.partenaires.find((candidat) => candidat.id === id);
    if (partenaire === undefined) throw new ErreurApi(404, "organisation.partenaire.introuvable");
    return partenaire;
  }

  private nouvelId(): string {
    this.compteur += 1;
    return `pa-${String(this.compteur)}`;
  }

  private executer<T>(action: () => T): Promise<T> {
    try {
      return Promise.resolve(action());
    } catch (erreurLevee) {
      return Promise.reject(erreurLevee instanceof Error ? erreurLevee : new Error(String(erreurLevee)));
    }
  }
}

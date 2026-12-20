import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ConfigurationGateway } from "../../application/port/ConfigurationGateway";
import type { CatalogueTenant, ChampSaisi, Formulaire, NouveauFormulaire } from "../../domaine/modele/Formulaire";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { BlocAide, ComplementAide } from "../../domaine/modele/Aide";
import type { ContenuProfil, Session, TableauDeBord } from "../../domaine/modele/Session";

const RACINE = "/api/v1/configuration";
const FORMULAIRES = `${RACINE}/formulaires`;
const AIDES = `${RACINE}/aides`;
const PROFILS = `${RACINE}/tableau-de-bord/profils`;

/** Nombre saisi, ou absent si vide (le serveur refuse un texte non numérique par champ). */
function nombre(texte: string): number | string | undefined {
  if (texte.trim() === "") return undefined;
  const valeur = Number(texte);
  return Number.isNaN(valeur) ? texte : valeur;
}

/** Champ envoyé : les contraintes laissées vides ne sont pas transmises. */
function champ(saisi: ChampSaisi): Record<string, unknown> {
  return Object.fromEntries(Object.entries({ code: saisi.code, libelles: { "fr-CA": saisi.libelle }, type: saisi.type,
    estObligatoire: saisi.estObligatoire, longueurMaximale: nombre(saisi.longueurMaximale), minimum: nombre(saisi.minimum),
    maximum: nombre(saisi.maximum), catalogueId: saisi.catalogueId === "" ? undefined : saisi.catalogueId })
    .filter(([, valeur]) => valeur !== undefined && valeur !== ""));
}

export class ConfigurationGatewayHttp implements ConfigurationGateway {
  constructor(private readonly http: ClientHttp) {}

  lireSession(): Promise<Session> {
    return this.http.lire<Session>(`${RACINE}/session`);
  }

  async lireTableauDeBord(): Promise<TableauDeBord> {
    const lu = await this.http.lire<Partial<TableauDeBord> & Pick<TableauDeBord, "indicateurs" | "disponibles" | "estParDefaut">>(
      `${RACINE}/tableau-de-bord`);
    return { ...lu, profils: lu.profils ?? [], roles: lu.roles ?? [] };
  }

  async creerProfil(contenu: ContenuProfil): Promise<string> {
    const cree = await this.http.envoyer<{ readonly id: string }>(PROFILS, contenu);
    return cree.id;
  }

  async modifierProfil(profil: string, contenu: ContenuProfil, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${PROFILS}/${encodeURIComponent(profil)}`, contenu, version);
  }

  async retirerProfil(profil: string): Promise<void> {
    await this.http.envoyer<unknown>(`${PROFILS}/${encodeURIComponent(profil)}/retrait`);
  }

  async definirTableauDeBord(indicateurs: readonly string[]): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/tableau-de-bord`, { indicateurs });
  }

  listerFormulaires(): Promise<readonly Formulaire[]> {
    return this.http.lire<readonly Formulaire[]>(FORMULAIRES);
  }

  async creerFormulaire(nouveau: NouveauFormulaire): Promise<string> {
    return (await this.http.envoyer<{ readonly id: string }>(FORMULAIRES, { ...(nouveau.code === "" ? {} : { code: nouveau.code }),
      libelles: nouveau.libelleFr === "" ? {} : { "fr-CA": nouveau.libelleFr }, champs: nouveau.champs.map(champ) })).id;
  }

  async redigerFormulaire(formulaire: string, champs: readonly ChampSaisi[]): Promise<void> {
    await this.http.envoyer<unknown>(`${FORMULAIRES}/${encodeURIComponent(formulaire)}/brouillon`, { champs: champs.map(champ) });
  }

  async publierFormulaire(formulaire: string): Promise<void> {
    await this.http.envoyer<unknown>(`${FORMULAIRES}/${encodeURIComponent(formulaire)}/publication`, {});
  }

  async listerCatalogues(): Promise<readonly CatalogueTenant[]> {
    return (await this.http.lire<readonly CatalogueTenant[]>("/api/v1/referentiels/catalogues")).map((catalogue) => ({ id: catalogue.id,
      code: catalogue.code }));
  }

  async lireComplementAide(cle: string): Promise<ComplementAide | null> {
    try {
      return await this.http.lire<ComplementAide>(`${AIDES}/${encodeURIComponent(cle)}`);
    } catch (erreur) {
      if (erreur instanceof ErreurApi && erreur.statut === 404) return null;
      throw erreur;
    }
  }

  listerComplementsAide(): Promise<readonly ComplementAide[]> {
    return this.http.lire<readonly ComplementAide[]>(AIDES);
  }

  async definirComplementAide(cle: string, blocs: Readonly<Record<string, readonly BlocAide[]>>): Promise<void> {
    await this.http.envoyer<unknown>(`${AIDES}/${encodeURIComponent(cle)}`, { blocs });
  }

  async retirerComplementAide(cle: string): Promise<void> {
    await this.http.envoyer<unknown>(`${AIDES}/${encodeURIComponent(cle)}/retrait`);
  }
}

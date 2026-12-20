import type { CatalogueTenant, ChampSaisi, Formulaire, NouveauFormulaire } from "../../domaine/modele/Formulaire";
import type { BlocAide, ComplementAide } from "../../domaine/modele/Aide";
import type { ContenuProfil, Session, TableauDeBord } from "../../domaine/modele/Session";

/** Session de l'utilisateur et tableau de bord du tenant (MT-06 a) ; formulaires d'événement (MT-06 b) ; aides (MT-11). */
export interface ConfigurationGateway {
  lireSession(): Promise<Session>;
  lireTableauDeBord(): Promise<TableauDeBord>;
  definirTableauDeBord(indicateurs: readonly string[]): Promise<void>;
  /** Profil de composition (VF-52) : créé (identifiant rendu), remplacé sur la version lue, retiré. */
  creerProfil(contenu: ContenuProfil): Promise<string>;
  modifierProfil(profil: string, contenu: ContenuProfil, version: number): Promise<void>;
  retirerProfil(profil: string): Promise<void>;
  listerFormulaires(): Promise<readonly Formulaire[]>;
  creerFormulaire(nouveau: NouveauFormulaire): Promise<string>;
  redigerFormulaire(formulaire: string, champs: readonly ChampSaisi[]): Promise<void>;
  publierFormulaire(formulaire: string): Promise<void>;
  listerCatalogues(): Promise<readonly CatalogueTenant[]>;
  /** Complément d'aide d'un écran (MT-11) ; aucun : null (l'aide de l'éditeur suffit). */
  lireComplementAide(cle: string): Promise<ComplementAide | null>;
  listerComplementsAide(): Promise<readonly ComplementAide[]>;
  definirComplementAide(cle: string, blocs: Readonly<Record<string, readonly BlocAide[]>>): Promise<void>;
  retirerComplementAide(cle: string): Promise<void>;
}

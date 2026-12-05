import type {
  DenreeProposee, FicheRecette, FiltresBottin, NouvelleRecette, PageListe, Recette, RecetteResume, References, SaisieBrouillon,
  Substitutions, VersionRecette,
} from "../../domaine/modele/Recette";
import type { DepotPhoto, Photo } from "../../domaine/modele/Photo";

/**
 * Bottin de recettes (VF-04, EF-01 à EF-06). Toute écriture sur une recette porte sa version d'agrégat lue (`If-Match`, ADR 0040) :
 * une version dépassée est refusée (409 nommant l'auteur).
 */
export interface RecetteGateway {
  lireReferences(): Promise<References>;
  /** Au plus 20 denrées actives dont le nom ou le code contient le texte (2 caractères au moins). */
  proposerDenrees(recherche: string): Promise<readonly DenreeProposee[]>;
  listerRecettes(filtres: FiltresBottin, page: number): Promise<PageListe<RecetteResume>>;
  /** Rend l'identifiant de la recette créée. */
  creerRecette(nouvelle: NouvelleRecette): Promise<string>;
  lireRecette(id: string): Promise<Recette>;
  modifierFiche(id: string, fiche: FicheRecette, version: number): Promise<void>;
  /** Ouvre un brouillon copié de la version active ; rend son numéro. */
  ouvrirVersion(id: string, version: number): Promise<number>;
  /**
   * Contenu d'une version mis à l'échelle ; `portions` absent : les portions de base. Les composantes choisies (EF-02) remplacent
   * leur denrée prévue dans la lecture, sans changer la recette.
   */
  lireVersion(id: string, numero: number, portions: number | null, substitutions: Substitutions): Promise<VersionRecette>;
  modifierBrouillon(id: string, saisie: SaisieBrouillon, version: number): Promise<void>;
  activerBrouillon(id: string, version: number): Promise<void>;
  /** Photographies de la recette par rang (EF-07, au plus 10). */
  listerPhotos(id: string): Promise<readonly Photo[]>;
  /** Image réencodée, lue avec le jeton de la session : l'interface l'affiche par une adresse `blob:` locale. */
  lirePhoto(id: string, photoId: string): Promise<Blob>;
  ajouterPhoto(id: string, depot: DepotPhoto): Promise<Photo>;
  modifierTextePhoto(id: string, photoId: string, texteRemplacement: string, version: number): Promise<void>;
  retirerPhoto(id: string, photoId: string): Promise<void>;
}

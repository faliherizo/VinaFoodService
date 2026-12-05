import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { RecetteGateway } from "../../application/port/RecetteGateway";
import type {
  DenreeProposee, FicheRecette, FiltresBottin, NouvelleRecette, PageListe, Recette, RecetteResume, References, SaisieBrouillon,
  Substitutions, VersionRecette,
} from "../../domaine/modele/Recette";
import type { DepotPhoto, Photo } from "../../domaine/modele/Photo";
import { typeDEnvoi } from "../../domaine/regle/photos";
import type {
  DenreeProposeeDto, IdentifiantCreeDto, PageDto, PhotoDto, RecetteDto, RecetteResumeDto, ReferencesDto, VersionOuverteDto, VersionRecetteDto,
} from "../dto/RecetteDto";
import {
  versDemandeBrouillon, versDemandeFiche, versDemandeRecette, versDenreeProposee, versPage, versRecette, versReferences, versResume,
  versParametresSubstitution, versPhoto, versVersion,
} from "../mappeur/mappeurRecette";

const RECETTE = "/api/v1/recette";
const RECETTES = `${RECETTE}/recettes`;
/** Page du bottin (CA-11 : 20 par défaut). */
const TAILLE = 20;

function requete(valeurs: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(valeurs).filter(([, valeur]) => valeur !== "")).toString();
}

function recette(id: string): string {
  return `${RECETTES}/${encodeURIComponent(id)}`;
}

function photo(id: string, photoId: string): string {
  return `${recette(id)}/photos/${encodeURIComponent(photoId)}`;
}

export class RecetteGatewayHttp implements RecetteGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<References> {
    return versReferences(await this.http.lire<ReferencesDto>(`${RECETTE}/references`));
  }

  async proposerDenrees(recherche: string): Promise<readonly DenreeProposee[]> {
    const denrees = await this.http.lire<readonly DenreeProposeeDto[]>(`${RECETTE}/denrees?${requete({ recherche })}`);
    return denrees.map(versDenreeProposee);
  }

  async listerRecettes(filtres: FiltresBottin, page: number): Promise<PageListe<RecetteResume>> {
    const parametres = requete({ recherche: filtres.recherche.trim(), typePlatId: filtres.typePlatId,
      allergeneExcluId: filtres.allergeneExcluId, etat: filtres.etat, page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<RecetteResumeDto>>(`${RECETTES}?${parametres}`), versResume);
  }

  async creerRecette(nouvelle: NouvelleRecette): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(RECETTES, versDemandeRecette(nouvelle))).id;
  }

  async lireRecette(id: string): Promise<Recette> {
    return versRecette(await this.http.lire<RecetteDto>(recette(id)));
  }

  async modifierFiche(id: string, fiche: FicheRecette, version: number): Promise<void> {
    await this.http.remplacer<unknown>(recette(id), versDemandeFiche(fiche), version);
  }

  async ouvrirVersion(id: string, version: number): Promise<number> {
    return (await this.http.envoyer<VersionOuverteDto>(`${recette(id)}/versions`, undefined, version)).numero;
  }

  async lireVersion(id: string, numero: number, portions: number | null, substitutions: Substitutions): Promise<VersionRecette> {
    const parametres = new URLSearchParams(requete({ portions: portions === null ? "" : String(portions) }));
    versParametresSubstitution(substitutions).forEach((choix) => { parametres.append("substitution", choix); });
    const chemin = `${recette(id)}/versions/${String(numero)}`;
    const texte = parametres.toString();
    return versVersion(await this.http.lire<VersionRecetteDto>(texte === "" ? chemin : `${chemin}?${texte}`));
  }

  async modifierBrouillon(id: string, saisie: SaisieBrouillon, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${recette(id)}/brouillon`, versDemandeBrouillon(saisie), version);
  }

  async activerBrouillon(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${recette(id)}/brouillon/activation`, undefined, version);
  }

  async listerPhotos(id: string): Promise<readonly Photo[]> {
    return (await this.http.lire<readonly PhotoDto[]>(`${recette(id)}/photos`)).map(versPhoto);
  }

  async lirePhoto(id: string, photoId: string): Promise<Blob> {
    return (await this.http.telecharger(`${photo(id, photoId)}/contenu`)).contenu;
  }

  async ajouterPhoto(id: string, depot: DepotPhoto): Promise<Photo> {
    const chemin = `${recette(id)}/photos?${requete({ texteRemplacement: depot.texteRemplacement.trim() })}`;
    return versPhoto(await this.http.deposer<PhotoDto>(chemin, depot.fichier, typeDEnvoi(depot.fichier)));
  }

  async modifierTextePhoto(id: string, photoId: string, texteRemplacement: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(photo(id, photoId), { texteRemplacement }, version);
  }

  async retirerPhoto(id: string, photoId: string): Promise<void> {
    await this.http.supprimer(photo(id, photoId));
  }
}

import type { PageListe, ParametresAnnuaire, SaisieParametresAnnuaire } from "../../domaine/modele/Annuaire";
import type { DemandeParametresAnnuaireDto, PageDto, ParametresAnnuaireDto } from "../dto/AnnuaireDto";

/** Paramètres lus : un champ encore non configuré (nul) est un texte vide à l'écran. */
export function versParametresAnnuaire(dto: ParametresAnnuaireDto): ParametresAnnuaire {
  return {
    estActif: dto.estActif,
    url: dto.url ?? "",
    baseRecherche: dto.baseRecherche ?? "",
    attributIdentifiant: dto.attributIdentifiant ?? "",
    baseGroupes: dto.baseGroupes ?? "",
    compteService: dto.compteService ?? "",
    certificatAutorite: dto.certificatAutorite ?? "",
    secretServiceConfigure: dto.secretServiceConfigure,
    version: dto.version,
  };
}

/** Saisie → corps du remplacement, champ par champ : rien d'autre que les sept champs ne part vers l'API. */
export function versDemandeParametresAnnuaire(saisie: SaisieParametresAnnuaire): DemandeParametresAnnuaireDto {
  return {
    estActif: saisie.estActif,
    url: saisie.url,
    baseRecherche: saisie.baseRecherche,
    attributIdentifiant: saisie.attributIdentifiant,
    baseGroupes: saisie.baseGroupes,
    compteService: saisie.compteService,
    certificatAutorite: saisie.certificatAutorite,
  };
}

export function versPageListe<T>(dto: PageDto<T>): PageListe<T> {
  return { elements: dto.elements, page: dto.page, totalPages: dto.totalPages };
}

import type {
  Correspondance, LibellesSaisis, ModificationValeur, NouveauCatalogue, NouvelleCorrespondance, NouvelleValeur, PageDe,
  ValeurCatalogue,
} from "../../domaine/modele/Catalogue";
import type { CorrespondanceDto } from "../dto/CorrespondanceDto";
import type { ReponsePagineeDto } from "../dto/ReponsePagineeDto";
import type { ValeurCatalogueDto } from "../dto/ValeurCatalogueDto";

/** Un libellé anglais vide n'est pas envoyé : seul le français est obligatoire. */
export function versLibelles(saisis: LibellesSaisis): Record<string, string> {
  return saisis.anglais.trim() === "" ? { "fr-CA": saisis.francais } : { "fr-CA": saisis.francais, "en-CA": saisis.anglais };
}

export function versDemandeCatalogue(nouveau: NouveauCatalogue): Record<string, unknown> {
  return { code: nouveau.code, libelles: versLibelles(nouveau.libelles) };
}

/** Ordre et date vides ne sont pas envoyés ; un ordre saisi est transmis tel quel (le serveur le valide). */
export function versDemandeValeur(nouvelle: NouvelleValeur): Record<string, unknown> {
  return {
    code: nouvelle.code,
    libelles: versLibelles(nouvelle.libelles),
    ...(nouvelle.ordre.trim() === "" ? {} : { ordre: Number(nouvelle.ordre) }),
    ...(nouvelle.effetDu === "" ? {} : { effetDu: nouvelle.effetDu }),
  };
}

/** Un ordre vide n'est pas envoyé : le serveur range alors la valeur en tête (ordre 0). */
export function versDemandeModificationValeur(modification: ModificationValeur): Record<string, unknown> {
  return {
    libelles: versLibelles(modification.libelles),
    ...(modification.ordre.trim() === "" ? {} : { ordre: Number(modification.ordre) }),
  };
}

/** Une cible non choisie est envoyée absente : le serveur répond « valeur requise » sur `valeurId`. */
export function versDemandeCorrespondance(nouvelle: NouvelleCorrespondance): Record<string, string> {
  return {
    systemeSource: nouvelle.systemeSource,
    codeSource: nouvelle.codeSource,
    ...(nouvelle.valeurId === "" ? {} : { valeurId: nouvelle.valeurId }),
    ...(nouvelle.effetDu === "" ? {} : { effetDu: nouvelle.effetDu }),
  };
}

export function versValeur(dto: ValeurCatalogueDto): ValeurCatalogue {
  return { ...dto, effetAu: dto.effetAu ?? null };
}

export function versCorrespondance(dto: CorrespondanceDto): Correspondance {
  return { ...dto, effetAu: dto.effetAu ?? null };
}

export function versPage<D, M>(dto: ReponsePagineeDto<D>, conversion: (element: D) => M): PageDe<M> {
  return { elements: dto.elements.map(conversion), page: dto.page, totalPages: dto.totalPages };
}

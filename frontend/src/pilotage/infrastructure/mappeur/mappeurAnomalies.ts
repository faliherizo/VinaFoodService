import type { GraviteAlerte } from "../../domaine/modele/Alerte";
import type { Anomalie, EtatAnomalie, PageAnomalies, TraitementAnomalie } from "../../domaine/modele/Anomalie";
import { GRAVITES_ALERTE } from "../../domaine/regle/alertes";
import { ECRANS_ANOMALIE, estTypeAnomalie, ETATS_ANOMALIE } from "../../domaine/regle/anomalies";
import type { AnomalieDto, AnomaliesDto } from "../dto/AnomaliesDto";

function connue<T extends string>(valeurs: readonly T[], recue: string, defaut: T): T {
  return valeurs.find((valeur) => valeur === recue) ?? defaut;
}

function versAnomalie(dto: AnomalieDto): Anomalie | null {
  if (!estTypeAnomalie(dto.type)) return null;
  return { cle: dto.cle, type: dto.type, gravite: connue<GraviteAlerte>(GRAVITES_ALERTE, dto.gravite, "INFORMATION"),
    etat: connue<EtatAnomalie>(ETATS_ANOMALIE, dto.etat, "A_EXAMINER"), siteId: dto.site.id, nomSite: dto.site.nom ?? "",
    cleObjet: dto.objet.cle, nomObjet: dto.objet.nom ?? dto.objet.cle, jour: dto.jour,
    facteurs: (dto.facteurs ?? []).map((facteur) => ({ code: facteur.code, valeur: facteur.valeur })), faussees: dto.faussees ?? [],
    ecran: connue(ECRANS_ANOMALIE, dto.lien.ecran, "PRESENCES") };
}

/** Une anomalie d'un type inconnu du client (ajouté au serveur, pas encore traduit) n'est pas montrée. */
export function versPageAnomalies(dto: AnomaliesDto): PageAnomalies {
  return { anomalies: (dto.anomalies.elements ?? []).map(versAnomalie).filter((anomalie): anomalie is Anomalie => anomalie !== null),
    page: dto.anomalies.page, totalPages: dto.anomalies.totalPages, total: dto.anomalies.total, depuis: dto.depuis,
    aExaminer: dto.aExaminer, sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom ?? "" })),
    indisponibles: dto.indisponibles ?? [] };
}

/** Motif vide omis : le serveur l'exige alors pour justifier ou exclure. */
export function versDemandeTraitement(traitement: TraitementAnomalie): unknown {
  return { cle: traitement.cle, siteId: traitement.siteId, decision: traitement.decision,
    ...(traitement.motif.trim() === "" ? {} : { motif: traitement.motif }) };
}

import type { GraviteAlerte } from "../../domaine/modele/Alerte";
import type {
  Anomalie, BorneAnomalie, EtatAnomalie, PageAnomalies, ParametresAnomalies, ReglageAnomalie, SaisieParametresAnomalies, TraitementAnomalie,
  UniteReglageAnomalie,
} from "../../domaine/modele/Anomalie";
import { GRAVITES_ALERTE, versNombre } from "../../domaine/regle/alertes";
import { ECRANS_ANOMALIE, estTypeAnomalie, ETATS_ANOMALIE } from "../../domaine/regle/anomalies";
import type { AnomalieDto, AnomaliesDto, BorneAnomalieDto, ParametresAnomaliesDto } from "../dto/AnomaliesDto";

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

/**
 * Exhaustif par construction : une unité ajoutée au modèle et oubliée ici ne compile pas. Une unité inconnue masque son champ, et
 * l'enregistrement remet alors le réglage à zéro (tolérance en montant de VF-60, découverte par les essais e2e).
 */
const UNITES_CONNUES: Readonly<Record<UniteReglageAnomalie, true>> = { JOURS: true, PORTIONS: true, POURCENTAGE: true, CORRECTIONS: true,
  HEURES: true, DIXIEMES: true, PORTIONS_PAR_CONVIVE: true, MONTANT: true, SANS_OBJET: true };
const UNITES = Object.keys(UNITES_CONNUES) as readonly UniteReglageAnomalie[];

function versBorne(dto: BorneAnomalieDto): BorneAnomalie {
  return { ...dto, unite: connue(UNITES, dto.unite, "SANS_OBJET") };
}

/** Un réglage d'un type inconnu du client n'est pas montré ; il est renvoyé tel quel au remplacement par le serveur. */
export function versParametresAnomalies(dto: ParametresAnomaliesDto): ParametresAnomalies {
  const reglages = (dto.reglages ?? []).flatMap((reglage): ReglageAnomalie[] => (estTypeAnomalie(reglage.type)
    ? [{ type: reglage.type, actif: reglage.actif, seuil: versBorne(reglage.seuil), fenetre: versBorne(reglage.fenetre) }] : []));
  return { reglages, version: dto.version };
}

/** Nombres tapés convertis (illisible : nul, refusé par champ par le serveur) ; fenêtre vide : 0, celle d'un type sans fenêtre. */
export function versDemandeParametresAnomalies(saisie: SaisieParametresAnomalies): unknown {
  return { reglages: saisie.reglages.map((reglage) => ({ type: reglage.type, actif: reglage.actif, seuil: versNombre(reglage.seuil),
    fenetre: reglage.fenetre.trim() === "" ? 0 : versNombre(reglage.fenetre) })) };
}

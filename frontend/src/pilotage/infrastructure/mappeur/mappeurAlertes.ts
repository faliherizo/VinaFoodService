import type {
  Alerte, DenreeAlerte, EcranAlerte, EtatAlerte, GraviteAlerte, PageAlertes, ParametresAlertes, ReglageAlerte, SaisieParametresAlertes,
  UniteSeuil,
} from "../../domaine/modele/Alerte";
import { estTypeAlerte, ETATS_ALERTE, GRAVITES_ALERTE, versNombre } from "../../domaine/regle/alertes";
import type { AlerteDto, AlertesDto, DenreeAlerteDto, ParametresAlertesDto } from "../dto/AlertesDto";

const ECRANS: readonly EcranAlerte[] = ["LOTS", "REGISTRE_CONGELATION", "REGISTRE_SURPLUS", "INVENTAIRE", "RAPPORTS_PERTES", "ANOMALIES", "BUDGETS"];
const UNITES: readonly UniteSeuil[] = ["JOURS", "PORTIONS", "POURCENTAGE"];

function connue<T extends string>(valeurs: readonly T[], recue: string, defaut: T): T {
  return valeurs.find((valeur) => valeur === recue) ?? defaut;
}

function versAlerte(dto: AlerteDto): Alerte | null {
  if (!estTypeAlerte(dto.type)) return null;
  return { cle: dto.cle, type: dto.type, gravite: connue<GraviteAlerte>(GRAVITES_ALERTE, dto.gravite, "INFORMATION"),
    etat: connue<EtatAlerte>(ETATS_ALERTE, dto.etat, "NOUVELLE"), siteId: dto.site.id, nomSite: dto.site.nom ?? "",
    objetId: dto.objet.id, nomObjet: dto.objet.nom ?? "", echeance: dto.echeance,
    facteurs: (dto.facteurs ?? []).map((facteur) => ({ code: facteur.code, valeur: facteur.valeur })),
    ecran: connue(ECRANS, dto.lien.ecran, "INVENTAIRE") };
}

/** Une alerte d'un type inconnu du client (ajouté au serveur, pas encore traduit) n'est pas montrée. */
export function versPageAlertes(dto: AlertesDto): PageAlertes {
  return { alertes: (dto.alertes.elements ?? []).map(versAlerte).filter((alerte): alerte is Alerte => alerte !== null),
    page: dto.alertes.page, totalPages: dto.alertes.totalPages, total: dto.alertes.total,
    sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom ?? "" })), indisponibles: dto.indisponibles ?? [] };
}

export function versParametresAlertes(dto: ParametresAlertesDto): ParametresAlertes {
  const reglages = (dto.reglages ?? []).flatMap((reglage): ReglageAlerte[] => (estTypeAlerte(reglage.type)
    ? [{ ...reglage, type: reglage.type, unite: connue(UNITES, reglage.unite, "JOURS") }] : []));
  return { reglages, version: dto.version, niveaux: (dto.niveaux ?? []).map((niveau) => ({ denreeId: niveau.denreeId,
    nomDenree: niveau.nomDenree, uniteId: niveau.unitePrincipaleId, siteId: niveau.siteId, quantite: niveau.quantite })) };
}

export function versDemandeParametresAlertes(saisie: SaisieParametresAlertes): unknown {
  return { reglages: saisie.reglages.map((reglage) => ({ type: reglage.type, actif: reglage.actif, seuil: versNombre(reglage.seuil) })),
    niveaux: saisie.niveaux.map((niveau) => ({ denreeId: niveau.denreeId, siteId: niveau.siteId, quantite: versNombre(niveau.quantite) })) };
}

export function versDenreeAlerte(dto: DenreeAlerteDto): DenreeAlerte {
  return { id: dto.id, nom: dto.nom ?? "", uniteId: dto.unitePrincipaleId };
}

import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type {
  AbonnementsRoles, AccuseAlerte, CanalAvis, ChoixCanalAvis, CibleAbonnement, DenreeAlerte, FiltresAlertes, MesAbonnements, PageAlertes,
  PageAvis, ParametresAlertes, PlafondCourriels, SaisieParametresAlertes,
} from "../../domaine/modele/Alerte";
import type {
  FiltresAnomalies, PageAnomalies, ParametresAnomalies, SaisieParametresAnomalies, TraitementAnomalie,
} from "../../domaine/modele/Anomalie";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { PilotageGateway } from "../../application/port/PilotageGateway";
import type { EvolutionCouts, FormatExport, ParametresRapport, RapportCouts, ReferencesPilotage } from "../../domaine/modele/Rapport";
import type { ChoixTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";
import { versRecherche } from "../../domaine/regle/rapports";
import type {
  AbonnementsRolesDto, AlertesDto, AvisNonLusDto, CanalAvisDto, DenreeAlerteDto, MesAbonnementsDto, MesAvisDto, ParametresAlertesDto,
  PlafondCourrielsDto,
} from "../dto/AlertesDto";
import { versCanalAvis } from "../mappeur/mappeurCanalAvis";
import {
  versAbonnementsRoles, versDemandeAbonnement, versMesAbonnements, versNombreNonLus, versPageAvis,
} from "../mappeur/mappeurAbonnements";
import type { AnomaliesDto, ParametresAnomaliesDto } from "../dto/AnomaliesDto";
import type { EvolutionCoutsDto, RapportCoutsDto, ReferencesPilotageDto, TableauDeBordPilotageDto } from "../dto/PilotageDto";
import { versEvolution, versRapport, versReferences } from "../mappeur/mappeurPilotage";
import { versDemandeParametresAlertes, versDenreeAlerte, versPageAlertes, versParametresAlertes } from "../mappeur/mappeurAlertes";
import {
  versDemandeParametresAnomalies, versDemandeTraitement, versPageAnomalies, versParametresAnomalies,
} from "../mappeur/mappeurAnomalies";
import { versTableauDeBord } from "../mappeur/mappeurTableauDeBord";

const PILOTAGE = "/api/v1/pilotage";
const RAPPORT = `${PILOTAGE}/rapports/couts`;
const ALERTES = `${PILOTAGE}/alertes`;
const ANOMALIES = `${PILOTAGE}/anomalies`;
/** Événement du flux du compteur des avis non lus (VF-77) ; les autres événements sont ignorés. */
const EVENEMENT_NON_LUS = "non-lus";
/** Lignes par page : celles que le graphique de comparaison montre sans défilement. */
const TAILLE = "20";

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(parametres).toString();
}

/** Filtres des anomalies non vides, dans l'ordre de l'adresse ; la liste y ajoute sa page et sa taille, l'export non (VF-83). */
function rechercheAnomalies(
  { siteId, type, etat, depuis, page, taille }: FiltresAnomalies & { readonly page?: string; readonly taille?: string },
): string {
  return requete(Object.fromEntries(Object.entries({ siteId, type, etat, depuis, page, taille })
    .filter((entree): entree is [string, string] => entree[1] !== undefined && entree[1] !== "")));
}

export class PilotageGatewayHttp implements PilotageGateway {
  constructor(private readonly http: ClientHttp) {}

  async references(): Promise<ReferencesPilotage> {
    return versReferences(await this.http.lire<ReferencesPilotageDto>(`${PILOTAGE}/references`));
  }

  async rapport(parametres: ParametresRapport, page: number): Promise<RapportCouts> {
    const recherche = requete({ ...versRecherche(parametres), page: String(page), taille: TAILLE });
    return versRapport(await this.http.lire<RapportCoutsDto>(`${RAPPORT}?${recherche}`));
  }

  async evolution(parametres: ParametresRapport, jusquAu: string, nombre: number): Promise<EvolutionCouts> {
    const recherche = requete({ rapport: parametres.rapport, periodicite: parametres.periodicite, jusquAu, nombre: String(nombre),
      ...(parametres.siteId === "" ? {} : { siteId: parametres.siteId }) });
    return versEvolution(await this.http.lire<EvolutionCoutsDto>(`${RAPPORT}/evolution?${recherche}`));
  }

  exporter(parametres: ParametresRapport, format: FormatExport): Promise<FichierTelecharge> {
    return this.http.telecharger(`${RAPPORT}/export.${format}?${requete(versRecherche(parametres))}`);
  }

  async tableauDeBord(choix: ChoixTableau): Promise<TableauDeBordPilotage> {
    const recherche = requete({ ...(choix.profil === null ? {} : { profil: choix.profil }),
      ...(choix.siteId === null ? {} : { siteId: choix.siteId }) });
    return versTableauDeBord(await this.http.lire<TableauDeBordPilotageDto>(`${PILOTAGE}/tableau-de-bord${recherche === "" ? "" : `?${recherche}`}`));
  }

  async alertes(filtres: FiltresAlertes, page: number, taille: number): Promise<PageAlertes> {
    const recherche = requete(Object.fromEntries(Object.entries({ siteId: filtres.siteId, type: filtres.type, gravite: filtres.gravite,
      etat: filtres.etat, page: String(page), taille: String(taille) }).filter(([, valeur]) => valeur !== "")));
    return versPageAlertes(await this.http.lire<AlertesDto>(`${ALERTES}?${recherche}`));
  }

  async accuser(accuse: AccuseAlerte): Promise<void> {
    await this.http.envoyer<unknown>(`${ALERTES}/accuses`, { cle: accuse.cle, siteId: accuse.siteId, etat: accuse.etat,
      ...(accuse.motif.trim() === "" ? {} : { motif: accuse.motif }) });
  }

  async parametresAlertes(): Promise<ParametresAlertes> {
    return versParametresAlertes(await this.http.lire<ParametresAlertesDto>(`${ALERTES}/parametres`));
  }

  async remplacerParametresAlertes(saisie: SaisieParametresAlertes, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${ALERTES}/parametres`, versDemandeParametresAlertes(saisie), version);
  }

  async denreesAlertes(texte: string): Promise<readonly DenreeAlerte[]> {
    return (await this.http.lire<readonly DenreeAlerteDto[]>(`${ALERTES}/denrees?${requete({ texte })}`)).map(versDenreeAlerte);
  }
  async mesAbonnements(): Promise<MesAbonnements> {
    return versMesAbonnements(await this.http.lire<MesAbonnementsDto>(`${ALERTES}/abonnements/moi`));
  }

  async remplacerMesAbonnements(cibles: readonly CibleAbonnement[]): Promise<void> {
    await this.http.remplacer<unknown>(`${ALERTES}/abonnements/moi`, versDemandeAbonnement(cibles));
  }

  async abonnementsRoles(): Promise<AbonnementsRoles> {
    return versAbonnementsRoles(await this.http.lire<AbonnementsRolesDto>(`${ALERTES}/abonnements/roles`));
  }

  async remplacerAbonnementsRole(roleId: string, cibles: readonly CibleAbonnement[]): Promise<void> {
    await this.http.remplacer<unknown>(`${ALERTES}/abonnements/roles/${encodeURIComponent(roleId)}`, versDemandeAbonnement(cibles));
  }

  async mesAvis(page: number, taille: number): Promise<PageAvis> {
    return versPageAvis(await this.http.lire<MesAvisDto>(`${ALERTES}/avis?${requete({ page: String(page), taille: String(taille) })}`));
  }

  async marquerAvisLu(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${ALERTES}/avis/${encodeURIComponent(id)}/lecture`);
  }

  async avisNonLus(): Promise<number> {
    return (await this.http.lire<AvisNonLusDto>(`${ALERTES}/avis/non-lus`)).nonLus;
  }

  suivreAvisNonLus(surNombre: (nombre: number) => void, signal: AbortSignal): Promise<void> {
    return this.http.ecouter(`${ALERTES}/avis/non-lus/flux`, (evenement) => {
      const nombre = evenement.nom === EVENEMENT_NON_LUS ? versNombreNonLus(JSON.parse(evenement.donnees) as AvisNonLusDto) : null;
      if (nombre !== null) surNombre(nombre);
    }, signal);
  }

  async canalAvis(): Promise<CanalAvis> {
    return versCanalAvis(await this.http.lire<CanalAvisDto>(`${ALERTES}/avis/canal`));
  }

  async choisirCanalAvis(choix: ChoixCanalAvis): Promise<void> {
    await this.http.remplacer<unknown>(`${ALERTES}/avis/canal`, choix);
  }

  async plafondCourriels(): Promise<PlafondCourriels> {
    return this.http.lire<PlafondCourrielsDto>(`${ALERTES}/avis/plafond-courriels`);
  }

  async fixerPlafondCourriels(plafondQuotidien: number): Promise<void> {
    await this.http.remplacer<unknown>(`${ALERTES}/avis/plafond-courriels`, { plafondQuotidien });
  }


  async anomalies(filtres: FiltresAnomalies, page: number, taille: number): Promise<PageAnomalies> {
    const recherche = rechercheAnomalies({ ...filtres, page: String(page), taille: String(taille) });
    return versPageAnomalies(await this.http.lire<AnomaliesDto>(`${ANOMALIES}?${recherche}`));
  }

  exporterAnomalies(filtres: FiltresAnomalies): Promise<FichierTelecharge> {
    const recherche = rechercheAnomalies(filtres);
    return this.http.telecharger(`${ANOMALIES}/export.csv${recherche === "" ? "" : `?${recherche}`}`);
  }

  async traiterAnomalie(traitement: TraitementAnomalie): Promise<void> {
    await this.http.envoyer<unknown>(`${ANOMALIES}/traitements`, versDemandeTraitement(traitement));
  }

  async parametresAnomalies(): Promise<ParametresAnomalies> {
    return versParametresAnomalies(await this.http.lire<ParametresAnomaliesDto>(`${ANOMALIES}/parametres`));
  }

  async remplacerParametresAnomalies(saisie: SaisieParametresAnomalies, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${ANOMALIES}/parametres`, versDemandeParametresAnomalies(saisie), version);
  }
}

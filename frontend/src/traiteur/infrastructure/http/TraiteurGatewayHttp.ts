import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { TraiteurGateway } from "../../application/port/TraiteurGateway";
import type {
  CoutEstime, DecisionDemande, DemandeAExaminer, DemandeEstimation, Denree, DetailDemande, EtatDemande, ImputationTraiteur, MaDemande,
  Mets, NouvelleDemande, PageListe, ParametresTraiteur, ReferencesTraiteur, SaisieDemande, SaisieImputationTraiteur,
  SaisieParametresTraiteur,
} from "../../domaine/modele/Traiteur";
import type {
  CoutEstimeDto, DemandeAExaminerDto, DenreeTraiteurDto, DetailDemandeDto, IdentifiantCreeTraiteurDto, ImputationTraiteurDto,
  MaDemandeDto, MetsTraiteurDto, PageTraiteurDto, ParametresTraiteurDto, ReferencesTraiteurDto,
} from "../dto/TraiteurDto";
import {
  nombreSaisi, versCoutEstime, versDemandeAExaminer, versDemandeCreation, versDemandeDecision, versDemandeDetails,
  versDemandeEstimation, versDemandeImputation, versDetail, versImputation, versMaDemande, versPage, versReferences,
} from "../mappeur/mappeurTraiteur";

const TRAITEUR = "/api/v1/traiteur";
/** Taille des pages lues : celle des listes de l'interface. */
const TAILLE = "10";

function requete(parametres: readonly (readonly [string, string])[]): string {
  return new URLSearchParams(parametres.map(([cle, valeur]) => [cle, valeur])).toString();
}

function cheminDemande(demandeId: string): string {
  return `${TRAITEUR}/demandes/${encodeURIComponent(demandeId)}`;
}

export class TraiteurGatewayHttp implements TraiteurGateway {
  constructor(private readonly http: ClientHttp) {}

  async references(): Promise<ReferencesTraiteur> {
    return versReferences(await this.http.lire<ReferencesTraiteurDto>(`${TRAITEUR}/references`));
  }

  async mesDemandes(page: number): Promise<PageListe<MaDemande>> {
    const parametres = requete([["page", String(page)], ["taille", TAILLE]]);
    return versPage(await this.http.lire<PageTraiteurDto<MaDemandeDto>>(`${TRAITEUR}/mes-demandes?${parametres}`), versMaDemande);
  }

  async deposer(nouvelle: NouvelleDemande): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeTraiteurDto>(`${TRAITEUR}/demandes`, versDemandeCreation(nouvelle))).id;
  }

  async modifier(demandeId: string, saisie: SaisieDemande): Promise<void> {
    await this.http.remplacer<unknown>(cheminDemande(demandeId), versDemandeDetails(saisie));
  }

  async annuler(demandeId: string): Promise<void> {
    await this.http.envoyer<unknown>(`${cheminDemande(demandeId)}/annulation`);
  }

  async retirerAvis(demandeId: string): Promise<void> {
    await this.http.supprimer(`${cheminDemande(demandeId)}/avis-courriel`);
  }

  async demandes(siteId: string, etats: readonly EtatDemande[], page: number): Promise<PageListe<DemandeAExaminer>> {
    const parametres = requete([["siteId", siteId], ...etats.map((etat) => ["etats", etat] as const), ["page", String(page)],
      ["taille", TAILLE]]);
    return versPage(await this.http.lire<PageTraiteurDto<DemandeAExaminerDto>>(`${TRAITEUR}/demandes?${parametres}`),
      versDemandeAExaminer);
  }

  async demande(demandeId: string): Promise<DetailDemande> {
    return versDetail(await this.http.lire<DetailDemandeDto>(cheminDemande(demandeId)));
  }

  async decider(decision: DecisionDemande): Promise<void> {
    await this.http.envoyer<unknown>(`${cheminDemande(decision.demandeId)}/decisions`, versDemandeDecision(decision));
  }

  async servir(demandeId: string): Promise<void> {
    await this.http.envoyer<unknown>(`${cheminDemande(demandeId)}/service`);
  }

  async estimer(demande: DemandeEstimation): Promise<CoutEstime> {
    return versCoutEstime(await this.http.envoyer<CoutEstimeDto>(`${TRAITEUR}/estimations`, versDemandeEstimation(demande)));
  }

  async mets(page: number): Promise<PageListe<Mets>> {
    const parametres = requete([["page", String(page)], ["taille", TAILLE]]);
    return versPage(await this.http.lire<PageTraiteurDto<MetsTraiteurDto>>(`${TRAITEUR}/mets?${parametres}`),
      (mets) => ({ id: mets.id, nom: mets.nom }));
  }

  async denrees(texte: string): Promise<readonly Denree[]> {
    return (await this.http.lire<readonly DenreeTraiteurDto[]>(`${TRAITEUR}/denrees?${requete([["texte", texte]])}`))
      .map((denree) => ({ id: denree.id, nom: denree.nom, unitePrincipaleId: denree.unitePrincipaleId }));
  }

  async lireParametres(): Promise<ParametresTraiteur> {
    const dto = await this.http.lire<ParametresTraiteurDto>(`${TRAITEUR}/parametres`);
    return { delaiMinimalHeures: dto.delaiMinimalHeures, avisCourrielResident: dto.avisCourrielResident === true,
      version: dto.version };
  }

  async remplacerParametres(saisie: SaisieParametresTraiteur, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${TRAITEUR}/parametres`, { delaiMinimalHeures: nombreSaisi(saisie.delaiMinimalHeures),
      avisCourrielResident: saisie.avisCourrielResident }, version);
  }

  async lireImputation(): Promise<ImputationTraiteur> {
    return versImputation(await this.http.lire<ImputationTraiteurDto>(`${TRAITEUR}/parametres/imputation`));
  }

  async remplacerImputation(saisie: SaisieImputationTraiteur, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${TRAITEUR}/parametres/imputation`, versDemandeImputation(saisie), version);
  }
}

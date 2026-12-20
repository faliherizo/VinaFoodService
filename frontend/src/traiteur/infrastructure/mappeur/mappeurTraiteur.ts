import type {
  CoutEstime, CoutService, DecisionDemande, DemandeAExaminer, DemandeEstimation, DetailDemande, ImputationTraiteur,
  LignePropositionSaisie, MaDemande, NouvelleDemande, PageListe, Reference, ReferencesTraiteur, SaisieDemande, SaisieImputationTraiteur,
} from "../../domaine/modele/Traiteur";
import { nombrePages } from "../../domaine/regle/traiteur";
import type {
  CoutEstimeDto, CoutServiceTraiteurDto, DemandeAExaminerDto, DetailDemandeDto, ImputationTraiteurDto, MaDemandeDto, PageTraiteurDto,
  ReferenceTraiteurDto, ReferencesTraiteurDto,
} from "../dto/TraiteurDto";

type Demande = Readonly<Record<string, unknown>>;

interface DemandeImputation {
  readonly categorie: string;
  readonly forfaits: readonly { readonly typeTraiteurId: string; readonly montantParPersonne: number | null }[];
}

/** Un texte vide est envoyé `null` : le serveur nomme le champ à corriger. */
function texteOuNull(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie.trim();
}

/** Un nombre saisi vide est envoyé `null` ; la virgule décimale est acceptée ; sinon tel quel, sans troncature. */
export function nombreSaisi(saisie: string): number | null {
  return saisie.trim() === "" ? null : Number(saisie.trim().replace(",", "."));
}

function versReference(dto: ReferenceTraiteurDto): Reference {
  return { id: dto.id, code: dto.code, libelles: { ...(dto.libelles ?? {}) }, estEnVigueur: dto.enVigueur };
}

/** Un rôle non désigné rend une liste vide (ou absente) : jamais d'erreur. */
export function versReferences(dto: ReferencesTraiteurDto): ReferencesTraiteur {
  return { typesTraiteur: (dto.typesTraiteur ?? []).map(versReference), unites: (dto.unites ?? []).map(versReference),
    sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom })), delaiMinimalHeures: dto.delaiMinimalHeures,
    avisCourrielResident: dto.avisCourrielResident === true, cataloguesManquants: [...(dto.cataloguesManquants ?? [])] };
}

export function versPage<D, M>(dto: PageTraiteurDto<D>, conversion: (element: D) => M): PageListe<M> {
  return { elements: (dto.elements ?? []).map(conversion), page: dto.page, totalPages: nombrePages(dto.total, dto.taille),
    total: dto.total };
}

export function versMaDemande(dto: MaDemandeDto): MaDemande {
  return { id: dto.id, siteId: dto.siteId, nomSite: dto.nomSite, typeTraiteurId: dto.typeTraiteurId, date: dto.date, heure: dto.heure,
    personnes: dto.personnes, lieu: dto.lieu, restrictions: dto.restrictions ?? null, remarques: dto.remarques ?? null, etat: dto.etat,
    message: dto.message ?? null, demandeeLe: dto.demandeeLe, courrielAvis: dto.courrielAvis ?? null };
}

export function versDemandeAExaminer(dto: DemandeAExaminerDto): DemandeAExaminer {
  return { id: dto.id, typeTraiteurId: dto.typeTraiteurId, date: dto.date, heure: dto.heure, personnes: dto.personnes,
    demandeur: dto.demandeur ?? null, etat: dto.etat, demandeeLe: dto.demandeeLe, avisCourriel: dto.avisCourriel === true };
}

/** Partie facultative du détail : absente ou nulle, elle est rendue nulle. */
function facultatif<D, M>(dto: D | null | undefined, vers: (present: D) => M): M | null {
  return dto === undefined || dto === null ? null : vers(dto);
}

export function versCoutEstime(dto: CoutEstimeDto): CoutEstime {
  return { montant: dto.montant ?? null, estPartiel: dto.estPartiel };
}

export function versDetail(dto: DetailDemandeDto): DetailDemande {
  return { id: dto.id, siteId: dto.siteId, typeTraiteurId: dto.typeTraiteurId, date: dto.date, heure: dto.heure,
    personnes: dto.personnes, lieu: dto.lieu, restrictions: dto.restrictions ?? null, remarques: dto.remarques ?? null, etat: dto.etat,
    demandeur: dto.demandeur ?? null, demandeeLe: dto.demandeeLe, message: dto.message ?? null,
    proposition: (dto.proposition ?? []).map((ligne) => ({ nature: ligne.nature, objetId: ligne.objetId, nom: ligne.nom,
      quantite: ligne.quantite, uniteId: ligne.uniteId ?? null })),
    coutEstime: facultatif(dto.coutEstime, versCoutEstime),
    historique: (dto.historique ?? []).map((etape) => ({ etat: etape.etat, le: etape.le, message: etape.message ?? null })),
    avisCourriel: dto.avisCourriel === true,
    coutService: facultatif(dto.coutService, versCoutService) };
}

export function versCoutService(dto: CoutServiceTraiteurDto): CoutService {
  return { reference: dto.reference, categorie: dto.categorie, etabliLe: dto.etabliLe, valeurSorties: dto.valeurSorties ?? null,
    forfaitParPersonne: dto.forfaitParPersonne ?? null, personnes: dto.personnes ?? null, montant: dto.montant ?? null };
}

export function versImputation(dto: ImputationTraiteurDto): ImputationTraiteur {
  return { categorie: dto.categorie, version: dto.version,
    forfaits: (dto.forfaits ?? []).map((forfait) => ({ typeTraiteurId: forfait.typeTraiteurId,
      montantParPersonne: forfait.montantParPersonne })) };
}

/**
 * Imputation telle que le serveur l'attend : chaque type est transmis à son rang, pour que l'erreur nommée par le serveur
 * (`forfaits[rang]`) désigne le bon champ ; un forfait laissé vide vaut 0, comme un type sans forfait.
 */
export function versDemandeImputation(saisie: SaisieImputationTraiteur): DemandeImputation {
  return { categorie: saisie.categorie, forfaits: saisie.forfaits.map((forfait) => ({ typeTraiteurId: forfait.typeTraiteurId,
    montantParPersonne: forfait.montantParPersonne.trim() === "" ? 0 : nombreSaisi(forfait.montantParPersonne) })) };
}

/** Détails d'une demande tels que le serveur les attend ; sans adresse d'avis, celle donnée auparavant est retirée. */
export function versDemandeDetails(saisie: SaisieDemande): Demande {
  return { typeTraiteurId: texteOuNull(saisie.typeTraiteurId), date: texteOuNull(saisie.date), heure: texteOuNull(saisie.heure),
    personnes: nombreSaisi(saisie.personnes), lieu: texteOuNull(saisie.lieu), restrictions: texteOuNull(saisie.restrictions),
    remarques: texteOuNull(saisie.remarques), courrielAvis: texteOuNull(saisie.courrielAvis),
    consentementAvis: saisie.consentementAvis };
}

export function versDemandeCreation(nouvelle: NouvelleDemande): Demande {
  return { siteId: texteOuNull(nouvelle.siteId), ...versDemandeDetails(nouvelle) };
}

function versLignesProposees(lignes: readonly LignePropositionSaisie[]): readonly Demande[] {
  return lignes.map((ligne) => ({ nature: ligne.nature, objetId: ligne.objetId, quantite: nombreSaisi(ligne.quantite) }));
}

/** Une acceptation porte sa proposition ; un refus ou une précision, son message seulement. */
export function versDemandeDecision(decision: DecisionDemande): Demande {
  const message = texteOuNull(decision.message);
  return decision.decision === "ACCEPTER"
    ? { decision: decision.decision, message, proposition: versLignesProposees(decision.proposition) }
    : { decision: decision.decision, message };
}

export function versDemandeEstimation(demande: DemandeEstimation): Demande {
  return { siteId: demande.siteId, date: demande.date, proposition: versLignesProposees(demande.proposition) };
}

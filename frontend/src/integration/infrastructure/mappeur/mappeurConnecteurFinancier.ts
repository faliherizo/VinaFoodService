import type {
  CapaciteComptable, ChargementComptable, ConnecteurFinancier, Correspondance, EnvoiComptable, EnvoiSecret,
  EtatEnvoiComptable, LigneRejetee, ProfilOData, ReglageFinancier, SanteFinanciere, TypeChargement, TypeCorrespondance,
} from "../../domaine/modele/ConnecteurFinancier";
import type {
  ChargementComptableDto, ConnecteurFinancierDto, CorrespondanceDto, EnvoiComptableDto, LigneRejeteeDto, ProfilODataDto,
} from "../dto/ConnecteurFinancierDto";

function versReglage(reglage: ConnecteurFinancierDto["reglage"]): ReglageFinancier {
  return { protocole: reglage.protocole, adresse: reglage.adresse ?? null, jeton: reglage.jeton ?? null, secret: reglage.secret ?? null,
    capacites: reglage.capacites as readonly CapaciteComptable[], frequenceBudgetsHeures: reglage.frequenceBudgetsHeures,
    frequenceFacturesHeures: reglage.frequenceFacturesHeures, actif: reglage.actif };
}

function versSante(sante: ConnecteurFinancierDto["sante"]): SanteFinanciere {
  return { dernierSucces: sante.dernierSucces ?? null, dernierEchec: sante.dernierEchec ?? null, dernierCode: sante.dernierCode ?? null,
    echecsConsecutifs: sante.echecsConsecutifs, ouvertJusqua: sante.ouvertJusqua ?? null };
}

export function versConnecteurFinancier(dto: ConnecteurFinancierDto): ConnecteurFinancier {
  const { prochains, fraicheur } = dto;
  return {
    reglage: versReglage(dto.reglage),
    sante: versSante(dto.sante),
    prochains: { budgets: prochains.budgets ?? null, factures: prochains.factures ?? null, paiements: prochains.paiements ?? null },
    fraicheur: { dernierChargement: fraicheur.dernierChargement ?? null, dernierEchec: fraicheur.dernierEchec ?? null,
      enRetard: fraicheur.enRetard },
    version: dto.version,
  };
}

export function versEnvoiComptable(dto: EnvoiComptableDto): EnvoiComptable {
  const { suivi } = dto;
  return { id: dto.id, type: dto.type, reference: dto.reference, etat: suivi.etat as EtatEnvoiComptable, essais: suivi.essais,
    prochainEssai: suivi.prochainEssai ?? null, dernierCode: suivi.dernierCode ?? null, programmeLe: suivi.programmeLe,
    envoyeLe: suivi.envoyeLe ?? null };
}

export function versChargementComptable(dto: ChargementComptableDto): ChargementComptable {
  return { id: dto.id, type: dto.type as TypeChargement, declenchement: dto.declenchement, fin: dto.fin, echec: dto.echec ?? null,
    ...dto.compteurs };
}

export function versLigneRejetee(dto: LigneRejeteeDto): LigneRejetee {
  return { rang: dto.rang, reference: dto.reference ?? null, motif: dto.motif };
}

export function versCorrespondance(dto: CorrespondanceDto): Correspondance {
  return { type: dto.type as TypeCorrespondance, code: dto.code, interne: dto.interne };
}

export function versProfilOData(dto: ProfilODataDto): ProfilOData {
  return { collections: dto.collections, champs: dto.champs, filtreIncremental: dto.filtreIncremental,
    envoiSecret: dto.envoiSecret as EnvoiSecret, version: dto.version };
}

/** Corps du remplacement : la version voyage en If-Match, jamais dans le corps. */
export function versCorpsProfilOData(profil: ProfilOData): Omit<ProfilODataDto, "version"> {
  return { collections: profil.collections, champs: profil.champs, filtreIncremental: profil.filtreIncremental,
    envoiSecret: profil.envoiSecret };
}

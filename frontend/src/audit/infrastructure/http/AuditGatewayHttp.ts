import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { AuditGateway } from "../../application/port/AuditGateway";
import type { AttestationIsolement, Consultation, CriteresConsultations } from "../../domaine/modele/Preuves";
import type { CriteresJournal, DemandeExportJournal, EntreeJournal, Page, VerificationChaine, VersionJournal } from "../../domaine/modele/Journal";
import type { CriteresSaisies, TraceSaisie } from "../../domaine/modele/Saisies";
import type { TraceSaisieDto } from "../dto/SaisiesDto";
import type { EcartDto, EntreeJournalDto, PageDto, VerificationDto } from "../dto/JournalDto";

const RACINE = "/api/v1/audit/configuration";
const AUDIT = "/api/v1/audit";

function requete(valeurs: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(valeurs).filter(([, valeur]) => valeur.trim() !== "")).toString();
}

function entree(dto: EntreeJournalDto): EntreeJournal {
  return { rang: dto.rang, horodatage: dto.horodatage, acteur: dto.acteur, domaine: dto.domaine, objet: dto.objet, version: dto.version,
    contenu: dto.contenu, empreinte: dto.empreinte };
}

function trace(dto: TraceSaisieDto): TraceSaisie {
  return { id: dto.id, nature: dto.nature, objet: dto.objet, siteId: dto.siteId ?? null, jour: dto.jour ?? null, valeur: dto.valeur ?? null,
    contenu: dto.contenu, saisieLe: dto.saisieLe, auteur: { nom: dto.auteur.nom ?? null, roles: dto.auteur.roles } };
}

export class AuditGatewayHttp implements AuditGateway {
  constructor(private readonly http: ClientHttp) {}

  async lister(criteres: CriteresJournal, page: number): Promise<Page<EntreeJournal>> {
    const dto = await this.http.lire<PageDto<EntreeJournalDto>>(`${RACINE}?${requete({ ...criteres, page: String(page) })}`);
    return { ...dto, elements: dto.elements.map(entree) };
  }

  async versions(famille: string, objet: string, page: number): Promise<Page<VersionJournal>> {
    const dto = await this.http.lire<PageDto<{ readonly entree: EntreeJournalDto; readonly ecarts: readonly EcartDto[] }>>(
      `${RACINE}/versions?${requete({ famille, objet, page: String(page) })}`);
    return { ...dto, elements: dto.elements.map((version) => ({ entree: entree(version.entree), ecarts: version.ecarts.map((ecart) => ({
      chemin: ecart.chemin, nature: ecart.nature, avant: ecart.avant ?? null, apres: ecart.apres ?? null })) })) };
  }

  async verifier(): Promise<VerificationChaine> {
    const dto = await this.http.lire<VerificationDto>(`${RACINE}/verification`);
    return { estIntegre: dto.estIntegre, entrees: dto.entrees, premierRangAltere: dto.premierRangAltere ?? null };
  }

  exporter(demande: DemandeExportJournal): Promise<FichierTelecharge> {
    return this.http.telecharger(`${RACINE}/exports`, Object.fromEntries(Object.entries(demande).filter(([, valeur]) => valeur !== "")));
  }

  consultations(criteres: CriteresConsultations, page: number): Promise<Page<Consultation>> {
    return this.http.lire<Page<Consultation>>(`${AUDIT}/consultations?${requete({ ...criteres, page: String(page) })}`);
  }

  isolement(): Promise<AttestationIsolement> {
    return this.http.lire<AttestationIsolement>(`${AUDIT}/isolement`);
  }

  dossierPreuves(debut: string, fin: string): Promise<FichierTelecharge> {
    return this.http.telecharger(`${AUDIT}/preuves`, Object.fromEntries(Object.entries({ debut, fin }).filter(([, valeur]) => valeur !== "")));
  }

  async saisies(criteres: CriteresSaisies, page: number, taille: number): Promise<Page<TraceSaisie>> {
    const dto = await this.http.lire<PageDto<TraceSaisieDto>>(`${AUDIT}/saisies?${requete({ ...criteres, page: String(page),
      taille: String(taille) })}`);
    return { ...dto, elements: dto.elements.map(trace) };
  }
}

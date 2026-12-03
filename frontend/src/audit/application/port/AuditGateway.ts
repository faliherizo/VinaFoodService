import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { AttestationIsolement, Consultation, CriteresConsultations } from "../../domaine/modele/Preuves";
import type { CriteresJournal, DemandeExportJournal, EntreeJournal, Page, VerificationChaine, VersionJournal } from "../../domaine/modele/Journal";

/** Journal de configuration du tenant (MT-05, UI-43). */
export interface AuditGateway {
  lister(criteres: CriteresJournal, page: number): Promise<Page<EntreeJournal>>;
  versions(famille: string, objet: string, page: number): Promise<Page<VersionJournal>>;
  verifier(): Promise<VerificationChaine>;
  exporter(demande: DemandeExportJournal): Promise<FichierTelecharge>;
  /** Journal des consultations sensibles, attestation d'isolement et dossier de preuves d'une période (MT-09 c, UI-49). */
  consultations(criteres: CriteresConsultations, page: number): Promise<Page<Consultation>>;
  isolement(): Promise<AttestationIsolement>;
  dossierPreuves(debut: string, fin: string): Promise<FichierTelecharge>;
}

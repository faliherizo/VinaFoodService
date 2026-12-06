import type { AuditGateway } from "../audit/application/port/AuditGateway";
import type { CriteresJournal, DemandeExportJournal, EntreeJournal, Page, VerificationChaine, VersionJournal } from "../audit/domaine/modele/Journal";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { AttestationIsolement, Consultation, CriteresConsultations } from "../audit/domaine/modele/Preuves";
import type { CriteresSaisies, TraceSaisie } from "../audit/domaine/modele/Saisies";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";

/** Doublure en mémoire du journal : entrées et versions fixées par le test, mêmes refus par champ que l'API. */
export class AuditMemoire implements AuditGateway {
  entrees: EntreeJournal[] = [];
  versionsFixees: VersionJournal[] = [];
  pagesDeVersions = 1;
  verification: VerificationChaine = { estIntegre: true, entrees: 0, premierRangAltere: null };
  readonly exports: DemandeExportJournal[] = [];

  lister(criteres: CriteresJournal, page: number): Promise<Page<EntreeJournal>> {
    if (criteres.debut !== "" && criteres.fin !== "" && criteres.fin < criteres.debut) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "fin", code: "audit.journal.periode-invalide" }]));
    }
    const retenues = this.entrees.filter((entree) => criteres.famille === "" || entree.domaine.startsWith(criteres.famille));
    return Promise.resolve({ elements: retenues.slice((page - 1) * 20, page * 20), page, totalPages: Math.ceil(retenues.length / 20),
      total: retenues.length });
  }

  versions(_famille: string, _objet: string, page: number): Promise<Page<VersionJournal>> {
    return Promise.resolve({ elements: [...this.versionsFixees], page, totalPages: this.pagesDeVersions, total: this.versionsFixees.length });
  }

  verifier(): Promise<VerificationChaine> {
    return Promise.resolve(this.verification);
  }

  exporter(demande: DemandeExportJournal): Promise<FichierTelecharge> {
    if (demande.debut === "") {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "debut", code: "audit.journal.debut-requis" }]));
    }
    this.exports.push(demande);
    return Promise.resolve({ nom: `journal.${demande.format.toLowerCase()}`, contenu: new Blob(["journal"]) });
  }

  consultationsFixees: Consultation[] = [];
  attestation: AttestationIsolement = { estConforme: true, roleSansContournement: true, inspecteLe: "2026-11-12T21:00:00Z",
    tables: [{ table: "patient.patient", rlsActive: true, rlsForcee: true, politique: true, suppression: false }] };
  /** Simule un utilisateur sans la permission audit.preuves.exporter. */
  isolementRefuse = false;
  readonly dossiers: { readonly debut: string; readonly fin: string }[] = [];

  consultations(criteres: CriteresConsultations, page: number): Promise<Page<Consultation>> {
    if (criteres.debut !== "" && criteres.fin !== "" && criteres.fin < criteres.debut) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "fin", code: "audit.journal.periode-invalide" }]));
    }
    const retenues = this.consultationsFixees.filter((consultation) => criteres.acteur === "" || consultation.acteur === criteres.acteur);
    return Promise.resolve({ elements: retenues.slice((page - 1) * 20, page * 20), page, totalPages: Math.ceil(retenues.length / 20),
      total: retenues.length });
  }

  isolement(): Promise<AttestationIsolement> {
    if (this.isolementRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve(this.attestation);
  }

  dossierPreuves(debut: string, fin: string): Promise<FichierTelecharge> {
    if (debut === "") {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "debut", code: "audit.journal.debut-requis" }]));
    }
    this.dossiers.push({ debut, fin });
    return Promise.resolve({ nom: `dossier-preuves-${debut}_${fin}.zip`, contenu: new Blob(["zip"]) });
  }

  tracesSaisies: TraceSaisie[] = [];
  readonly demandesSaisies: { criteres: CriteresSaisies; page: number; taille: number }[] = [];

  saisies(criteres: CriteresSaisies, page: number, taille: number): Promise<Page<TraceSaisie>> {
    this.demandesSaisies.push({ criteres, page, taille });
    if (criteres.debut !== "" && criteres.fin !== "" && criteres.fin < criteres.debut) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "fin", code: "audit.journal.periode-invalide" }]));
    }
    const retenues = this.tracesSaisies.filter((trace) => (criteres.nature === "" || trace.nature === criteres.nature)
      && (criteres.objet === "" || trace.objet === criteres.objet));
    return Promise.resolve({ elements: retenues.slice((page - 1) * taille, page * taille), page,
      totalPages: Math.max(1, Math.ceil(retenues.length / taille)), total: retenues.length });
  }
}

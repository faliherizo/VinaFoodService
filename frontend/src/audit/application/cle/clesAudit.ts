import type { CriteresJournal } from "../../domaine/modele/Journal";
import type { CriteresConsultations } from "../../domaine/modele/Preuves";

/** Clés de cache, toujours préfixées du tenant. */
export const clesAudit = {
  tout: (locataire: string) => ["audit", locataire] as const,
  journal: (locataire: string, criteres: CriteresJournal, page: number) =>
    ["audit", locataire, "journal", criteres.famille, criteres.acteur, criteres.debut, criteres.fin, page] as const,
  versions: (locataire: string, famille: string, objet: string, page: number) => ["audit", locataire, "versions", famille, objet, page] as const,
  verification: (locataire: string) => ["audit", locataire, "verification"] as const,
  consultations: (locataire: string, criteres: CriteresConsultations, page: number) =>
    ["audit", locataire, "consultations", criteres.acteur, criteres.debut, criteres.fin, page] as const,
  isolement: (locataire: string) => ["audit", locataire, "isolement"] as const,
};

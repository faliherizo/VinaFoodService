import type { ParametresRapport } from "../../domaine/modele/Rapport";
import type { ChoixTableau } from "../../domaine/modele/TableauDeBord";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesPilotage = {
  references: (locataire: string) => ["pilotage", locataire, "references"] as const,
  rapport: (locataire: string, parametres: ParametresRapport, page: number) =>
    ["pilotage", locataire, "rapports", parametres.rapport, parametres.periodicite, parametres.periodeA, parametres.periodeB,
      parametres.axe, parametres.siteId, page] as const,
  evolution: (locataire: string, parametres: ParametresRapport, jusquAu: string, nombre: number) =>
    ["pilotage", locataire, "evolutions", parametres.rapport, parametres.periodicite, parametres.siteId, jusquAu, nombre] as const,
  tableau: (locataire: string, choix: ChoixTableau) => ["pilotage", locataire, "tableau-de-bord", choix.profil, choix.siteId] as const,
};

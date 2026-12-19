import type { DemandeRecommandations } from "../../domaine/modele/Recommandation";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesMenu = {
  cycles: (locataire: string) => ["menu", locataire, "cycles"] as const,
  pageCycles: (locataire: string, siteId: string, page: number) => ["menu", locataire, "cycles", "liste", siteId, page] as const,
  cycle: (locataire: string, id: string) => ["menu", locataire, "cycles", id] as const,
  calendrier: (locataire: string, id: string, du: string) => ["menu", locataire, "cycles", id, "calendrier", du] as const,
  calage: (locataire: string, siteId: string, debut: string) => ["menu", locataire, "calage", siteId, debut] as const,
  journees: (locataire: string) => ["menu", locataire, "journees-thematiques"] as const,
  sites: (locataire: string) => ["menu", locataire, "sites"] as const,
  references: (locataire: string) => ["menu", locataire, "references"] as const,
  mets: (locataire: string) => ["menu", locataire, "mets"] as const,
  pageMets: (locataire: string, typePlatId: string, page: number) => ["menu", locataire, "mets", typePlatId, page] as const,
  controles: (locataire: string, id: string) => ["menu", locataire, "cycles", id, "controles"] as const,
  coutPrevisionnel: (locataire: string, id: string) => ["menu", locataire, "cycles", id, "cout-previsionnel"] as const,
  popularites: (locataire: string, id: string) => ["menu", locataire, "cycles", id, "popularites"] as const,
  modifications: (locataire: string, id: string, page: number) => ["menu", locataire, "cycles", id, "modifications", page] as const,
  recommandations: (locataire: string, demande: DemandeRecommandations) => ["menu", locataire, "cycles", demande.cycleId, "recommandations",
    demande.strategie, demande.date, demande.horizonJours] as const,
  decisions: (locataire: string, id: string, page: number) => ["menu", locataire, "cycles", id, "decisions", page] as const,
  scenarios: (locataire: string, id: string, page: number) => ["menu", locataire, "cycles", id, "simulations", "liste", page] as const,
  scenario: (locataire: string, id: string, scenario: string) => ["menu", locataire, "cycles", id, "simulations", scenario] as const,
  comparaison: (locataire: string, id: string, scenarios: readonly string[]) => ["menu", locataire, "cycles", id, "simulations",
    "comparaison", ...scenarios] as const,
  menuDuJour: (locataire: string, siteId: string, jour: string) => ["menu", locataire, "menu-du-jour", siteId, jour] as const,
  strategies: (locataire: string) => ["menu", locataire, "strategies"] as const,
  regles: (locataire: string) => ["menu", locataire, "regles"] as const,
};

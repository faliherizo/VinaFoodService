import type { CriteresReleves } from "../../domaine/modele/Licences";

/** Clés de cache de la console : préfixées de la portée plateforme (aucun tenant). */
export const clesPlateforme = {
  tout: () => ["plateforme"] as const,
  registre: (page: number) => ["plateforme", "locataires", page] as const,
  locataire: (id: string) => ["plateforme", "locataire", id] as const,
  destruction: (id: string) => ["plateforme", "destruction", id] as const,
  fournisseur: (id: string) => ["plateforme", "fournisseur-identite", id] as const,
  modules: (id: string) => ["plateforme", "modules", id] as const,
  modulesPlateforme: () => ["plateforme", "modules-plateforme"] as const,
  offres: () => ["plateforme", "offres"] as const,
  abonnement: (id: string) => ["plateforme", "abonnement", id] as const,
  taxes: () => ["plateforme", "taxes"] as const,
  prefactures: (periode: string) => ["plateforme", "prefactures", periode] as const,
  relevesLicences: (id: string, criteres: CriteresReleves, page: number) =>
    ["plateforme", "releves-licences", id, criteres.du, criteres.au, page] as const,
};

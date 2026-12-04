import type { CriteresReleves } from "../../domaine/modele/Licences";

/** Clés de cache de l'historique des licences, toujours préfixées du tenant. */
export const clesLicences = {
  releves: (locataire: string, criteres: CriteresReleves, page: number) => ["licences", locataire, "releves", criteres.du, criteres.au, page] as const,
};

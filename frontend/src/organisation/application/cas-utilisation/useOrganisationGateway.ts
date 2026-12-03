import { createContext, useContext } from "react";
import type { OrganisationGateway } from "../port/OrganisationGateway";

export const ContexteOrganisation = createContext<OrganisationGateway | null>(null);

export function useOrganisationGateway(): OrganisationGateway {
  const gateway = useContext(ContexteOrganisation);
  if (gateway === null) throw new Error("ContexteOrganisation absent : composer l'application avec ses fournisseurs.");
  return gateway;
}

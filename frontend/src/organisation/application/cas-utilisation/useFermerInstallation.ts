import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

interface Fermeture {
  readonly installation: string;
  readonly date: string;
}

/** Ferme une installation (dernier jour exclu) puis invalide la liste du tenant. */
export function useFermerInstallation(): UseMutationResult<void, Error, Fermeture> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (fermeture: Fermeture) => gateway.fermerInstallation(fermeture.installation, fermeture.date),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.installations(session.locataire()) }),
  });
}

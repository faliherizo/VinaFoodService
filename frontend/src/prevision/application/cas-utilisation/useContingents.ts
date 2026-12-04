import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Contingent, NouveauContingent, NouvelleCedule, Site } from "../../domaine/modele/Contingent";
import { clesPrevision } from "../cle/clesPrevision";
import { usePrevisionGateway } from "./usePrevisionGateway";

/** Contingents du tenant, par nom, avec leurs cédules. */
export function useContingents(): UseQueryResult<readonly Contingent[]> {
  const gateway = usePrevisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.contingents(session.locataire()), queryFn: () => gateway.listerContingents() });
}

/** Sites du tenant (le serveur ne rend que ceux de la portée de l'utilisatrice). */
export function useSites(): UseQueryResult<readonly Site[]> {
  const gateway = usePrevisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.sites(session.locataire()), queryFn: () => gateway.listerSites() });
}

function useInvaliderContingents(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesPrevision.contingents(session.locataire()) });
}

/** Crée un contingent puis invalide la liste du tenant. */
export function useCreerContingent(): UseMutationResult<string, Error, NouveauContingent> {
  const gateway = usePrevisionGateway();
  const invalider = useInvaliderContingents();
  return useMutation({ mutationFn: (nouveau: NouveauContingent) => gateway.creerContingent(nouveau), onSuccess: invalider });
}

/** Ajoute une cédule au contingent puis invalide la liste du tenant. */
export function useAjouterCedule(contingent: string): UseMutationResult<string, Error, NouvelleCedule> {
  const gateway = usePrevisionGateway();
  const invalider = useInvaliderContingents();
  return useMutation({ mutationFn: (nouvelle: NouvelleCedule) => gateway.ajouterCedule(contingent, nouvelle), onSuccess: invalider });
}

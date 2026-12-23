import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { EvenementSecurite, PageEvenements, Rapport, ReglesDetection, RubriquesSaisies, Seuils } from "../../domaine/modele/Incident";
import { clesIncident } from "../cle/clesIncident";
import { useIncidentGateway } from "./useIncidentGateway";

export function useSeuils(): UseQueryResult<Seuils> {
  const gateway = useIncidentGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIncident.seuils(session.locataire()), queryFn: () => gateway.seuils() });
}

export function useRegistreEvenements(page: number): UseQueryResult<PageEvenements> {
  const gateway = useIncidentGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIncident.registre(session.locataire(), page), queryFn: () => gateway.lister(page) });
}

export function useEvenement(id: string): UseQueryResult<EvenementSecurite> {
  const gateway = useIncidentGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIncident.evenement(session.locataire(), id), queryFn: () => gateway.lire(id) });
}

/** Toute commande relit les seuils, le registre et la fiche. */
function useRelecture(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesIncident.tout(session.locataire()) });
}

/** Règles saisies et version lue (ADR 0040). */
export interface RemplacementSeuils {
  readonly regles: ReglesDetection;
  readonly version: number;
}

export function useRemplacerSeuils(): UseMutationResult<void, Error, RemplacementSeuils> {
  const gateway = useIncidentGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: ({ regles, version }: RemplacementSeuils) => gateway.remplacerSeuils(regles, version), onSuccess: relire });
}

export function useCompleterRubriques(id: string): UseMutationResult<void, Error, RubriquesSaisies> {
  const gateway = useIncidentGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (rubriques: RubriquesSaisies) => gateway.completer(id, rubriques), onSuccess: relire });
}

export function useClore(id: string): UseMutationResult<void, Error, Rapport> {
  const gateway = useIncidentGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (rapport: Rapport) => gateway.clore(id, rapport), onSuccess: relire });
}

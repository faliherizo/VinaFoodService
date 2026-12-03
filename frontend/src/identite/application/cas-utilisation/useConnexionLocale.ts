import { useMutation, useQuery, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../../domaine/modele/ConnexionLocale";
import type { IssueConnexion } from "../../domaine/modele/SecondFacteur";
import { clesIdentite } from "../cle/clesIdentite";
import { useConnexionLocaleGateway } from "./useConnexionLocaleGateway";
import { useOuvertureSession } from "./useOuvertureSession";

/** Ouvre la session du compte local, ou rend le défi du second facteur exigé hors réseau (VM-06). */
export function useOuvrirSessionLocale(): UseMutationResult<IssueConnexion, Error, IdentifiantsLocaux> {
  const gateway = useConnexionLocaleGateway();
  return useOuvertureSession((identifiants) => gateway.ouvrirSession(identifiants));
}

export function useDemanderReinitialisation(): UseMutationResult<void, Error, DemandeReinitialisation> {
  const gateway = useConnexionLocaleGateway();
  return useMutation({ mutationFn: (demande: DemandeReinitialisation) => gateway.demanderReinitialisation(demande) });
}

export function useDefinirMotDePasse(): UseMutationResult<void, Error, DefinitionMotDePasse> {
  const gateway = useConnexionLocaleGateway();
  return useMutation({ mutationFn: (definition: DefinitionMotDePasse) => gateway.definirMotDePasse(definition) });
}

/** Politique de mot de passe de l'organisation, lue avant toute session ; aucun code : aucune lecture. */
export function usePolitiqueMotDePasse(organisation: string): UseQueryResult<PolitiqueMotDePasse> {
  const gateway = useConnexionLocaleGateway();
  return useQuery({ queryKey: clesIdentite.politiqueMotDePasse(organisation), enabled: organisation !== "",
    queryFn: () => gateway.politique(organisation) });
}

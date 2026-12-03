import { useQuery, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import type { IdentifiantsLocaux } from "../../domaine/modele/ConnexionLocale";
import type { IssueConnexion, ModesConnexion } from "../../domaine/modele/SecondFacteur";
import { clesIdentite } from "../cle/clesIdentite";
import { useConnexionAnnuaireGateway } from "./useConnexionAnnuaireGateway";
import { useOuvertureSession } from "./useOuvertureSession";

/** Modes de connexion de l'organisation, lus avant toute session (VM-06, CA-1) ; aucun code : aucune lecture. */
export function useModesConnexion(organisation: string): UseQueryResult<ModesConnexion> {
  const gateway = useConnexionAnnuaireGateway();
  return useQuery({ queryKey: clesIdentite.modesConnexion(organisation), enabled: organisation !== "",
    queryFn: () => gateway.modes(organisation) });
}

/** Ouvre la session par l'annuaire de l'organisme, ou rend le défi du second facteur exigé hors réseau (CA-2, CA-7). */
export function useOuvrirSessionAnnuaire(): UseMutationResult<IssueConnexion, Error, IdentifiantsLocaux> {
  const gateway = useConnexionAnnuaireGateway();
  return useOuvertureSession((identifiants) => gateway.ouvrirSession(identifiants));
}

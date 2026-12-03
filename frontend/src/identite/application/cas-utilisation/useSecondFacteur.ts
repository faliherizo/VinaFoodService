import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  ConfirmationEnrolement, EnrolementSecondFacteur, EtatSecondFacteur, VerificationSecondFacteur,
} from "../../domaine/modele/SecondFacteur";
import { estSessionLocale } from "../../domaine/regle/sessionLocale";
import { clesIdentite } from "../cle/clesIdentite";
import { useSecondFacteurGateway } from "./useSecondFacteurGateway";

/** Présente le code avec le défi ; le jeton rendu ouvre la session, les données en cache d'une session précédente étant oubliées. */
export function useVerifierSecondFacteur(): UseMutationResult<void, Error, VerificationSecondFacteur> {
  const gateway = useSecondFacteurGateway();
  const session = useSession();
  const requetes = useQueryClient();
  return useMutation({
    mutationFn: async (verification: VerificationSecondFacteur) => {
      const jeton = await gateway.verifier(verification);
      requetes.removeQueries();
      session.ouvrir(jeton);
    },
  });
}

/**
 * État du second facteur, lu pour une session de la plateforme seulement (locale ou annuaire) : une session d'un fournisseur
 * d'identité fédéré porte son propre second facteur (ADR 0036), rien n'est à demander à l'API.
 */
export function useEtatSecondFacteur(): UseQueryResult<EtatSecondFacteur> {
  const gateway = useSecondFacteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.secondFacteur(session.locataire()), enabled: estSessionLocale(session.jeton()),
    queryFn: () => gateway.etat() });
}

/**
 * Démarre l'enrôlement sur le mot de passe ressaisi ; le secret rendu et le mot de passe ne sont conservés que par la mutation : jamais
 * en cache, dans l'URL ni dans le stockage.
 */
export function useDemarrerEnrolement(): UseMutationResult<EnrolementSecondFacteur, Error, string> {
  const gateway = useSecondFacteurGateway();
  return useMutation({ mutationFn: (motDePasse: string) => gateway.demarrerEnrolement(motDePasse) });
}

/** Confirme l'enrôlement par un premier code ; les codes de secours ne sont conservés que par la mutation, puis l'état est relu. */
export function useConfirmerEnrolement(): UseMutationResult<readonly string[], Error, ConfirmationEnrolement> {
  const gateway = useSecondFacteurGateway();
  const session = useSession();
  const requetes = useQueryClient();
  return useMutation({ mutationFn: (confirmation: ConfirmationEnrolement) => gateway.confirmerEnrolement(confirmation),
    onSuccess: () => requetes.invalidateQueries({ queryKey: clesIdentite.secondFacteur(session.locataire()) }) });
}

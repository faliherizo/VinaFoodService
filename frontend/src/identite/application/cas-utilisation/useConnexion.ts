import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { OrganisationConnexion, OrganisationListee, ProfilConnexion } from "../../domaine/modele/Connexion";
import { clesIdentite } from "../cle/clesIdentite";
import { useConnexionGateway } from "./useConnexionGateway";

export function useProfilsConnexion(): UseQueryResult<readonly ProfilConnexion[]> {
  const gateway = useConnexionGateway();
  return useQuery({ queryKey: clesIdentite.profilsConnexion(), queryFn: () => gateway.profils() });
}

/** Ouvre la session du profil choisi ; les données en cache d'une session précédente sont oubliées. */
export function useOuvrirSession(): UseMutationResult<void, Error, string> {
  const gateway = useConnexionGateway();
  const session = useSession();
  const requetes = useQueryClient();
  return useMutation({
    mutationFn: async (profil: string) => {
      const jeton = await gateway.ouvrir(profil);
      requetes.removeQueries();
      session.ouvrir(jeton);
    },
  });
}

/** Organisation atteinte par son lien direct (MT-12 a) ; aucun code : aucune lecture. */
export function useOrganisationConnexion(code: string | null): UseQueryResult<OrganisationConnexion | null> {
  const gateway = useConnexionGateway();
  const valeur = code ?? "";
  return useQuery({ queryKey: clesIdentite.organisation(valeur), enabled: valeur !== "", queryFn: () => gateway.organisation(valeur) });
}

/** La personne que le fournisseur vient d'authentifier a-t-elle un compte (MT-12 a, CA-4) ? Lu une fois la session ouverte. */
export function useCompteRattache(estSessionOuverte: boolean): UseQueryResult<boolean> {
  const gateway = useConnexionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.compte(session.locataire()), enabled: estSessionOuverte, retry: false,
    queryFn: () => gateway.estRattachee() });
}

/** Rattache l'identité connectée au compte invité (CA-8), puis relit le compte. */
export function useAccepterInvitation(): UseMutationResult<void, Error, string> {
  const gateway = useConnexionGateway();
  const session = useSession();
  const requetes = useQueryClient();
  return useMutation({ mutationFn: (code: string) => gateway.accepterInvitation(code),
    onSuccess: () => requetes.invalidateQueries({ queryKey: clesIdentite.compte(session.locataire()) }) });
}

/** Organisations proposées au choix avant la connexion (MT-12 b) ; masquées par défaut. */
export function useOrganisationsListees(): UseQueryResult<readonly OrganisationListee[]> {
  const gateway = useConnexionGateway();
  return useQuery({ queryKey: clesIdentite.organisations(), queryFn: () => gateway.organisations() });
}

/** Délai d'inactivité du tenant en millisecondes (B.8.3, ST-25) ; lu pour une session de tenant seulement. */
export function useDelaiInactiviteTenant(): number | null {
  const gateway = useConnexionGateway();
  const session = useSession();
  const estTenant = session.estOuverte() && session.portee() === "locataire";
  const lecture = useQuery({ queryKey: clesIdentite.delaiInactivite(session.locataire()), enabled: estTenant, retry: false,
    queryFn: () => gateway.delaiInactivite() });
  return estTenant && lecture.data !== undefined ? lecture.data * 60_000 : null;
}

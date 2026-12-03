import { useQuery, useQueryClient, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { clesIdentite } from "../cle/clesIdentite";
import { useFournisseurIdentite } from "./useFournisseurIdentite";

/** Le fournisseur d'identité de l'organisation répond-il (ST-14) ? */
export function useDisponibiliteFournisseur(): UseQueryResult<boolean> {
  const fournisseur = useFournisseurIdentite();
  return useQuery({ queryKey: clesIdentite.fournisseurIdentite(), queryFn: () => fournisseur.estDisponible() });
}

/**
 * Retour du fournisseur : le code est échangé une seule fois (état PKCE vérifié), les données d'une session précédente sont oubliées et
 * la session de l'onglet s'ouvre ; rend la page demandée avant la connexion.
 */
export function useRetourOrganisation(code: string, etat: string): UseQueryResult<string> {
  const fournisseur = useFournisseurIdentite();
  const session = useSession();
  const requetes = useQueryClient();
  return useQuery({ queryKey: clesIdentite.retourOrganisation(code), staleTime: Infinity, gcTime: Infinity, retry: false,
    queryFn: async () => {
      const resultat = await fournisseur.echanger(code, etat);
      requetes.removeQueries({ predicate: (requete) => requete.queryKey[0] !== "identite" });
      session.ouvrir(resultat.jeton);
      return resultat.retour;
    } });
}

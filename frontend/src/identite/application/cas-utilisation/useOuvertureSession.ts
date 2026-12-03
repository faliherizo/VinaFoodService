import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { IdentifiantsLocaux } from "../../domaine/modele/ConnexionLocale";
import type { IssueAuthentification, IssueConnexion } from "../../domaine/modele/SecondFacteur";

/**
 * Authentification par mot de passe (locale ou annuaire) : un jeton ouvre la session, les données en cache d'une session précédente
 * étant oubliées ; un défi est rendu à l'écran, qui demande le second facteur (VM-06, CA-7) sans rien conserver ailleurs.
 */
export function useOuvertureSession(ouvrir: (identifiants: IdentifiantsLocaux) => Promise<IssueAuthentification>):
UseMutationResult<IssueConnexion, Error, IdentifiantsLocaux> {
  const session = useSession();
  const requetes = useQueryClient();
  return useMutation({
    mutationFn: async (identifiants: IdentifiantsLocaux): Promise<IssueConnexion> => {
      const issue = await ouvrir(identifiants);
      if (issue.nature === "defi") return issue;
      requetes.removeQueries();
      session.ouvrir(issue.jeton);
      return { nature: "ouverte" };
    },
  });
}

import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { SaisieAjustement, SaisieParametres } from "../../domaine/modele/Inventaire";
import { clesInventaire } from "../cle/clesInventaire";
import { useInventaireGateway } from "./useInventaireGateway";

interface Ajustement {
  readonly siteId: string;
  readonly saisie: SaisieAjustement;
}

/** Ajoute un ajustement motivé au journal, puis relit tout l'inventaire du tenant (valeurs, positions, mouvements, bilan). */
export function useAjuster(): UseMutationResult<string, Error, Ajustement> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ siteId, saisie }: Ajustement) => gateway.ajuster(siteId, saisie),
    onSuccess: () => client.invalidateQueries({ queryKey: clesInventaire.tout(session.locataire()) }) });
}

interface RemplacementParametres {
  readonly saisie: SaisieParametres;
  readonly version: number;
}

/** Remplace les paramètres sur la version lue ; le seuil change les alertes : tout est relu. */
export function useRemplacerParametres(): UseMutationResult<void, Error, RemplacementParametres> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ saisie, version }: RemplacementParametres) => gateway.remplacerParametres(saisie, version),
    onSuccess: () => client.invalidateQueries({ queryKey: clesInventaire.tout(session.locataire()) }) });
}

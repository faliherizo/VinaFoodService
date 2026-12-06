import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { SaisieAjustement, SaisieCongelation, SaisieLot, SaisieParametres } from "../../domaine/modele/Inventaire";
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

interface InscriptionLot {
  readonly siteId: string;
  readonly saisie: SaisieLot;
}

/** Inscrit en lot une partie du stock hors lot, puis relit l'inventaire du site. */
export function useInscrireLot(): UseMutationResult<string, Error, InscriptionLot> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ siteId, saisie }: InscriptionLot) => gateway.inscrireLot(siteId, saisie),
    onSuccess: (_id, { siteId }) => client.invalidateQueries({ queryKey: clesInventaire.site(session.locataire(), siteId) }) });
}

interface Congelation {
  readonly siteId: string;
  readonly saisie: SaisieCongelation;
}

/** Inscrit une congélation (la date limite est calculée par le serveur), puis relit le registre et les lots du site. */
export function useCongeler(): UseMutationResult<string, Error, Congelation> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ siteId, saisie }: Congelation) => gateway.congeler(siteId, saisie),
    onSuccess: (_id, { siteId }) => client.invalidateQueries({ queryKey: clesInventaire.site(session.locataire(), siteId) }) });
}

interface Retrait {
  readonly siteId: string;
  readonly congelationId: string;
  readonly quantite: string;
}

/** Sort des portions d'un surplus congelé, puis relit le registre du site. */
export function useRetirerCongelation(): UseMutationResult<void, Error, Retrait> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ congelationId, quantite }: Retrait) => gateway.retirerCongelation(congelationId, quantite),
    onSuccess: (_rien, { siteId }) => client.invalidateQueries({ queryKey: clesInventaire.site(session.locataire(), siteId) }) });
}

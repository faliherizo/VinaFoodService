import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Destinataires, PageNotifications } from "../../domaine/modele/Notification";
import { clesNotification } from "../cle/clesNotification";
import { useNotificationGateway } from "./useNotificationGateway";

export function useDestinataires(): UseQueryResult<Destinataires> {
  const gateway = useNotificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotification.destinataires(session.locataire()), queryFn: () => gateway.lireDestinataires() });
}

export function useBoiteEnvoi(page: number): UseQueryResult<PageNotifications> {
  const gateway = useNotificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotification.boite(session.locataire(), page), queryFn: () => gateway.listerNotifications(page) });
}

export function useDefinirDestinataires(): UseMutationResult<void, Error, Readonly<Record<string, readonly string[]>>> {
  const gateway = useNotificationGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (destinataires: Readonly<Record<string, readonly string[]>>) => gateway.definirDestinataires(destinataires),
    onSuccess: () => client.invalidateQueries({ queryKey: clesNotification.destinataires(session.locataire()) }) });
}

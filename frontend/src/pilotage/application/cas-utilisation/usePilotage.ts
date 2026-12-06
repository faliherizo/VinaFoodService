import { keepPreviousData, skipToken, useMutation, useQuery, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { EvolutionCouts, FormatExport, ParametresRapport, RapportCouts, ReferencesPilotage } from "../../domaine/modele/Rapport";
import type { ChoixTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

/** Périodes de l'évolution affichée (EF-16). */
export const PERIODES_EVOLUTION = 6;

/** Sites de la portée et choix offerts par le serveur. */
export function useReferencesPilotage(): UseQueryResult<ReferencesPilotage> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.references(session.locataire()), queryFn: () => gateway.references() });
}

/** Page du rapport ; rien n'est demandé tant que l'utilisateur ne l'a pas produit. */
export function useRapportCouts(parametres: ParametresRapport | null, page: number): UseQueryResult<RapportCouts> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({
    queryKey: parametres === null ? ["pilotage", session.locataire(), "rapports", "aucun"] : clesPilotage.rapport(session.locataire(), parametres, page),
    queryFn: parametres === null ? skipToken : () => gateway.rapport(parametres, page),
  });
}

/** Évolution jusqu'à la période comparée (B, sinon A) ; demandée avec le rapport. */
export function useEvolutionCouts(parametres: ParametresRapport): UseQueryResult<EvolutionCouts> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const jusquAu = parametres.periodeB === "" ? parametres.periodeA : parametres.periodeB;
  return useQuery({ queryKey: clesPilotage.evolution(session.locataire(), parametres, jusquAu, PERIODES_EVOLUTION),
    queryFn: () => gateway.evolution(parametres, jusquAu, PERIODES_EVOLUTION) });
}

interface DemandeExport {
  readonly parametres: ParametresRapport;
  readonly format: FormatExport;
}

/** Export du rapport entier, téléchargé par requête authentifiée. */
export function useExporterRapport(): UseMutationResult<FichierTelecharge, Error, DemandeExport> {
  const gateway = usePilotageGateway();
  return useMutation({ mutationFn: ({ parametres, format }: DemandeExport) => gateway.exporter(parametres, format) });
}

/** Tableau de bord du profil et du site choisis (EF-60) ; relu à chaque retour sur l'écran. */
export function useTableauDeBord(choix: ChoixTableau): UseQueryResult<TableauDeBordPilotage> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.tableau(session.locataire(), choix), queryFn: () => gateway.tableauDeBord(choix),
    placeholderData: keepPreviousData });
}

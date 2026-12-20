import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Congelation, FiltreLots, Lot, ReferencesCongelation,
  LigneBilan, Mouvement, PageListe, ParametresInventaire, Periode, PositionDenree, ReferencesInventaire, SyntheseSite, ValeurSite,
} from "../../domaine/modele/Inventaire";
import { clesInventaire } from "../cle/clesInventaire";
import { useInventaireGateway } from "./useInventaireGateway";

export function useReferencesInventaire(): UseQueryResult<ReferencesInventaire> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

export function useParametresInventaire(): UseQueryResult<ParametresInventaire> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** Sites de la portée et la valeur de leur inventaire (EF-31). */
export function useValeursSites(): UseQueryResult<readonly ValeurSite[]> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.valeurs(session.locataire()), queryFn: () => gateway.listerValeurs() });
}

/** Synthèse du site ; rien n'est demandé sans site. */
export function useSyntheseSite(siteId: string): UseQueryResult<SyntheseSite> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.synthese(session.locataire(), siteId), queryFn: () => gateway.lireSynthese(siteId),
    enabled: siteId !== "" });
}

export function usePositions(siteId: string, page: number): UseQueryResult<PageListe<PositionDenree>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.positions(session.locataire(), siteId, page), queryFn: () => gateway.listerPositions(siteId, page) });
}

export function useMouvements(siteId: string, periode: Periode, page: number): UseQueryResult<PageListe<Mouvement>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.mouvements(session.locataire(), siteId, periode, page),
    queryFn: () => gateway.listerMouvements(siteId, periode, page) });
}

export function useBilan(siteId: string, periode: Periode, page: number): UseQueryResult<PageListe<LigneBilan>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.bilan(session.locataire(), siteId, periode, page),
    queryFn: () => gateway.lireBilan(siteId, periode, page) });
}

/**
 * Lots du site (VF-12, EF-34), du premier périmé ; `aEcheance` : seulement ceux qui approchent de leur échéance ; `numero` : ceux dont
 * le numéro de lot du fournisseur le contient (rappel, VF-55).
 */
export function useLots(siteId: string, filtre: FiltreLots, page: number): UseQueryResult<PageListe<Lot>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.lots(session.locataire(), siteId, filtre, page),
    queryFn: () => gateway.listerLots(siteId, filtre, page) });
}

/** Lieux, durées de conservation et surplus congelables du site ; rien n'est demandé sans site. */
export function useReferencesCongelation(siteId: string): UseQueryResult<ReferencesCongelation> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.referencesCongelation(session.locataire(), siteId),
    queryFn: () => gateway.lireReferencesCongelation(siteId), enabled: siteId !== "" });
}

/** Registre de congélation du site (EF-44) ; `tout` : retirés compris. */
export function useCongelations(siteId: string, tout: boolean, page: number): UseQueryResult<PageListe<Congelation>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.congelations(session.locataire(), siteId, tout, page),
    queryFn: () => gateway.listerCongelations(siteId, tout, page), enabled: siteId !== "" });
}

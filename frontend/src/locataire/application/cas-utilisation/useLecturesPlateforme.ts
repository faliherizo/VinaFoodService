import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import type { Abonnement, FournisseurIdentiteTenant, Destruction, Locataire, ModuleLocataire, ModulePlateforme, Offre, PageLocataires, Prefacture, Taxe }
  from "../../domaine/modele/Locataire";
import type { CriteresReleves, PageReleves } from "../../domaine/modele/Licences";
import { clesPlateforme } from "../cle/clesPlateforme";
import { usePlateformeGateway } from "./usePlateformeGateway";

export function useRegistreLocataires(page: number): UseQueryResult<PageLocataires> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.registre(page), queryFn: () => gateway.lister(page) });
}

export function useLocataire(id: string): UseQueryResult<Locataire> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.locataire(id), queryFn: () => gateway.lire(id) });
}

export function useDestruction(id: string): UseQueryResult<Destruction | null> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.destruction(id), queryFn: () => gateway.destruction(id) });
}

export function useModulesLocataire(id: string): UseQueryResult<readonly ModuleLocataire[]> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.modules(id), queryFn: () => gateway.modules(id) });
}

export function useModulesPlateforme(): UseQueryResult<readonly ModulePlateforme[]> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.modulesPlateforme(), queryFn: () => gateway.modulesPlateforme() });
}

export function useOffres(): UseQueryResult<readonly Offre[]> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.offres(), queryFn: () => gateway.offres() });
}

export function useAbonnement(id: string): UseQueryResult<Abonnement> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.abonnement(id), queryFn: () => gateway.abonnement(id) });
}

export function useTaxes(): UseQueryResult<readonly Taxe[]> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.taxes(), queryFn: () => gateway.taxes() });
}

export function usePrefactures(periode: string): UseQueryResult<readonly Prefacture[]> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.prefactures(periode), queryFn: () => gateway.prefactures(periode), enabled: periode !== "" });
}

export function useFournisseurIdentiteTenant(id: string): UseQueryResult<FournisseurIdentiteTenant | null> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.fournisseur(id), queryFn: () => gateway.fournisseurIdentite(id) });
}

export function useRelevesLicencesLocataire(id: string, criteres: CriteresReleves, page: number): UseQueryResult<PageReleves> {
  const gateway = usePlateformeGateway();
  return useQuery({ queryKey: clesPlateforme.relevesLicences(id, criteres, page), queryFn: () => gateway.relevesLicences(id, criteres, page) });
}

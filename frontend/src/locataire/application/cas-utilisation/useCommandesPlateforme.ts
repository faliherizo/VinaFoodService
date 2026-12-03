import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { ContenuOffre, FournisseurIdentiteTenant, ContenuTaxe, FormatPrefactures, NouveauLocataire, NouvelleOffre, NouvelleTaxe, TarifSaisi }
  from "../../domaine/modele/Locataire";
import { clesPlateforme } from "../cle/clesPlateforme";
import { usePlateformeGateway } from "./usePlateformeGateway";

/** Toute commande de la console relit le registre, la fiche et la destruction. */
function useRelecture(): () => Promise<void> {
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesPlateforme.tout() });
}

export function useInscrireLocataire(): UseMutationResult<string, Error, NouveauLocataire> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (nouveau: NouveauLocataire) => gateway.inscrire(nouveau), onSuccess: relire });
}

export function useSuspendreLocataire(id: string): UseMutationResult<void, Error, string> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (motif: string) => gateway.suspendre(id, motif), onSuccess: relire });
}

export function useReactiverLocataire(id: string): UseMutationResult<void, Error, void> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: () => gateway.reactiver(id), onSuccess: relire });
}

export function useDemanderDestruction(id: string): UseMutationResult<void, Error, { readonly motif: string; readonly code: string }> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: ({ motif, code }: { readonly motif: string; readonly code: string }) =>
    gateway.demanderDestruction(id, motif, code), onSuccess: relire });
}

export function useApprouverDestruction(id: string): UseMutationResult<void, Error, void> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: () => gateway.approuverDestruction(id), onSuccess: relire });
}

export function useDefinirModules(id: string): UseMutationResult<void, Error, readonly string[]> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (inactifs: readonly string[]) => gateway.definirModules(id, inactifs), onSuccess: relire });
}

export function useCreerOffre(): UseMutationResult<string, Error, NouvelleOffre> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (nouvelle: NouvelleOffre) => gateway.creerOffre(nouvelle), onSuccess: relire });
}

export function useModifierOffre(id: string): UseMutationResult<void, Error, ContenuOffre> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (contenu: ContenuOffre) => gateway.modifierOffre(id, contenu), onSuccess: relire });
}

export function useAttribuerOffre(id: string): UseMutationResult<void, Error, string | null> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (offre: string | null) => gateway.attribuerOffre(id, offre), onSuccess: relire });
}

export function useDefinirTarif(offre: string): UseMutationResult<void, Error, TarifSaisi> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (tarif: TarifSaisi) => gateway.definirTarif(offre, tarif), onSuccess: relire });
}

export function useCreerTaxe(): UseMutationResult<string, Error, NouvelleTaxe> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (nouvelle: NouvelleTaxe) => gateway.creerTaxe(nouvelle), onSuccess: relire });
}

export function useModifierTaxe(id: string): UseMutationResult<void, Error, ContenuTaxe> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (contenu: ContenuTaxe) => gateway.modifierTaxe(id, contenu), onSuccess: relire });
}

export function useCalculerPrefactures(): UseMutationResult<number, Error, string> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (periode: string) => gateway.calculerPrefactures(periode), onSuccess: relire });
}

export function useValiderPrefacture(): UseMutationResult<void, Error, string> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (id: string) => gateway.validerPrefacture(id), onSuccess: relire });
}

export function useExporterPrefactures(): UseMutationResult<FichierTelecharge, Error, { readonly periode: string; readonly format: FormatPrefactures }> {
  const gateway = usePlateformeGateway();
  return useMutation({ mutationFn: ({ periode, format }: { readonly periode: string; readonly format: FormatPrefactures }) =>
    gateway.exporterPrefactures(periode, format) });
}

export function useDefinirFournisseurIdentite(id: string): UseMutationResult<void, Error, FournisseurIdentiteTenant> {
  const gateway = usePlateformeGateway();
  const relire = useRelecture();
  return useMutation({ mutationFn: (fournisseur: FournisseurIdentiteTenant) => gateway.definirFournisseurIdentite(id, fournisseur),
    onSuccess: relire });
}

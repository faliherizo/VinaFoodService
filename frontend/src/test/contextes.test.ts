import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { useOrganisationGateway } from "../organisation/application/cas-utilisation/useOrganisationGateway";
import { usePartenaireGateway } from "../organisation/application/cas-utilisation/usePartenaireGateway";
import { useConfigurationGateway } from "../configuration/application/cas-utilisation/useConfigurationGateway";
import { useAuditGateway } from "../audit/application/cas-utilisation/useAuditGateway";
import { useAccesGateway } from "../identite/application/cas-utilisation/useAccesGateway";
import { useCataloguesGateway } from "../referentiel/application/cas-utilisation/useCataloguesGateway";
import { useTypesIdentifiantGateway } from "../referentiel/application/cas-utilisation/useTypesIdentifiantGateway";
import { useIncidentGateway } from "../incident/application/cas-utilisation/useIncidentGateway";
import { usePlateformeGateway } from "../locataire/application/cas-utilisation/usePlateformeGateway";
import { usePortabiliteGateway } from "../portabilite/application/cas-utilisation/usePortabiliteGateway";
import { useRetentionGateway } from "../retention/application/cas-utilisation/useRetentionGateway";
import { useConnexionGateway } from "../identite/application/cas-utilisation/useConnexionGateway";
import { useConnexionLocaleGateway } from "../identite/application/cas-utilisation/useConnexionLocaleGateway";
import { useFournisseurIdentite } from "../identite/application/cas-utilisation/useFournisseurIdentite";
import { useConnexionAnnuaireGateway } from "../identite/application/cas-utilisation/useConnexionAnnuaireGateway";
import { useSecondFacteurGateway } from "../identite/application/cas-utilisation/useSecondFacteurGateway";
import { useAnnuaireGateway } from "../identite/application/cas-utilisation/useAnnuaireGateway";
import { useFederationGateway } from "../identite/application/cas-utilisation/useFederationGateway";
import { useLicencesGateway } from "../locataire/application/cas-utilisation/useLicencesGateway";
import { useNotificationGateway } from "../notification/application/cas-utilisation/useNotificationGateway";
import { usePresencesGateway } from "../prevision/application/cas-utilisation/usePresencesGateway";
import { usePrevisionGateway } from "../prevision/application/cas-utilisation/usePrevisionGateway";
import { useMenuGateway } from "../menu/application/cas-utilisation/useMenuGateway";
import { useCatalogueGateway } from "../catalogue/application/cas-utilisation/useCatalogueGateway";
import { useTarificationGateway } from "../tarification/application/cas-utilisation/useTarificationGateway";
import { useNutritionGateway } from "../recette/application/cas-utilisation/useNutrition";
import { useCoutRecetteGateway } from "../recette/application/cas-utilisation/useCoutRecette";
import { useRecetteGateway } from "../recette/application/cas-utilisation/useRecetteGateway";
import { useCoutGateway } from "../cout/application/cas-utilisation/useCoutGateway";
import { useProductionGateway } from "../production/application/cas-utilisation/useProductionGateway";
import { useInventaireGateway } from "../inventaire/application/cas-utilisation/useInventaireGateway";
import { useApprovisionnementGateway } from "../approvisionnement/application/cas-utilisation/useApprovisionnementGateway";
import { usePilotageGateway } from "../pilotage/application/cas-utilisation/usePilotageGateway";
import { useRepriseGateway } from "../integration/application/cas-utilisation/useRepriseGateway";
import { useEchangesGateway } from "../integration/application/cas-utilisation/useEchangesGateway";
import { useConnecteurFinancierGateway } from "../integration/application/cas-utilisation/useConnecteurFinancierGateway";
import { useTraiteurGateway } from "../traiteur/application/cas-utilisation/useTraiteurGateway";
import { useSession } from "../commun/application/cas-utilisation/useSession";
import { useControlePrixGateway } from "../finance/application/cas-utilisation/useControlePrixGateway";
import { useBudgetsGateway } from "../finance/application/cas-utilisation/useBudgetsGateway";

describe("contextes de composition", () => {
  it.each([["session", useSession], ["types d'identifiant", useTypesIdentifiantGateway],
    ["organisation", useOrganisationGateway], ["partenaires", usePartenaireGateway], ["catalogues", useCataloguesGateway], ["accès", useAccesGateway],
    ["audit", useAuditGateway], ["configuration", useConfigurationGateway],
    ["notification", useNotificationGateway], ["retention", useRetentionGateway], ["portabilite", usePortabiliteGateway], ["plateforme", usePlateformeGateway], ["incident", useIncidentGateway],
    ["connexion", useConnexionGateway], ["connexion locale", useConnexionLocaleGateway], ["fournisseur d'identité", useFournisseurIdentite],
    ["connexion par l'annuaire", useConnexionAnnuaireGateway], ["second facteur", useSecondFacteurGateway], ["annuaire", useAnnuaireGateway], ["fédération", useFederationGateway], ["licences", useLicencesGateway],
    ["prévision", usePrevisionGateway], ["présences", usePresencesGateway], ["menu", useMenuGateway],
    ["catalogue des denrées", useCatalogueGateway], ["tarification", useTarificationGateway], ["recette", useRecetteGateway], ["valeur nutritive", useNutritionGateway], ["coût des recettes", useCoutRecetteGateway], ["coût", useCoutGateway],
    ["production", useProductionGateway], ["inventaire", useInventaireGateway],
    ["approvisionnement", useApprovisionnementGateway], ["pilotage", usePilotageGateway],
    ["reprise", useRepriseGateway], ["echanges", useEchangesGateway], ["connecteur financier", useConnecteurFinancierGateway], ["traiteur", useTraiteurGateway], ["contrôle des prix", useControlePrixGateway], ["budgets", useBudgetsGateway]])(
    "signale l'absence du fournisseur %s", (_nom, crochet: () => unknown) => {
      // Act & Assert
      expect(() => renderHook(crochet)).toThrow(/absent/);
    });
});

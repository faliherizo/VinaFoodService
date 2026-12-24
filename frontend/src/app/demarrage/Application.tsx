import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { i18n } from "i18next";
import { useState, type Context, type ReactNode } from "react";
import { I18nextProvider } from "react-i18next";
import { ContexteSession } from "../../commun/application/cas-utilisation/useSession";
import { ContexteAcces } from "../../identite/application/cas-utilisation/useAccesGateway";
import { ContexteConnexion } from "../../identite/application/cas-utilisation/useConnexionGateway";
import { ContexteConnexionLocale } from "../../identite/application/cas-utilisation/useConnexionLocaleGateway";
import { ContexteConnexionAnnuaire } from "../../identite/application/cas-utilisation/useConnexionAnnuaireGateway";
import { ContexteSecondFacteur } from "../../identite/application/cas-utilisation/useSecondFacteurGateway";
import { ContexteAnnuaire } from "../../identite/application/cas-utilisation/useAnnuaireGateway";
import { ContexteFederation } from "../../identite/application/cas-utilisation/useFederationGateway";
import { ContexteLicences } from "../../locataire/application/cas-utilisation/useLicencesGateway";
import { ContexteFournisseurIdentite } from "../../identite/application/cas-utilisation/useFournisseurIdentite";
import { ContexteConfiguration } from "../../configuration/application/cas-utilisation/useConfigurationGateway";
import { ContexteIncident } from "../../incident/application/cas-utilisation/useIncidentGateway";
import { ContextePlateforme } from "../../locataire/application/cas-utilisation/usePlateformeGateway";
import { ContextePortabilite } from "../../portabilite/application/cas-utilisation/usePortabiliteGateway";
import { ContexteRetention } from "../../retention/application/cas-utilisation/useRetentionGateway";
import { ContexteNotification } from "../../notification/application/cas-utilisation/useNotificationGateway";
import { ContexteAudit } from "../../audit/application/cas-utilisation/useAuditGateway";
import { ContexteOrganisation } from "../../organisation/application/cas-utilisation/useOrganisationGateway";
import { ContextePartenaires } from "../../organisation/application/cas-utilisation/usePartenaireGateway";
import { ContexteCatalogues } from "../../referentiel/application/cas-utilisation/useCataloguesGateway";
import { ContexteTypesIdentifiant } from "../../referentiel/application/cas-utilisation/useTypesIdentifiantGateway";
import { ContextePresences } from "../../prevision/application/cas-utilisation/usePresencesGateway";
import { ContextePrevision } from "../../prevision/application/cas-utilisation/usePrevisionGateway";
import { ContexteMenu } from "../../menu/application/cas-utilisation/useMenuGateway";
import { ContexteCatalogue } from "../../catalogue/application/cas-utilisation/useCatalogueGateway";
import { ContexteTarification } from "../../tarification/application/cas-utilisation/useTarificationGateway";
import { ContexteNutrition } from "../../recette/application/cas-utilisation/useNutrition";
import { ContexteCoutRecette } from "../../recette/application/cas-utilisation/useCoutRecette";
import { ContexteRecette } from "../../recette/application/cas-utilisation/useRecetteGateway";
import { ContexteCout } from "../../cout/application/cas-utilisation/useCoutGateway";
import { ContexteProduction } from "../../production/application/cas-utilisation/useProductionGateway";
import { ContexteInventaire } from "../../inventaire/application/cas-utilisation/useInventaireGateway";
import { ContexteApprovisionnement } from "../../approvisionnement/application/cas-utilisation/useApprovisionnementGateway";
import { ContexteControlePrix } from "../../finance/application/cas-utilisation/useControlePrixGateway";
import { ContexteBudgets } from "../../finance/application/cas-utilisation/useBudgetsGateway";
import { ContexteFinance } from "../../finance/application/cas-utilisation/useFinanceGateway";
import { ContextePilotage } from "../../pilotage/application/cas-utilisation/usePilotageGateway";
import { ContexteReprise } from "../../integration/application/cas-utilisation/useRepriseGateway";
import { ContexteEchanges } from "../../integration/application/cas-utilisation/useEchangesGateway";
import { ContexteConnecteurFinancier } from "../../integration/application/cas-utilisation/useConnecteurFinancierGateway";
import { ContexteTraiteur } from "../../traiteur/application/cas-utilisation/useTraiteurGateway";
import { ContexteSynchronisation } from "../../synchronisation/application/cas-utilisation/useFileSynchronisation";
import { ContexteParametresSynchronisation } from "../../synchronisation/application/cas-utilisation/useParametresSynchronisation";
import type { Dependances } from "../composition/creerDependances";

interface Proprietes {
  readonly dependances: Dependances;
  readonly i18n: i18n;
  readonly children: ReactNode;
}

/** Enveloppe un contenu dans le fournisseur d'un contexte, avec sa dépendance (typée par le contexte). */
type Enveloppe = (contenu: ReactNode) => ReactNode;

function avec<T>(Contexte: Context<T | null>, valeur: T): Enveloppe {
  return (contenu) => <Contexte.Provider value={valeur}>{contenu}</Contexte.Provider>;
}

function enveloppes(dependances: Dependances): readonly Enveloppe[] {
  return [avec(ContexteSession, dependances.session), avec(ContexteTypesIdentifiant, dependances.typesIdentifiant), avec(ContexteOrganisation, dependances.organisation),
    avec(ContextePartenaires, dependances.partenaires),
    avec(ContexteCatalogues, dependances.catalogues), avec(ContexteAcces, dependances.acces), avec(ContexteConnexion, dependances.connexion),
    avec(ContexteConnexionLocale, dependances.connexionLocale), avec(ContexteConnexionAnnuaire, dependances.connexionAnnuaire),
    avec(ContexteSecondFacteur, dependances.secondFacteur), avec(ContexteAnnuaire, dependances.annuaire),
    avec(ContexteFederation, dependances.federation),
    avec(ContexteLicences, dependances.licences),
    avec(ContexteFournisseurIdentite, dependances.fournisseurIdentite), avec(ContexteAudit, dependances.audit),
    avec(ContexteConfiguration, dependances.configuration),
    avec(ContexteNotification, dependances.notification),
    avec(ContexteRetention, dependances.retention),
    avec(ContextePortabilite, dependances.portabilite),
    avec(ContextePlateforme, dependances.plateforme),
    avec(ContexteIncident, dependances.incident),
    avec(ContextePrevision, dependances.prevision),
    avec(ContextePresences, dependances.presences),
    avec(ContexteMenu, dependances.menu),
    avec(ContexteCatalogue, dependances.catalogueDenrees),
    avec(ContexteTarification, dependances.tarification),
    avec(ContexteRecette, dependances.recette), avec(ContexteNutrition, dependances.nutrition),
    avec(ContexteCoutRecette, dependances.coutRecette),
    avec(ContexteCout, dependances.cout), avec(ContexteProduction, dependances.production),
    avec(ContexteInventaire, dependances.inventaire), avec(ContexteApprovisionnement, dependances.approvisionnement),
    avec(ContextePilotage, dependances.pilotage), avec(ContexteReprise, dependances.reprise),
    avec(ContexteEchanges, dependances.echanges),
    avec(ContexteConnecteurFinancier, dependances.connecteurFinancier),
    avec(ContexteTraiteur, dependances.traiteur), avec(ContexteFinance, dependances.finance),
    avec(ContexteControlePrix, dependances.controlePrix), avec(ContexteSynchronisation, dependances.synchronisation),
    avec(ContexteBudgets, dependances.budgets), avec(ContexteParametresSynchronisation, dependances.parametresSynchronisation)];
}

/** Injecte les ports choisis par la composition ; aucun composant ne connaît un adaptateur. */
export function Application({ dependances, i18n, children }: Proprietes) {
  const [requetes] = useState(() => new QueryClient({ defaultOptions: { queries: { retry: false } } }));
  const contenu = enveloppes(dependances).reduceRight<ReactNode>((interieur, envelopper) => envelopper(interieur), children);
  return (
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={requetes}>{contenu}</QueryClientProvider>
    </I18nextProvider>
  );
}

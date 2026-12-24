import { render, type RenderResult } from "@testing-library/react";
import type { FournisseurIdentite } from "../identite/application/port/FournisseurIdentite";
import { FournisseurIdentiteMemoire } from "./FournisseurIdentiteMemoire";
import type { ReactElement } from "react";
import { I18nextProvider } from "react-i18next";
import { createMemoryRouter, RouterProvider } from "react-router";
import { Application } from "../app/demarrage/Application";
import { routes } from "../app/routes/routes";
import type { Session } from "../commun/application/port/Session";
import type { ConnexionGateway } from "../identite/application/port/ConnexionGateway";
import { ConnexionMemoire } from "./ConnexionMemoire";
import type { ConnexionLocaleGateway } from "../identite/application/port/ConnexionLocaleGateway";
import { ConnexionLocaleMemoire } from "./ConnexionLocaleMemoire";
import type { ConnexionAnnuaireGateway } from "../identite/application/port/ConnexionAnnuaireGateway";
import type { SecondFacteurGateway } from "../identite/application/port/SecondFacteurGateway";
import type { AnnuaireGateway } from "../identite/application/port/AnnuaireGateway";
import { ConnexionAnnuaireMemoire } from "./ConnexionAnnuaireMemoire";
import { SecondFacteurMemoire } from "./SecondFacteurMemoire";
import { AnnuaireMemoire } from "./AnnuaireMemoire";
import type { FederationGateway } from "../identite/application/port/FederationGateway";
import { FederationMemoire } from "./FederationMemoire";
import type { LicencesGateway } from "../locataire/application/port/LicencesGateway";
import { RelevesLicencesMemoire } from "./RelevesLicencesMemoire";
import { SessionFactice } from "./SessionFactice";
import { creerI18n } from "../commun/i18n/configuration/creerI18n";
import type { OrganisationGateway } from "../organisation/application/port/OrganisationGateway";
import { OrganisationMemoire } from "./OrganisationMemoire";
import type { PartenaireGateway } from "../organisation/application/port/PartenaireGateway";
import { PartenaireMemoire } from "./PartenaireMemoire";
import type { AccesGateway } from "../identite/application/port/AccesGateway";
import { AccesMemoire } from "./AccesMemoire";
import type { ConfigurationGateway } from "../configuration/application/port/ConfigurationGateway";
import { ConfigurationMemoire } from "./ConfigurationMemoire";
import type { IncidentGateway } from "../incident/application/port/IncidentGateway";
import { IncidentMemoire } from "./IncidentMemoire";
import type { PlateformeGateway } from "../locataire/application/port/PlateformeGateway";
import { PlateformeMemoire } from "./PlateformeMemoire";
import type { PortabiliteGateway } from "../portabilite/application/port/PortabiliteGateway";
import { PortabiliteMemoire } from "./PortabiliteMemoire";
import type { RetentionGateway } from "../retention/application/port/RetentionGateway";
import { RetentionMemoire } from "./RetentionMemoire";
import type { NotificationGateway } from "../notification/application/port/NotificationGateway";
import { NotificationMemoire } from "./NotificationMemoire";
import type { AuditGateway } from "../audit/application/port/AuditGateway";
import { AuditMemoire } from "./AuditMemoire";
import type { CataloguesGateway } from "../referentiel/application/port/CataloguesGateway";
import type { TypesIdentifiantGateway } from "../referentiel/application/port/TypesIdentifiantGateway";
import { CataloguesMemoire } from "./CataloguesMemoire";
import { TypesIdentifiantMemoire } from "./TypesIdentifiantMemoire";
import type { PrevisionPresencesGateway } from "../prevision/application/port/PresencesGateway";
import type { PrevisionGateway } from "../prevision/application/port/PrevisionGateway";
import { PresencesMemoire } from "./PresencesMemoire";
import { PrevisionMemoire } from "./PrevisionMemoire";
import type { MenuGateway } from "../menu/application/port/MenuGateway";
import { MenuMemoire } from "./MenuMemoire";
import type { CatalogueGateway } from "../catalogue/application/port/CatalogueGateway";
import { CatalogueMemoire } from "./CatalogueMemoire";
import type { TarificationGateway } from "../tarification/application/port/TarificationGateway";
import { TarificationMemoire } from "./TarificationMemoire";
import type { NutritionGateway } from "../recette/application/port/NutritionGateway";
import type { CoutRecetteGateway } from "../recette/application/port/CoutRecetteGateway";
import type { RecetteGateway } from "../recette/application/port/RecetteGateway";
import { NutritionMemoire } from "./NutritionMemoire";
import { CoutRecetteMemoire } from "./CoutRecetteMemoire";
import { RecetteMemoire } from "./RecetteMemoire";
import type { CoutGateway } from "../cout/application/port/CoutGateway";
import { CoutMemoire } from "./CoutMemoire";
import type { ProductionGateway } from "../production/application/port/ProductionGateway";
import { ProductionMemoire } from "./ProductionMemoire";
import type { InventaireGateway } from "../inventaire/application/port/InventaireGateway";
import { InventaireMemoire } from "./InventaireMemoire";
import type { ApprovisionnementGateway } from "../approvisionnement/application/port/ApprovisionnementGateway";
import { ApprovisionnementMemoire } from "./ApprovisionnementMemoire";
import type { ControlePrixGateway } from "../finance/application/port/ControlePrixGateway";
import type { FinanceGateway } from "../finance/application/port/FinanceGateway";
import type { PilotageGateway } from "../pilotage/application/port/PilotageGateway";
import { ControlePrixMemoire } from "./ControlePrixMemoire";
import type { BudgetsGateway } from "../finance/application/port/BudgetsGateway";
import { BudgetsMemoire } from "./BudgetsMemoire";
import { FinanceMemoire } from "./FinanceMemoire";
import { PilotageMemoire } from "./PilotageMemoire";
import type { RepriseGateway } from "../integration/application/port/RepriseGateway";
import { RepriseMemoire } from "./RepriseMemoire";
import type { EchangesGateway } from "../integration/application/port/EchangesGateway";
import { EchangesMemoire } from "./EchangesMemoire";
import type { ConnecteurFinancierGateway } from "../integration/application/port/ConnecteurFinancierGateway";
import { ConnecteurFinancierMemoire } from "./ConnecteurFinancierMemoire";
import type { TraiteurGateway } from "../traiteur/application/port/TraiteurGateway";
import { TraiteurMemoire } from "./TraiteurMemoire";
import type { FileSynchronisation } from "../synchronisation/application/cas-utilisation/useFileSynchronisation";
import { fileDeTest } from "./fileSynchronisation";
import type { ParametresSynchronisationGateway } from "../synchronisation/application/port/ParametresSynchronisationGateway";
import { ParametresSynchronisationMemoire } from "./ParametresSynchronisationMemoire";

/** Session ouverte d'un utilisateur du tenant « tenant-a » (une instance par rendu : une déconnexion ne fuit pas d'un test à l'autre). */
export function sessionLocataire(): SessionFactice {
  return new SessionFactice({ jeton: "jeton-test", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });
}

/** Session d'un opérateur de la plateforme (ADR 0011), dotée de toutes les permissions de la console. */
export function sessionPlateforme(): SessionFactice {
  return new SessionFactice({ jeton: "jeton-plateforme", locataire: "", portee: "plateforme",
    permissionsPlateforme: ["plateforme.locataires.lire", "plateforme.locataires.administrer", "plateforme.locataires.detruire",
      "plateforme.offres.lire", "plateforme.offres.administrer", "plateforme.facturation.lire", "plateforme.facturation.administrer"] });
}

interface Options {
  readonly session?: Session;
  readonly connexion?: ConnexionGateway;
  readonly connexionLocale?: ConnexionLocaleGateway;
  readonly connexionAnnuaire?: ConnexionAnnuaireGateway;
  readonly secondFacteur?: SecondFacteurGateway;
  readonly annuaire?: AnnuaireGateway;
  readonly federation?: FederationGateway;
  readonly licences?: LicencesGateway;
  readonly fournisseurIdentite?: FournisseurIdentite;
  readonly typesIdentifiant?: TypesIdentifiantGateway;
  readonly organisation?: OrganisationGateway;
  readonly partenaires?: PartenaireGateway;
  readonly catalogues?: CataloguesGateway;
  readonly acces?: AccesGateway;
  readonly audit?: AuditGateway;
  readonly configuration?: ConfigurationGateway;
  readonly notification?: NotificationGateway;
  readonly retention?: RetentionGateway;
  readonly portabilite?: PortabiliteGateway;
  readonly plateforme?: PlateformeGateway;
  readonly incident?: IncidentGateway;
  readonly prevision?: PrevisionGateway;
  readonly presences?: PrevisionPresencesGateway;
  readonly menu?: MenuGateway;
  readonly catalogueDenrees?: CatalogueGateway;
  readonly tarification?: TarificationGateway;
  readonly recette?: RecetteGateway;
  readonly nutrition?: NutritionGateway;
  readonly coutRecette?: CoutRecetteGateway;
  readonly cout?: CoutGateway;
  readonly production?: ProductionGateway;
  readonly inventaire?: InventaireGateway;
  readonly approvisionnement?: ApprovisionnementGateway;
  readonly pilotage?: PilotageGateway;
  readonly reprise?: RepriseGateway;
  readonly echanges?: EchangesGateway;
  readonly connecteurFinancier?: ConnecteurFinancierGateway;
  readonly traiteur?: TraiteurGateway;
  readonly finance?: FinanceGateway;
  readonly controlePrix?: ControlePrixGateway;
  readonly budgets?: BudgetsGateway;
  readonly synchronisation?: FileSynchronisation;
  readonly parametresSynchronisation?: ParametresSynchronisationGateway;
  readonly langue?: string;
}

/** Doublures en mémoire par défaut, remplacées une à une par les options d'un test. */
function defauts() {
  return {
    session: sessionLocataire(), connexion: new ConnexionMemoire(), connexionLocale: new ConnexionLocaleMemoire(),
    connexionAnnuaire: new ConnexionAnnuaireMemoire(), secondFacteur: new SecondFacteurMemoire(), annuaire: new AnnuaireMemoire(), federation: new FederationMemoire(), licences: new RelevesLicencesMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire(), typesIdentifiant: new TypesIdentifiantMemoire([]),
    organisation: new OrganisationMemoire(), partenaires: new PartenaireMemoire(), catalogues: new CataloguesMemoire(), acces: new AccesMemoire(),
    audit: new AuditMemoire(),
    configuration: new ConfigurationMemoire(),
    notification: new NotificationMemoire(),
    retention: new RetentionMemoire(),
    portabilite: new PortabiliteMemoire(),
    plateforme: new PlateformeMemoire(),
    incident: new IncidentMemoire(),
    prevision: new PrevisionMemoire(),
    presences: new PresencesMemoire(),
    menu: new MenuMemoire(),
    catalogueDenrees: new CatalogueMemoire(),
    tarification: new TarificationMemoire(),
    recette: new RecetteMemoire(),
    nutrition: new NutritionMemoire(),
    coutRecette: new CoutRecetteMemoire(),
    cout: new CoutMemoire(),
    production: new ProductionMemoire(),
    inventaire: new InventaireMemoire(),
    approvisionnement: new ApprovisionnementMemoire(),
    pilotage: new PilotageMemoire(),
    reprise: new RepriseMemoire(),
    echanges: new EchangesMemoire(),
    connecteurFinancier: new ConnecteurFinancierMemoire(),
    traiteur: new TraiteurMemoire(),
    finance: new FinanceMemoire(),
    controlePrix: new ControlePrixMemoire(),
    budgets: new BudgetsMemoire(),
    synchronisation: fileDeTest({ enLigne: false }).file,
    parametresSynchronisation: new ParametresSynchronisationMemoire(),
  };
}

/** Rend l'application complète sur une route, avec des doublures en mémoire à la place des adaptateurs HTTP. */
export function rendreRoute(chemin: string, options: Options = {}): RenderResult & { readonly routeur: ReturnType<typeof createMemoryRouter> } {
  const { langue, ...surcharges } = options;
  const dependances = { ...defauts(), ...surcharges };
  const routeur = createMemoryRouter(routes, { initialEntries: [chemin] });
  const rendu = render(
    <Application dependances={dependances} i18n={creerI18n(langue)}>
      <RouterProvider router={routeur} />
    </Application>,
  );
  return { ...rendu, routeur };
}

/** Rend un composant isolé dans l'application (session, cache, doublures), sans routeur. */
export function rendreDansApplication(element: ReactElement, options: Options = {}): RenderResult {
  const { langue, ...surcharges } = options;
  return render(<Application dependances={{ ...defauts(), ...surcharges }} i18n={creerI18n(langue)}>{element}</Application>);
}

/** Rend un composant isolé avec les traductions (fr-CA). */
export function rendreAvecTraductions(element: ReactElement): RenderResult {
  const i18n = creerI18n();
  const rendu = render(<I18nextProvider i18n={i18n}>{element}</I18nextProvider>);
  return { ...rendu, rerender: (suivant) => { rendu.rerender(<I18nextProvider i18n={i18n}>{suivant}</I18nextProvider>); } };
}

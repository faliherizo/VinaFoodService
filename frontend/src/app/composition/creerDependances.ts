import { sha256 } from "../../commun/domaine/regle/sha256";
import type { IncidentGateway } from "../../incident/application/port/IncidentGateway";
import { IncidentGatewayHttp } from "../../incident/infrastructure/http/IncidentGatewayHttp";
import type { PlateformeGateway } from "../../locataire/application/port/PlateformeGateway";
import { PlateformeGatewayHttp } from "../../locataire/infrastructure/http/PlateformeGatewayHttp";
import type { PortabiliteGateway } from "../../portabilite/application/port/PortabiliteGateway";
import { PortabiliteGatewayHttp } from "../../portabilite/infrastructure/http/PortabiliteGatewayHttp";
import type { RetentionGateway } from "../../retention/application/port/RetentionGateway";
import { RetentionGatewayHttp } from "../../retention/infrastructure/http/RetentionGatewayHttp";
import type { NotificationGateway } from "../../notification/application/port/NotificationGateway";
import { NotificationGatewayHttp } from "../../notification/infrastructure/http/NotificationGatewayHttp";
import type { ConfigurationGateway } from "../../configuration/application/port/ConfigurationGateway";
import { ConfigurationGatewayHttp } from "../../configuration/infrastructure/http/ConfigurationGatewayHttp";
import type { AuditGateway } from "../../audit/application/port/AuditGateway";
import { AuditGatewayHttp } from "../../audit/infrastructure/http/AuditGatewayHttp";
import type { Session } from "../../commun/application/port/Session";
import { ClientHttpFetch } from "../../commun/infrastructure/http/ClientHttpFetch";
import type { AccesGateway } from "../../identite/application/port/AccesGateway";
import type { ConnexionGateway } from "../../identite/application/port/ConnexionGateway";
import { ConnexionGatewayHttp } from "../../identite/infrastructure/http/ConnexionGatewayHttp";
import type { ConnexionLocaleGateway } from "../../identite/application/port/ConnexionLocaleGateway";
import { ConnexionLocaleGatewayHttp } from "../../identite/infrastructure/http/ConnexionLocaleGatewayHttp";
import type { ConnexionAnnuaireGateway } from "../../identite/application/port/ConnexionAnnuaireGateway";
import { ConnexionAnnuaireGatewayHttp } from "../../identite/infrastructure/http/ConnexionAnnuaireGatewayHttp";
import type { SecondFacteurGateway } from "../../identite/application/port/SecondFacteurGateway";
import { SecondFacteurGatewayHttp } from "../../identite/infrastructure/http/SecondFacteurGatewayHttp";
import type { AnnuaireGateway } from "../../identite/application/port/AnnuaireGateway";
import { AnnuaireGatewayHttp } from "../../identite/infrastructure/http/AnnuaireGatewayHttp";
import type { FederationGateway } from "../../identite/application/port/FederationGateway";
import type { LicencesGateway } from "../../locataire/application/port/LicencesGateway";
import { LicencesGatewayHttp } from "../../locataire/infrastructure/http/LicencesGatewayHttp";
import { FederationGatewayHttp } from "../../identite/infrastructure/http/FederationGatewayHttp";
import type { FournisseurIdentite } from "../../identite/application/port/FournisseurIdentite";
import { FournisseurIdentiteHttp } from "../../identite/infrastructure/http/FournisseurIdentiteHttp";
import { AccesGatewayHttp } from "../../identite/infrastructure/http/AccesGatewayHttp";
import type { OrganisationGateway } from "../../organisation/application/port/OrganisationGateway";
import { OrganisationGatewayHttp } from "../../organisation/infrastructure/http/OrganisationGatewayHttp";
import type { PartenaireGateway } from "../../organisation/application/port/PartenaireGateway";
import { PartenaireGatewayHttp } from "../../organisation/infrastructure/http/PartenaireGatewayHttp";
import type { PrevisionPresencesGateway } from "../../prevision/application/port/PresencesGateway";
import type { PrevisionGateway } from "../../prevision/application/port/PrevisionGateway";
import { PresencesGatewayHttp } from "../../prevision/infrastructure/http/PresencesGatewayHttp";
import { PrevisionGatewayHttp } from "../../prevision/infrastructure/http/PrevisionGatewayHttp";
import type { MenuGateway } from "../../menu/application/port/MenuGateway";
import { MenuGatewayHttp } from "../../menu/infrastructure/http/MenuGatewayHttp";
import type { ProductionGateway } from "../../production/application/port/ProductionGateway";
import { ProductionGatewayHttp } from "../../production/infrastructure/http/ProductionGatewayHttp";
import type { ControlePrixGateway } from "../../finance/application/port/ControlePrixGateway";
import type { BudgetsGateway } from "../../finance/application/port/BudgetsGateway";
import type { FinanceGateway } from "../../finance/application/port/FinanceGateway";
import { ControlePrixGatewayHttp } from "../../finance/infrastructure/http/ControlePrixGatewayHttp";
import { BudgetsGatewayHttp } from "../../finance/infrastructure/http/BudgetsGatewayHttp";
import { FinanceGatewayHttp } from "../../finance/infrastructure/http/FinanceGatewayHttp";
import type { PilotageGateway } from "../../pilotage/application/port/PilotageGateway";
import type { RepriseGateway } from "../../integration/application/port/RepriseGateway";
import { RepriseGatewayHttp } from "../../integration/infrastructure/http/RepriseGatewayHttp";
import type { EchangesGateway } from "../../integration/application/port/EchangesGateway";
import { EchangesGatewayHttp } from "../../integration/infrastructure/http/EchangesGatewayHttp";
import type { ConnecteurFinancierGateway } from "../../integration/application/port/ConnecteurFinancierGateway";
import { ConnecteurFinancierGatewayHttp } from "../../integration/infrastructure/http/ConnecteurFinancierGatewayHttp";
import type { TraiteurGateway } from "../../traiteur/application/port/TraiteurGateway";
import { TraiteurGatewayHttp } from "../../traiteur/infrastructure/http/TraiteurGatewayHttp";
import { PilotageGatewayHttp } from "../../pilotage/infrastructure/http/PilotageGatewayHttp";
import type { CatalogueGateway } from "../../catalogue/application/port/CatalogueGateway";
import { CatalogueGatewayHttp } from "../../catalogue/infrastructure/http/CatalogueGatewayHttp";
import type { TarificationGateway } from "../../tarification/application/port/TarificationGateway";
import { TarificationGatewayHttp } from "../../tarification/infrastructure/http/TarificationGatewayHttp";
import type { NutritionGateway } from "../../recette/application/port/NutritionGateway";
import type { CoutRecetteGateway } from "../../recette/application/port/CoutRecetteGateway";
import type { RecetteGateway } from "../../recette/application/port/RecetteGateway";
import { NutritionGatewayHttp } from "../../recette/infrastructure/http/NutritionGatewayHttp";
import { CoutRecetteGatewayHttp } from "../../recette/infrastructure/http/CoutRecetteGatewayHttp";
import { RecetteGatewayHttp } from "../../recette/infrastructure/http/RecetteGatewayHttp";
import type { CoutGateway } from "../../cout/application/port/CoutGateway";
import { CoutGatewayHttp } from "../../cout/infrastructure/http/CoutGatewayHttp";
import type { InventaireGateway } from "../../inventaire/application/port/InventaireGateway";
import { InventaireGatewayHttp } from "../../inventaire/infrastructure/http/InventaireGatewayHttp";
import type { ApprovisionnementGateway } from "../../approvisionnement/application/port/ApprovisionnementGateway";
import { ApprovisionnementGatewayHttp } from "../../approvisionnement/infrastructure/http/ApprovisionnementGatewayHttp";
import type { CataloguesGateway } from "../../referentiel/application/port/CataloguesGateway";
import type { TypesIdentifiantGateway } from "../../referentiel/application/port/TypesIdentifiantGateway";
import { CataloguesGatewayHttp } from "../../referentiel/infrastructure/http/CataloguesGatewayHttp";
import { TypesIdentifiantGatewayHttp } from "../../referentiel/infrastructure/http/TypesIdentifiantGatewayHttp";
import { StockageChiffre } from "../../commun/infrastructure/stockage/StockageChiffre";
import { StockageIndexedDb } from "../../commun/infrastructure/stockage/StockageIndexedDb";
import { FileSynchronisation } from "../../synchronisation/application/cas-utilisation/useFileSynchronisation";
import type { ParametresSynchronisationGateway } from "../../synchronisation/application/port/ParametresSynchronisationGateway";
import { ParametresSynchronisationGatewayHttp } from "../../synchronisation/infrastructure/http/ParametresSynchronisationGatewayHttp";
import { SynchronisationGatewayHttp } from "../../synchronisation/infrastructure/http/SynchronisationGatewayHttp";
import type { ClientHttp } from "../../commun/application/port/ClientHttp";
import { etatReseauNavigateur } from "./etatReseauNavigateur";

/** Ports dont dépend l'interface ; seule la racine de composition choisit leurs adaptateurs (normes §2, D). */
export interface Dependances {
  readonly session: Session;
  readonly connexion: ConnexionGateway;
  /** Connexion par compte local (VM-02, ADR 0039). */
  readonly connexionLocale: ConnexionLocaleGateway;
  /** Connexion par l'annuaire LDAPS de l'organisme (VM-06, ADR 0045). */
  readonly connexionAnnuaire: ConnexionAnnuaireGateway;
  /** Second facteur TOTP : vérification du défi et enrôlement (VM-06). */
  readonly secondFacteur: SecondFacteurGateway;
  /** Administration de l'annuaire, des groupes et des plages internes (VM-06). */
  readonly annuaire: AnnuaireGateway;
  /** Fédération du tenant : jeton SCIM, groupes provisionnés, second facteur de l'administration (VF-26, ADR 0111). */
  readonly federation: FederationGateway;
  readonly licences: LicencesGateway;
  /** Fournisseur d'identité de l'organisation (ST-14, ADR 0026). */
  readonly fournisseurIdentite: FournisseurIdentite;
  readonly typesIdentifiant: TypesIdentifiantGateway;
  readonly organisation: OrganisationGateway;
  /** Organisations partenaires et affectations aux sites (VF-01b). */
  readonly partenaires: PartenaireGateway;
  readonly catalogues: CataloguesGateway;
  readonly acces: AccesGateway;
  readonly audit: AuditGateway;
  readonly configuration: ConfigurationGateway;
  readonly notification: NotificationGateway;
  readonly retention: RetentionGateway;
  readonly portabilite: PortabiliteGateway;
  readonly plateforme: PlateformeGateway;
  readonly incident: IncidentGateway;
  /** Contingents et cédules (VF-07a). */
  readonly prevision: PrevisionGateway;
  readonly presences: PrevisionPresencesGateway;
  /** Cycles de menus et journées d'exception (VF-07b). */
  readonly menu: MenuGateway;
  /** Catalogue des denrées, valeurs nutritives, conversions et articles des fournisseurs (VF-02). */
  readonly catalogueDenrees: CatalogueGateway;
  /** Listes de prix des fournisseurs, quarantaine et contrats d'approvisionnement (VF-03). */
  readonly tarification: TarificationGateway;
  /** Bottin de recettes : versions, mise à l'échelle, allergènes calculés (VF-04). */
  readonly recette: RecetteGateway;
  /** Valeur nutritive des recettes et unité « gramme » du tenant (VF-05b). */
  readonly nutrition: NutritionGateway;
  /** Coût des recettes vu du bottin et de la fiche (VF-88). */
  readonly coutRecette: CoutRecetteGateway;
  /** Coût de revient des recettes au site et bornes des intervalles (VF-06). */
  readonly cout: CoutGateway;
  /** Production planifiée, produite, servie ; registres des surplus et des pertes (VF-13). */
  readonly production: ProductionGateway;
  /** Inventaire des sites : valeur, théorique, mouvements, bilan, ajustements et prises d'inventaire (VF-11). */
  readonly inventaire: InventaireGateway;
  readonly approvisionnement: ApprovisionnementGateway;
  /** Rapports de coûts : périodes, consolidation, comparaison, évolution et attribution, exports (VF-24). */
  readonly pilotage: PilotageGateway;
  readonly reprise: RepriseGateway;
  /** Échanges fournisseurs : connecteurs, hôtes autorisés, journal, envois de bons, avis de livraison (VF-28). */
  readonly echanges: EchangesGateway;
  readonly connecteurFinancier: ConnecteurFinancierGateway;
  /** Service de traiteur : demandes des résidents, examen, service et sortie d'inventaire (VF-30). */
  readonly traiteur: TraiteurGateway;
  /** Transactions intersites : transferts, production centralisée, charges internes (VF-23). */
  readonly finance: FinanceGateway;
  /** Contrôle des prix facturés, demandes de crédit et de charge (VF-21). */
  readonly controlePrix: ControlePrixGateway;
  /** Budgets, engagements, comptes à payer, débours et prévisionnel hebdomadaire (VF-22). */
  readonly budgets: BudgetsGateway;
  /** File de synchronisation de la tablette hors ligne (VF-15, ADR 0153). */
  readonly synchronisation: FileSynchronisation;
  /** Durée de vie hors ligne des données d'un site, paramètre du tenant (VF-40). */
  readonly parametresSynchronisation: ParametresSynchronisationGateway;
}

/** Passerelles des modules métier, composées à part pour garder chaque fonction courte. */
type PasserellesMetier = Pick<Dependances, "prevision" | "presences" | "menu" | "catalogueDenrees"
  | "tarification" | "recette" | "nutrition" | "coutRecette" | "cout"
  | "production" | "inventaire" | "approvisionnement" | "pilotage" | "reprise" | "echanges" | "connecteurFinancier" | "traiteur" | "finance" | "controlePrix" | "budgets">;

export function creerDependances(session: Session, langue: () => string, transport: typeof fetch = fetch): Dependances {
  const http = new ClientHttpFetch(session, langue, transport);
  return {
    session,
    typesIdentifiant: new TypesIdentifiantGatewayHttp(http),
    organisation: new OrganisationGatewayHttp(http),
    partenaires: new PartenaireGatewayHttp(http),
    catalogues: new CataloguesGatewayHttp(http),
    acces: new AccesGatewayHttp(http),
    connexion: new ConnexionGatewayHttp(http),
    connexionLocale: new ConnexionLocaleGatewayHttp(http),
    connexionAnnuaire: new ConnexionAnnuaireGatewayHttp(http),
    secondFacteur: new SecondFacteurGatewayHttp(http),
    annuaire: new AnnuaireGatewayHttp(http),
    federation: new FederationGatewayHttp(http),
    licences: new LicencesGatewayHttp(http),
    fournisseurIdentite: fournisseurIdentite(),
    audit: new AuditGatewayHttp(http),
    configuration: new ConfigurationGatewayHttp(http),
    notification: new NotificationGatewayHttp(http),
    retention: new RetentionGatewayHttp(http),
    portabilite: new PortabiliteGatewayHttp(http),
    plateforme: new PlateformeGatewayHttp(http),
    incident: new IncidentGatewayHttp(http),
    synchronisation: fileSynchronisation(http, session),
    parametresSynchronisation: new ParametresSynchronisationGatewayHttp(http),
    ...passerellesMetier(http),
  };
}

function passerellesMetier(http: ClientHttpFetch): PasserellesMetier {
  return {
    prevision: new PrevisionGatewayHttp(http),
    presences: new PresencesGatewayHttp(http),
    menu: new MenuGatewayHttp(http),
    catalogueDenrees: new CatalogueGatewayHttp(http),
    tarification: new TarificationGatewayHttp(http),
    recette: new RecetteGatewayHttp(http),
    nutrition: new NutritionGatewayHttp(http),
    coutRecette: new CoutRecetteGatewayHttp(http),
    cout: new CoutGatewayHttp(http),
    production: new ProductionGatewayHttp(http),
    inventaire: new InventaireGatewayHttp(http),
    approvisionnement: new ApprovisionnementGatewayHttp(http),
    pilotage: new PilotageGatewayHttp(http),
    reprise: new RepriseGatewayHttp(http),
    echanges: new EchangesGatewayHttp(http),
    connecteurFinancier: new ConnecteurFinancierGatewayHttp(http),
    traiteur: new TraiteurGatewayHttp(http),
    finance: new FinanceGatewayHttp(http), controlePrix: new ControlePrixGatewayHttp(http),
    budgets: new BudgetsGatewayHttp(http),
  };
}

/**
 * File de la tablette : une base IndexedDB chiffrée par tenant (ADR 0153), réseau du navigateur, clés d'idempotence aléatoires
 * (UUID v4) et horloge du poste.
 */
function fileSynchronisation(http: ClientHttp, session: Session): FileSynchronisation {
  return new FileSynchronisation({
    gateway: new SynchronisationGatewayHttp(http),
    stockage: (locataire) => new StockageChiffre(new StockageIndexedDb(`vinafood-synchronisation-${locataire}`)),
    reseau: etatReseauNavigateur(),
    session,
    outils: { cle: () => crypto.randomUUID(), maintenant: () => new Date() },
  });
}

/** Royaume et client du fournisseur d'identité (ST-14), servis sous /oidc par la même origine ; valeurs de construction du client. */
function fournisseurIdentite(): FournisseurIdentite {
  const royaume: unknown = import.meta.env["VITE_OIDC_ROYAUME"];
  const client: unknown = import.meta.env["VITE_OIDC_CLIENT"];
  return new FournisseurIdentiteHttp(window.location.origin, typeof royaume === "string" ? royaume : "vinafood-demo",
    typeof client === "string" ? client : "vinafood-web", { stockage: sessionStorage, transport: (adresse, options) => fetch(adresse, options),
      crypto: { aleatoire: (octets) => crypto.getRandomValues(new Uint8Array(octets)),
        sha256: (texte) => Promise.resolve(sha256(texte)) } });
}

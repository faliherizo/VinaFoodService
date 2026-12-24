import { Link, Navigate, Outlet, useMatches, type RouteObject } from "react-router";
import { useEstOperateurPlateforme } from "../../commun/ui/composant/useEstOperateurPlateforme";
import { BoutonDeconnexion } from "../../identite/ui/composant/BoutonDeconnexion";
import { cleAide } from "../../configuration/domaine/regle/aide";
import { BoutonAide } from "../../configuration/ui/composant/BoutonAide";
import { PageAide } from "../../configuration/ui/page/PageAide";
import { PageAidesTenant } from "../../configuration/ui/page/PageAidesTenant";
import { GardeSession } from "../../commun/ui/composant/GardeSession";
import { PageConnexion } from "../../identite/ui/page/PageConnexion";
import { PageRetourOrganisation } from "../../identite/ui/page/PageRetourOrganisation";
import { PageMotDePasseOublie } from "../../identite/ui/page/PageMotDePasseOublie";
import { PageReinitialisationMotDePasse } from "../../identite/ui/page/PageReinitialisationMotDePasse";
import { RenouvellementSession } from "../../identite/ui/composant/RenouvellementSession";
import { useTranslation } from "react-i18next";
import { NavigationPrincipale, type GroupeNavigation } from "../../commun/ui/composant/NavigationPrincipale";
import { useMenuPrincipal } from "../../commun/ui/composant/useMenuPrincipal";
import { PageIntrouvable } from "../../commun/ui/page/PageIntrouvable";
import { PageVitrine } from "../../commun/ui/page/PageVitrine";
import { PageJournal } from "../../audit/ui/page/PageJournal";
import { PageJournalSaisies } from "../../audit/ui/page/PageJournalSaisies";
import { OngletsNavigation } from "../../commun/ui/composant/OngletsNavigation";
import { usePermissions } from "../../configuration/ui/composant/usePermissions";
import { PageFormulaires } from "../../configuration/ui/page/PageFormulaires";
import { PageParametresTableauDeBord } from "../../configuration/ui/page/PageParametresTableauDeBord";
import { PageAcces } from "../../identite/ui/page/PageAcces";
import { PageAnnuaire } from "../../identite/ui/page/PageAnnuaire";
import { PageFederation } from "../../identite/ui/page/PageFederation";
import { PageSecondFacteur } from "../../identite/ui/page/PageSecondFacteur";
import { PageInstallations } from "../../organisation/ui/page/PageInstallations";
import { PagePartenaires } from "../../organisation/ui/page/PagePartenaires";
import { PageEvenementSecurite } from "../../incident/ui/page/PageEvenementSecurite";
import { PageSecurite } from "../../incident/ui/page/PageSecurite";
import { PageLocataire } from "../../locataire/ui/page/PageLocataire";
import { PageLicences } from "../../locataire/ui/page/PageLicences";
import { PageLocataires } from "../../locataire/ui/page/PageLocataires";
import { PageFacturation } from "../../locataire/ui/page/PageFacturation";
import { PageOffres } from "../../locataire/ui/page/PageOffres";
import { PageErreurInattendue } from "../../commun/ui/page/PageErreurInattendue";
import { PagePreuves } from "../../audit/ui/page/PagePreuves";
import { PagePortabilite } from "../../portabilite/ui/page/PagePortabilite";
import { PageArchives } from "../../retention/ui/page/PageArchives";
import { PageRetention } from "../../retention/ui/page/PageRetention";
import { PageNotifications } from "../../notification/ui/page/PageNotifications";
import { PageCatalogues } from "../../referentiel/ui/page/PageCatalogues";
import { PageTypesIdentifiant } from "../../referentiel/ui/page/PageTypesIdentifiant";
import { PageContingents } from "../../prevision/ui/page/PageContingents";
import { PagePrevisions } from "../../prevision/ui/page/PagePrevisions";
import { PageRecommandations } from "../../prevision/ui/page/PageRecommandations";
import { PagePropositions } from "../../menu/ui/page/PagePropositions";
import { PageSimulation } from "../../menu/ui/page/PageSimulation";
import { PageCycle } from "../../menu/ui/page/PageCycle";
import { PageCycles } from "../../menu/ui/page/PageCycles";
import { PageMenuDuJour } from "../../menu/ui/page/PageMenuDuJour";
import { PageRegles } from "../../menu/ui/page/PageRegles";
import { PageCatalogue } from "../../catalogue/ui/page/PageCatalogue";
import { PageFicheDenree } from "../../catalogue/ui/page/PageFicheDenree";
import { PagePrixContrats } from "../../tarification/ui/page/PagePrixContrats";
import { PageListePrix } from "../../tarification/ui/page/PageListePrix";
import { PageContrat } from "../../tarification/ui/page/PageContrat";
import { PageBottinRecettes } from "../../recette/ui/page/PageBottinRecettes";
import { PageFicheRecette } from "../../recette/ui/page/PageFicheRecette";
import { PageBrouillonRecette } from "../../recette/ui/page/PageBrouillonRecette";
import { PageCoutsRecettes } from "../../cout/ui/page/PageCoutsRecettes";
import { PageJournee } from "../../production/ui/page/PageJournee";
import { BandeauSynchronisation } from "../../synchronisation/ui/composant/BandeauSynchronisation";
import { IndicateurAvisNonLus } from "../../pilotage/ui/composant/IndicateurAvisNonLus";
import { PageParametresSynchronisation } from "../../synchronisation/ui/page/PageParametresSynchronisation";
import { PageSynchronisation } from "../../synchronisation/ui/page/PageSynchronisation";
import { PageRegistres } from "../../production/ui/page/PageRegistres";
import { PageCreditsFournisseur } from "../../finance/ui/page/PageCreditsFournisseur";
import { PagePrixFactures } from "../../finance/ui/page/PagePrixFactures";
import { PageBudgets } from "../../finance/ui/page/PageBudgets";
import { PageTransferts } from "../../finance/ui/page/PageTransferts";
import { PageInventaire } from "../../inventaire/ui/page/PageInventaire";
import { PageRegistreCongelation } from "../../inventaire/ui/page/PageRegistreCongelation";
import { PagePriseInventaire } from "../../inventaire/ui/page/PagePriseInventaire";
import { PagePrisesInventaire } from "../../inventaire/ui/page/PagePrisesInventaire";
import { PageCommandes } from "../../approvisionnement/ui/page/PageCommandes";
import { PageCommande } from "../../approvisionnement/ui/page/PageCommande";
import { PageReception } from "../../approvisionnement/ui/page/PageReception";
import { PageReceptions } from "../../approvisionnement/ui/page/PageReceptions";
import { PageAlertes } from "../../pilotage/ui/page/PageAlertes";
import { PageAnomalies } from "../../pilotage/ui/page/PageAnomalies";
import { PageParametresAlertes } from "../../pilotage/ui/page/PageParametresAlertes";
import { PageParametresAnomalies } from "../../pilotage/ui/page/PageParametresAnomalies";
import { PageRapportsCouts } from "../../pilotage/ui/page/PageRapportsCouts";
import { PageTableauDeBordPilotage } from "../../pilotage/ui/page/PageTableauDeBordPilotage";
import { PageConnecteursReprise } from "../../integration/ui/page/PageConnecteursReprise";
import { PageDemandesTraiteur } from "../../traiteur/ui/page/PageDemandesTraiteur";
import { PageMesDemandes } from "../../traiteur/ui/page/PageMesDemandes";
import { PageNouvelleDemande } from "../../traiteur/ui/page/PageNouvelleDemande";

/** Tablette hors ligne (VF-15) : lien « Synchronisation » et indicateur global, réservés à qui peut synchroniser. */
const PERMISSION_SYNCHRONISATION = "synchronisation.synchroniser";

/** Groupes de la barre latérale, dans l'ordre des maquettes (UI-01 à UI-16) : seules les vues livrées y figurent. */
const GROUPES: readonly GroupeNavigation[] = [
  { cle: "ensemble", liens: [{ chemin: "/", libelle: "tableauDeBord" }, { chemin: "/alertes", libelle: "alertes" }, { chemin: "/aide", libelle: "aide" }] },
  { cle: "compte", liens: [{ chemin: "/compte/second-facteur", libelle: "secondFacteur" }] },
  { cle: "planification", liens: [{ chemin: "/planification/recettes", libelle: "recettes", permission: "recette.lire" },
    { chemin: "/planification/contingents", libelle: "contingents", permission: "prevision.lire" },
    { chemin: "/planification/previsions", libelle: "previsions", permission: "prevision.lire" },
    { chemin: "/planification/cycles", libelle: "cycles", permission: "menu.lire" },
    { chemin: "/planification/recommandations", libelle: "recommandations", permission: "prevision.lire" },
    { chemin: "/planification/regles", libelle: "reglesComposition", permission: "menu.lire" },
    { chemin: "/planification/couts", libelle: "couts", permission: "cout.lire" }] },
  { cle: "site", liens: [{ chemin: "/site/journee", libelle: "journee", permission: "production.lire" },
    { chemin: "/site/registres", libelle: "registres", permission: "production.lire" },
    { chemin: "/site/traiteur", libelle: "demandesTraiteur", permission: "traiteur.lire" }] },
  { cle: "resident", liens: [{ chemin: "/resident/menu-du-jour", libelle: "menuDuJour", permission: "menu.consulter-jour" },
    { chemin: "/resident/traiteur", libelle: "mesDemandesTraiteur", permission: "traiteur.demander" }] },
  { cle: "fournisseur", liens: [{ chemin: "/fournisseur/credits", libelle: "creditsFournisseur", permission: "finance.controle.repondre" }] },
  { cle: "approvisionnement", liens: [{ chemin: "/approvisionnement/catalogue", libelle: "catalogueDenrees", permission: "catalogue.lire" },
    { chemin: "/approvisionnement/prix", libelle: "prixContrats", permission: "tarification.lire" },
    { chemin: "/approvisionnement/commandes", libelle: "commandes", permission: "approvisionnement.lire" },
    { chemin: "/approvisionnement/receptions", libelle: "receptions", permission: "approvisionnement.lire" }] },
  { cle: "site", liens: [{ chemin: "/site/inventaire", libelle: "inventaire", permission: "inventaire.lire" },
    { chemin: "/site/prises-inventaire", libelle: "prisesInventaire", permission: "inventaire.lire" },
    { chemin: "/site/transferts", libelle: "transferts", permission: "finance.lire" },
    { chemin: "/site/synchronisation", libelle: "synchronisation", permission: PERMISSION_SYNCHRONISATION }] },
  { cle: "finances", liens: [{ chemin: "/finances/prix-factures", libelle: "prixFactures", permission: "finance.controle.lire" },
    { chemin: "/finances/budgets", libelle: "budgets", permission: "finance.budget.lire" },
    { chemin: "/finances/rapports", libelle: "rapportsCouts", permission: "pilotage.lire" }] },
  { cle: "plateforme", liens: [{ chemin: "/plateforme/locataires", libelle: "locataires", permission: "plateforme.locataires.lire" },
    { chemin: "/plateforme/offres", libelle: "offres", permission: "plateforme.offres.lire" },
    { chemin: "/plateforme/facturation", libelle: "facturation", permission: "plateforme.facturation.lire" }] },
  { cle: "configuration", liens: [{ chemin: "/administration/catalogues", libelle: "catalogues", permission: "referentiel.lire" },
    { chemin: "/administration/types-identifiant", libelle: "typesIdentifiant", permission: "referentiel.lire" },
    { chemin: "/administration/formulaires", libelle: "formulaires", permission: "configuration.administrer" },
    { chemin: "/administration/aides", libelle: "aidesTenant", permission: "configuration.administrer" }] },
  { cle: "administration", liens: [{ chemin: "/administration/acces", libelle: "acces", permission: "identite.lire" },
    { chemin: "/administration/annuaire", libelle: "annuaire", permission: "identite.lire" },
    { chemin: "/administration/federation", libelle: "federation", permission: "identite.lire" },
    { chemin: "/administration/licences", libelle: "licences", permission: "licences.lire" },
    { chemin: "/administration/connecteurs", libelle: "connecteursReprise", permission: "integration.lire" },
    { chemin: "/administration/installations", libelle: "installations", permission: "organisation.lire" },
    { chemin: "/administration/partenaires", libelle: "partenaires", permission: "organisation.lire" }, { chemin: "/administration/journal", libelle: "journal", permission: "audit.configuration.lire" },
    { chemin: "/administration/anomalies", libelle: "anomalies", permission: "pilotage.anomalies.lire" },
    { chemin: "/administration/saisies", libelle: "journalSaisies", permission: "audit.saisies.lire" },
    { chemin: "/administration/tableau-de-bord", libelle: "tableauDeBordTenant", permission: "configuration.administrer" },
    { chemin: "/administration/alertes", libelle: "seuilsAlertes", permission: "pilotage.alertes.configurer" },
    { chemin: "/administration/notifications", libelle: "notifications", permission: "notification.administrer" },
    { chemin: "/administration/retention", libelle: "retention", permission: "retention.administrer" },
    { chemin: "/administration/synchronisation", libelle: "parametresSynchronisation", permission: "synchronisation.parametrer" },
    { chemin: "/administration/archives", libelle: "archives", permission: "retention.archives.lire" },
    { chemin: "/administration/portabilite", libelle: "portabilite", permission: "portabilite.exporter" },
    { chemin: "/administration/preuves", libelle: "preuves", permission: "audit.consultations.lire" },
    { chemin: "/administration/securite", libelle: "securite", permission: "securite.evenements.gerer" }] },
];

/** Repères d'une route pour le fil d'Ariane : groupe de navigation, libellé de la vue, clé d'aide si elle diffère de la vue (MT-11, H-1). */
interface Reperes {
  readonly groupe: string;
  readonly vue: string;
  readonly aide?: string;
}

/** Seules les routes de ce fichier portent un `handle`, toujours des repères. */
function estReperes(valeur: unknown): valeur is Reperes {
  return valeur !== undefined;
}

/** Fil d'Ariane des maquettes : Accueil / groupe / vue courante (annoncée par `aria-current`). */
function FilAriane() {
  const { t } = useTranslation();
  const reperes = useMatches().map((correspondance) => correspondance.handle).filter(estReperes).at(-1);
  if (reperes === undefined) return null;
  return (
    <nav aria-label={t("application.filAriane")} className="fil-ariane">
      <ol>
        <li><Link to="/">{t("application.accueil")}</Link></li>
        <li>{t(`application.groupe.${reperes.groupe}`)}</li>
        <li aria-current="page">{t(`application.${reperes.vue}`)}</li>
      </ol>
    </nav>
  );
}

/**
 * Gabarit des maquettes : bandeau (bouton « Menu »), barre latérale à sous-menus repliables, fil d'Ariane et contenu. Tout reste
 * dans le flux (aucun élément fixe ni collant) : sous 1024 px, la navigation repliée se déplie au-dessus du contenu.
 */
/**
 * Seuls les liens permis à l'utilisateur (MT-06 a, règle 2) ; un groupe sans lien permis disparaît. Un opérateur de la plateforme
 * ne voit que la console (MT-01 bis, règle 1).
 */
function groupesPermis(permissions: ReadonlySet<string> | null, estPlateforme: boolean): readonly GroupeNavigation[] {
  const estPermis = (permission: string | undefined) => (estPlateforme
    ? permission?.startsWith("plateforme.") === true && permissions?.has(permission) === true
    : permission === undefined || permissions?.has(permission) === true);
  const lienPermis = (lien: GroupeNavigation["liens"][number]) => (lien.permissions === undefined ? estPermis(lien.permission)
    : lien.permissions.some(estPermis));
  return GROUPES.map((groupe) => ({ ...groupe, liens: groupe.liens.filter(lienPermis) }))
    .filter((groupe) => groupe.liens.length > 0);
}

/** Onglets des journaux et anomalies (maquette 24), dans l'ordre de la maquette ; seuls ceux permis sont offerts. */
const ONGLETS_JOURNAUX = [{ chemin: "/administration/anomalies", vue: "anomalies", permission: "pilotage.anomalies.lire" },
  { chemin: "/administration/anomalies/seuils", vue: "seuilsAnomalies", permission: "pilotage.anomalies.configurer" },
  { chemin: "/administration/saisies", vue: "journalSaisies", permission: "audit.saisies.lire" },
  { chemin: "/administration/journal", vue: "journal", permission: "audit.configuration.lire" }] as const;

/** Journaux et anomalies (VF-31) : un écran par onglet, chacun sa route ; la navigation entre eux précède le contenu. */
function JournauxEtAnomalies() {
  const { t } = useTranslation();
  const permissions = usePermissions();
  const onglets = ONGLETS_JOURNAUX.filter((onglet) => permissions?.has(onglet.permission) === true)
    .map((onglet) => ({ chemin: onglet.chemin, libelle: t(`application.${onglet.vue}`) }));
  return (
    <>
      <OngletsNavigation libelle={t("application.ongletsJournaux")} onglets={onglets} className="onglets-journaux" />
      <Outlet />
    </>
  );
}

/** Annuaire et second facteur (VM-06) : écritures proposées seulement avec `identite.administrer` (le serveur refuse de toute façon). */
function Annuaire() {
  const permissions = usePermissions();
  return <PageAnnuaire peutAdministrer={permissions?.has("identite.administrer") === true} />;
}

/** Fédération du tenant (VF-26) : écritures proposées seulement avec `identite.administrer` (le serveur refuse de toute façon). */
function Federation() {
  const permissions = usePermissions();
  return <PageFederation peutAdministrer={permissions?.has("identite.administrer") === true} />;
}

/** Contingents et cédules (VF-07a) : écritures proposées seulement avec `prevision.ecrire`. */
function Contingents() {
  const permissions = usePermissions();
  return <PageContingents peutEcrire={permissions?.has("prevision.ecrire") === true} />;
}

/** Prévisions de présence (VF-16) : saisie, facteurs et paramètres proposés selon les permissions (le serveur refuse de toute façon). */
function Previsions() {
  const permissions = usePermissions();
  return <PagePrevisions peutSaisir={permissions?.has("prevision.presences.saisir") === true}
    peutEcrire={permissions?.has("prevision.ecrire") === true} peutParametrer={permissions?.has("prevision.parametrer") === true} />;
}

/**
 * Recommandations : propositions de changement des cycles avec `menu.lire`, décidées avec `menu.ecrire` (VF-19) ; simulation de
 * scénarios avec `menu.lire`, enregistrés et appliqués avec `menu.ecrire` (VF-20) ; popularité relative des plats (VF-17), paramètres
 * proposés avec `prevision.parametrer`.
 */
function Recommandations() {
  const permissions = usePermissions();
  const lecteurMenus = permissions?.has("menu.lire") === true;
  const propositions = lecteurMenus ? <PagePropositions peutDecider={permissions.has("menu.ecrire")} /> : undefined;
  const simulation = lecteurMenus ? <PageSimulation peutEcrire={permissions.has("menu.ecrire")} /> : undefined;
  return <PageRecommandations peutParametrer={permissions?.has("prevision.parametrer") === true}
    {...(propositions === undefined ? {} : { propositions })} {...(simulation === undefined ? {} : { simulation })} />;
}

/** Ma journée (VF-13) : saisie avec `production.enregistrer`, paramètres avec `production.parametrer`. */
function Journee() {
  const permissions = usePermissions();
  return <PageJournee peutEnregistrer={permissions?.has("production.enregistrer") === true}
    peutParametrer={permissions?.has("production.parametrer") === true} peutLireRecettes={permissions?.has("recette.lire") === true}
    peutLirePrevisions={permissions?.has("prevision.lire") === true} />;
}

/**
 * Registres du site (VF-13) : saisie et correction avec `production.enregistrer` ; l'onglet « Congélation » (VF-12) est le registre
 * du module inventaire, lu avec `inventaire.lire` et tenu avec `inventaire.ecrire` ; le réemploi proposé par le menu (VF-19) est lu
 * avec `menu.lire`.
 */
function RegistresSite() {
  const permissions = usePermissions();
  const peutCongeler = permissions?.has("inventaire.ecrire") === true;
  const registreCongelation = permissions?.has("inventaire.lire") === true
    ? (siteId: string) => <PageRegistreCongelation siteId={siteId} peutEnregistrer={peutCongeler} /> : undefined;
  return <PageRegistres peutEnregistrer={permissions?.has("production.enregistrer") === true}
    peutLireReemplois={permissions?.has("menu.lire") === true} {...(registreCongelation === undefined ? {} : { registreCongelation })} />;
}

/** Demandes de traiteur d'un site (VF-30) : décisions et service avec `traiteur.examiner`, délai minimal avec `traiteur.parametrer`. */
function DemandesTraiteur() {
  const permissions = usePermissions();
  return <PageDemandesTraiteur peutExaminer={permissions?.has("traiteur.examiner") === true}
    peutParametrer={permissions?.has("traiteur.parametrer") === true} />;
}

/** Menu du jour de l'espace résident (VF-42) : lien vers une demande de traiteur seulement avec `traiteur.demander`. */
function MenuDuJourResident() {
  const permissions = usePermissions();
  return <PageMenuDuJour peutDemanderTraiteur={permissions?.has("traiteur.demander") === true} />;
}

/** Cycles de menus (VF-07b) : écritures proposées seulement avec `menu.ecrire`. */
function Cycles() {
  const permissions = usePermissions();
  return <PageCycles peutEcrire={permissions?.has("menu.ecrire") === true} />;
}

/** Cycle de menus (VF-08) : composer et soumettre avec `menu.ecrire`, valider avec `menu.valider`, coût prévisionnel avec `cout.lire`. */
function CycleMenus() {
  const permissions = usePermissions();
  return <PageCycle peutEcrire={permissions?.has("menu.ecrire") === true} peutValider={permissions?.has("menu.valider") === true}
    peutLireCouts={permissions?.has("cout.lire") === true} />;
}

/** Règles de composition (VF-08) : modifiables seulement avec `menu.configurer`. */
function ReglesComposition() {
  const permissions = usePermissions();
  return <PageRegles peutConfigurer={permissions?.has("menu.configurer") === true} peutLireCouts={permissions?.has("cout.lire") === true} />;
}

/** Coût de revient (VF-06) : bornes des intervalles modifiables seulement avec `cout.ecrire`. */
function CoutsRecettes() {
  const permissions = usePermissions();
  return <PageCoutsRecettes peutEcrire={permissions?.has("cout.ecrire") === true} />;
}

/** Inventaire (VF-11) : ajustements avec `inventaire.ecrire`, paramètres du tenant avec `inventaire.configurer`. */
function Inventaire() {
  const permissions = usePermissions();
  return <PageInventaire peutEcrire={permissions?.has("inventaire.ecrire") === true} peutConfigurer={permissions?.has("inventaire.configurer") === true} />;
}

/** Prises d'inventaire (VF-11) : commencer, compter et terminer avec `inventaire.ecrire`. */
function PrisesInventaire() {
  const permissions = usePermissions();
  return <PagePrisesInventaire peutEcrire={permissions?.has("inventaire.ecrire") === true} />;
}

/** Une prise d'inventaire (VF-11) : comptage avec `inventaire.ecrire`, sinon lecture seule. */
function PriseInventaire() {
  const permissions = usePermissions();
  return <PagePriseInventaire peutEcrire={permissions?.has("inventaire.ecrire") === true} />;
}

/** Transactions intersites (VF-23) : envoi et réception avec `finance.transferer`, décision avec `finance.approuver`, seuil avec
 * `finance.parametrer`. */
function Transferts() {
  const permissions = usePermissions();
  return <PageTransferts peutTransferer={permissions?.has("finance.transferer") === true} peutApprouver={permissions?.has("finance.approuver") === true}
    peutParametrer={permissions?.has("finance.parametrer") === true} />;
}

/** Contrôle des prix facturés (VF-21) : saisie avec `finance.controle.saisir`, émission avec `finance.controle.emettre`, tolérances
 * avec `finance.parametrer`. */
function PrixFactures() {
  const permissions = usePermissions();
  return <PagePrixFactures peutSaisir={permissions?.has("finance.controle.saisir") === true}
    peutEmettre={permissions?.has("finance.controle.emettre") === true} peutParametrer={permissions?.has("finance.parametrer") === true} />;
}

/** Budgets et information financière (VF-22) : saisie avec `finance.budget.saisir`, approbation avec `finance.budget.approuver`,
 * prévisionnel du prestataire avec `finance.previsionnel.saisir`, seuils avec `finance.parametrer`. */
function Budgets() {
  const permissions = usePermissions();
  return <PageBudgets peutSaisir={permissions?.has("finance.budget.saisir") === true} peutApprouver={permissions?.has("finance.budget.approuver") === true}
    peutSaisirPrevisionnel={permissions?.has("finance.previsionnel.saisir") === true} peutParametrer={permissions?.has("finance.parametrer") === true} />;
}

/** Commandes aux fournisseurs (VF-09) : préparation proposée seulement avec `approvisionnement.ecrire`. */
function Commandes() {
  const permissions = usePermissions();
  return <PageCommandes peutEcrire={permissions?.has("approvisionnement.ecrire") === true} />;
}

/** Commande (VF-09) : quantités et soumission avec `approvisionnement.ecrire`, décision avec `.valider`, canal avec `.configurer`. */
function CommandeFournisseur() {
  const permissions = usePermissions();
  return <PageCommande peutEcrire={permissions?.has("approvisionnement.ecrire") === true}
    peutValider={permissions?.has("approvisionnement.valider") === true}
    peutConfigurer={permissions?.has("approvisionnement.configurer") === true} />;
}

/** Réception d'une commande envoyée (VF-10) : commencer, constater et attester avec `approvisionnement.recevoir`. */
function ReceptionCommande() {
  const permissions = usePermissions();
  return <PageReception peutRecevoir={permissions?.has("approvisionnement.recevoir") === true} />;
}

/** Catalogue des denrées (VF-02) : écritures proposées seulement avec `catalogue.ecrire`. */
function CatalogueDenrees() {
  const permissions = usePermissions();
  return <PageCatalogue peutEcrire={permissions?.has("catalogue.ecrire") === true} />;
}

/** Fiche d'une denrée (VF-02) : écritures proposées seulement avec `catalogue.ecrire`. */
function FicheDenree() {
  const permissions = usePermissions();
  return <PageFicheDenree peutEcrire={permissions?.has("catalogue.ecrire") === true} />;
}

/** Prix et contrats (VF-03) : chargement proposé avec `tarification.charger`, examen, seuil et contrats avec `tarification.ecrire`. */
function PrixContrats() {
  const permissions = usePermissions();
  return <PagePrixContrats peutCharger={permissions?.has("tarification.charger") === true}
    peutEcrire={permissions?.has("tarification.ecrire") === true} />;
}

/** Liste de prix (VF-03) : examen de la quarantaine proposé seulement avec `tarification.ecrire`. */
function ListePrix() {
  const permissions = usePermissions();
  return <PageListePrix peutEcrire={permissions?.has("tarification.ecrire") === true} />;
}

/** Contrat d'approvisionnement (VF-03) : ajout d'un prix convenu proposé seulement avec `tarification.ecrire`. */
function ContratApprovisionnement() {
  const permissions = usePermissions();
  return <PageContrat peutEcrire={permissions?.has("tarification.ecrire") === true} />;
}

/**
 * Connecteurs et reprise des données (VF-28, VF-29) : réglages, tirages et relances proposés seulement avec `integration.connecter` ;
 * dépôt, application et rejeu seulement avec `integration.reprendre`.
 */
function ConnecteursReprise() {
  const permissions = usePermissions();
  return <PageConnecteursReprise peutReprendre={permissions?.has("integration.reprendre") === true}
    peutConnecter={permissions?.has("integration.connecter") === true} />;
}

/** Bottin de recettes (VF-04) : création proposée seulement avec `recette.ecrire`. */
function BottinRecettes() {
  const permissions = usePermissions();
  return <PageBottinRecettes peutEcrire={permissions?.has("recette.ecrire") === true} peutLireCouts={permissions?.has("cout.lire") === true} />;
}

/** Fiche recette (VF-04) : fiche avec `recette.ecrire`, versions avec `recette.proposer`, activation avec `recette.approuver`. */
function FicheRecette() {
  const permissions = usePermissions();
  return <PageFicheRecette peutEcrire={permissions?.has("recette.ecrire") === true}
    peutProposer={permissions?.has("recette.proposer") === true} peutApprouver={permissions?.has("recette.approuver") === true}
    peutLireCouts={permissions?.has("cout.lire") === true} />;
}

/**
 * Accueil selon la portée : tableau de bord par profil (VF-25 ; indicateurs retenus par le tenant, MT-06 a), ou console pour un
 * opérateur de la plateforme (MT-01 bis, CA-1).
 */
function Accueil() {
  if (useEstOperateurPlateforme()) return <Navigate to="/plateforme/locataires" replace />;
  return <PageTableauDeBordPilotage />;
}

function Gabarit() {
  const { t } = useTranslation();
  const menu = useMenuPrincipal();
  const permissions = usePermissions();
  const estPlateforme = useEstOperateurPlateforme();
  return (
    <>
      <a className="lien-evitement" href="#contenu">{t("application.allerAuContenu")}</a>
      <header className="bandeau">
        <button type="button" className="bascule-menu" aria-expanded={menu.estOuvert} aria-controls="navigation-principale"
          onClick={menu.basculer}>
          <span className="icone-menu" aria-hidden="true" />
          {t("application.menu")}
        </button>
        <p>{t("application.titre")}</p>
        {!estPlateforme && <IndicateurAvisNonLus />}
        <AideEcranCourant />
        <BoutonDeconnexion />
      </header>
      <RenouvellementSession />
      {permissions?.has(PERMISSION_SYNCHRONISATION) === true && <BandeauSynchronisation />}
      <div className={menu.estOuvert ? "cadre" : "cadre cadre-replie"}>
        {menu.estOuvert && <NavigationPrincipale id="navigation-principale" groupes={groupesPermis(permissions, estPlateforme)} onNaviguer={menu.apresNavigation} />}
        <div className="contenu" id="contenu" tabIndex={-1}>
          <FilAriane />
          <Outlet />
        </div>
      </div>
    </>
  );
}

const reperes = (groupe: string, vue: string, aide?: string): Reperes => (aide === undefined ? { groupe, vue } : { groupe, vue, aide });

/** Aide de l'écran courant (MT-11, règle 1) : la clé vient des repères de la route affichée. */
function AideEcranCourant() {
  const courants = useMatches().map((correspondance) => correspondance.handle).filter(estReperes).at(-1);
  return courants === undefined ? null : <BoutonAide key={cleAide(courants)} cle={cleAide(courants)} />;
}

/** Toutes les routes, imbriquées comprises (les onglets des journaux sont regroupés sous un gabarit, VF-31), dans l'ordre. */
function aplatir(liste: readonly RouteObject[]): readonly RouteObject[] {
  return liste.flatMap((route) => [route, ...aplatir(route.children ?? [])]);
}

/** Clés d'aide de toutes les routes de l'application, dans l'ordre des routes (aide de la page d'aide et des compléments). */
function clesDesRoutes(): readonly string[] {
  return [...new Set(aplatir(routes).map((route) => route.handle as unknown)
    .filter((handle): handle is Reperes => handle !== undefined && handle !== null).map(cleAide))];
}

/** Compléments du tenant : toutes les clés d'aide des routes (écran connu ou orphelin, règle 5), lues au rendu. */
function AidesDeLOrganisation() {
  return <PageAidesTenant cles={clesDesRoutes()} />;
}

/** Page « Aide » : seuls les écrans dont le lien de menu est permis (même filtre que la navigation, MT-11 règle 7). */
function AideDesEcransPermis() {
  const permissions = usePermissions();
  const estPlateforme = useEstOperateurPlateforme();
  const parChemin = new Map(aplatir(routes).filter((route) => route.path !== undefined && route.handle !== undefined)
    .map((route) => [route.path, cleAide(route.handle as Reperes)]));
  const cles = groupesPermis(permissions, estPlateforme).flatMap((groupe) => groupe.liens)
    .map((lien) => parChemin.get(lien.chemin)).filter((cle): cle is string => cle !== undefined);
  return <PageAide cles={[...new Set(cles)]} />;
}

export const routes: RouteObject[] = [
  { path: "/vitrine", element: <PageVitrine />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion", element: <PageConnexion />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion/organisation", element: <PageRetourOrganisation />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion/mot-de-passe-oublie", element: <PageMotDePasseOublie />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion/reinitialisation", element: <PageReinitialisationMotDePasse />, errorElement: <PageErreurInattendue /> },
  {
    element: <GardeSession><Gabarit /></GardeSession>,
    errorElement: <PageErreurInattendue />,
    children: [
      { path: "/", element: <Accueil />, handle: reperes("ensemble", "tableauDeBord") },
      { path: "/administration/types-identifiant", element: <PageTypesIdentifiant />, handle: reperes("configuration", "typesIdentifiant") },
      { path: "/administration/installations", element: <PageInstallations />, handle: reperes("administration", "installations") },
      { path: "/administration/partenaires", element: <PagePartenaires />, handle: reperes("administration", "partenaires") },
      { path: "/administration/catalogues", element: <PageCatalogues />, handle: reperes("configuration", "catalogues") },
      { path: "/administration/acces", element: <PageAcces />, handle: reperes("administration", "acces") },
      { path: "/administration/annuaire", element: <Annuaire />, handle: reperes("administration", "annuaire") },
      { path: "/administration/federation", element: <Federation />, handle: reperes("administration", "federation") },
      { path: "/administration/licences", element: <PageLicences />, handle: reperes("administration", "licences") },
      { path: "/administration/connecteurs", element: <ConnecteursReprise />, handle: reperes("administration", "connecteursReprise") },
      { path: "/compte/second-facteur", element: <PageSecondFacteur />, handle: reperes("compte", "secondFacteur") },
      {
        element: <JournauxEtAnomalies />,
        children: [
          { path: "/administration/journal", element: <PageJournal />, handle: reperes("administration", "journal") },
          { path: "/administration/anomalies", element: <PageAnomalies />, handle: reperes("administration", "anomalies") },
          { path: "/administration/anomalies/seuils", element: <PageParametresAnomalies />, handle: reperes("administration", "seuilsAnomalies") },
          { path: "/administration/saisies", element: <PageJournalSaisies />, handle: reperes("administration", "journalSaisies") },
        ],
      },
      { path: "/administration/formulaires", element: <PageFormulaires />, handle: reperes("configuration", "formulaires") },
      { path: "/administration/tableau-de-bord", element: <PageParametresTableauDeBord />, handle: reperes("administration", "tableauDeBordTenant") },
      { path: "/administration/alertes", element: <PageParametresAlertes />, handle: reperes("administration", "seuilsAlertes") },
      { path: "/alertes", element: <PageAlertes />, handle: reperes("ensemble", "alertes") },
      { path: "/administration/notifications", element: <PageNotifications />, handle: reperes("administration", "notifications") },
      { path: "/administration/retention", element: <PageRetention />, handle: reperes("administration", "retention") },
      { path: "/administration/synchronisation", element: <PageParametresSynchronisation />,
        handle: reperes("administration", "parametresSynchronisation") },
      { path: "/administration/archives", element: <PageArchives />, handle: reperes("administration", "archives") },
      { path: "/administration/portabilite", element: <PagePortabilite />, handle: reperes("administration", "portabilite") },
      { path: "/administration/preuves", element: <PagePreuves />, handle: reperes("administration", "preuves") },
      { path: "/administration/securite", element: <PageSecurite />, handle: reperes("administration", "securite") },
      { path: "/administration/securite/:id", element: <PageEvenementSecurite />, handle: reperes("administration", "securite", "evenementSecurite") },
      { path: "/plateforme/locataires", element: <PageLocataires />, handle: reperes("plateforme", "locataires") },
      { path: "/plateforme/locataires/:id", element: <PageLocataire />, handle: reperes("plateforme", "locataires", "locataire") },
      { path: "/plateforme/offres", element: <PageOffres />, handle: reperes("plateforme", "offres") },
      { path: "/plateforme/facturation", element: <PageFacturation />, handle: reperes("plateforme", "facturation") },
      { path: "/planification/contingents", element: <Contingents />, handle: reperes("planification", "contingents") },
      { path: "/planification/previsions", element: <Previsions />, handle: reperes("planification", "previsions") },
      { path: "/planification/cycles", element: <Cycles />, handle: reperes("planification", "cycles") },
      { path: "/planification/recommandations", element: <Recommandations />, handle: reperes("planification", "recommandations") },
      { path: "/planification/cycles/:id", element: <CycleMenus />, handle: reperes("planification", "cycles", "cycleMenus") },
      { path: "/planification/regles", element: <ReglesComposition />, handle: reperes("planification", "reglesComposition") },
      { path: "/planification/couts", element: <CoutsRecettes />, handle: reperes("planification", "couts") },
      { path: "/planification/recettes", element: <BottinRecettes />, handle: reperes("planification", "recettes") },
      { path: "/planification/recettes/:id", element: <FicheRecette />, handle: reperes("planification", "recettes", "ficheRecette") },
      { path: "/planification/recettes/:id/brouillon", element: <PageBrouillonRecette />,
        handle: reperes("planification", "recettes", "brouillonRecette") },
      { path: "/site/journee", element: <Journee />, handle: reperes("site", "journee") },
      { path: "/site/registres", element: <RegistresSite />, handle: reperes("site", "registres") },
      { path: "/site/traiteur", element: <DemandesTraiteur />, handle: reperes("site", "demandesTraiteur") },
      { path: "/resident/menu-du-jour", element: <MenuDuJourResident />, handle: reperes("resident", "menuDuJour") },
      { path: "/resident/traiteur", element: <PageMesDemandes />, handle: reperes("resident", "mesDemandesTraiteur") },
      { path: "/resident/traiteur/nouvelle", element: <PageNouvelleDemande />,
        handle: reperes("resident", "nouvelleDemandeTraiteur") },
      { path: "/finances/rapports", element: <PageRapportsCouts />, handle: reperes("finances", "rapportsCouts") },
      { path: "/finances/prix-factures", element: <PrixFactures />, handle: reperes("finances", "prixFactures") },
      { path: "/fournisseur/credits", element: <PageCreditsFournisseur />, handle: reperes("fournisseur", "creditsFournisseur") },
      { path: "/finances/budgets", element: <Budgets />, handle: reperes("finances", "budgets") },
      { path: "/approvisionnement/catalogue", element: <CatalogueDenrees />, handle: reperes("approvisionnement", "catalogueDenrees") },
      { path: "/approvisionnement/catalogue/:id", element: <FicheDenree />,
        handle: reperes("approvisionnement", "catalogueDenrees", "ficheDenree") },
      { path: "/approvisionnement/prix", element: <PrixContrats />, handle: reperes("approvisionnement", "prixContrats") },
      { path: "/approvisionnement/prix/listes/:id", element: <ListePrix />,
        handle: reperes("approvisionnement", "prixContrats", "listePrix") },
      { path: "/approvisionnement/prix/contrats/:id", element: <ContratApprovisionnement />,
        handle: reperes("approvisionnement", "prixContrats", "contratApprovisionnement") },
      { path: "/site/inventaire", element: <Inventaire />, handle: reperes("site", "inventaire") },
      { path: "/site/prises-inventaire", element: <PrisesInventaire />, handle: reperes("site", "prisesInventaire") },
      { path: "/site/prises-inventaire/:priseId", element: <PriseInventaire />, handle: reperes("site", "prisesInventaire", "priseInventaire") },
      { path: "/site/transferts", element: <Transferts />, handle: reperes("site", "transferts") },
      { path: "/site/synchronisation", element: <PageSynchronisation />, handle: reperes("site", "synchronisation") },
      { path: "/approvisionnement/commandes", element: <Commandes />, handle: reperes("approvisionnement", "commandes") },
      { path: "/approvisionnement/commandes/:id", element: <CommandeFournisseur />,
        handle: reperes("approvisionnement", "commandes", "commande") },
      { path: "/approvisionnement/receptions", element: <PageReceptions />, handle: reperes("approvisionnement", "receptions") },
      { path: "/approvisionnement/receptions/:commande", element: <ReceptionCommande />,
        handle: reperes("approvisionnement", "receptions", "reception") },
      { path: "/aide", element: <AideDesEcransPermis />, handle: reperes("ensemble", "aide") },
      { path: "/administration/aides", element: <AidesDeLOrganisation />, handle: reperes("configuration", "aidesTenant") },
      { path: "*", element: <PageIntrouvable /> },
    ],
  },
];

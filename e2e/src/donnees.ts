import ecrans from "../donnees/ecrans.json" with { type: "json" };
import mt01 from "../donnees/mt01-locataires.json" with { type: "json" };
import mt03 from "../donnees/mt03-installations.json" with { type: "json" };
import vf01b from "../donnees/vf01b-partenaires.json" with { type: "json" };
import vf01c from "../donnees/vf01c-portee-organisation.json" with { type: "json" };
import vf01d from "../donnees/vf01d-modification-site.json" with { type: "json" };
import mt04 from "../donnees/mt04-catalogues.json" with { type: "json" };
import mt07 from "../donnees/mt07-acces.json" with { type: "json" };
import st14 from "../donnees/st14-authentification.json" with { type: "json" };
import mt05 from "../donnees/mt05-journal.json" with { type: "json" };
import mt06 from "../donnees/mt06-tableau-de-bord.json" with { type: "json" };
import mt06b from "../donnees/mt06b-formulaires.json" with { type: "json" };
import mt08 from "../donnees/mt08-notifications.json" with { type: "json" };
import mt08b from "../donnees/mt08b-retention.json" with { type: "json" };
import mt08c from "../donnees/mt08c-archivage.json" with { type: "json" };
import mt11 from "../donnees/mt11-aide.json" with { type: "json" };
import eft006 from "../donnees/eft006-multi-tenant.json" with { type: "json" };
import mt09 from "../donnees/mt09-export.json" with { type: "json" };
import mt09b from "../donnees/mt09b-destruction.json" with { type: "json" };
import mt09c from "../donnees/mt09c-preuves.json" with { type: "json" };
import mt01bis from "../donnees/mt01bis-console.json" with { type: "json" };
import st12a from "../donnees/st12a-securite.json" with { type: "json" };
import mt02ter from "../donnees/mt02ter-connexion.json" with { type: "json" };
import ef014 from "../donnees/ef014-droits.json" with { type: "json" };
import mt10a from "../donnees/mt10a-modules.json" with { type: "json" };
import mt10b from "../donnees/mt10b-offres.json" with { type: "json" };
import mt12a from "../donnees/mt12a-fournisseur.json" with { type: "json" };
import mt10c from "../donnees/mt10c-facturation.json" with { type: "json" };
import ef012r from "../donnees/ef012-referentiels-refus.json" with { type: "json" };
import ef003 from "../donnees/ef003-edition-concurrente.json" with { type: "json" };
import vm02 from "../donnees/vm02-connexion-locale.json" with { type: "json" };
import vm06 from "../donnees/vm06-ldaps-mfa.json" with { type: "json" };
import vf07 from "../donnees/vf07-planification.json" with { type: "json" };
import vf13 from "../donnees/vf13-production.json" with { type: "json" };
import vf24 from "../donnees/vf24-rapports.json" with { type: "json" };
import vf51 from "../donnees/vf51-rapports-comptables.json" with { type: "json" };
import vf14 from "../donnees/vf14-alertes.json" with { type: "json" };
import vf50 from "../donnees/vf50-abonnements-alertes.json" with { type: "json" };
import vf52 from "../donnees/vf52-profils-tableau-de-bord.json" with { type: "json" };
import vf56 from "../donnees/vf56-avis-et-ordre.json" with { type: "json" };
import vf59 from "../donnees/vf59-avis-par-courriel.json" with { type: "json" };
import vf25 from "../donnees/vf25-tableaux-de-bord.json" with { type: "json" };
import vf16 from "../donnees/vf16-previsions.json" with { type: "json" };
import vf17 from "../donnees/vf17-popularite.json" with { type: "json" };
import vf19 from "../donnees/vf19-recommandations.json" with { type: "json" };
import vf20 from "../donnees/vf20-simulation.json" with { type: "json" };
import vf18 from "../donnees/vf18-quantites.json" with { type: "json" };
import vf02 from "../donnees/vf02-catalogue.json" with { type: "json" };
import vf26 from "../donnees/vf26-federation.json" with { type: "json" };
import vf32 from "../donnees/vf32-licences.json" with { type: "json" };
import vf27 from "../donnees/vf27-sap.json" with { type: "json" };
import vf28 from "../donnees/vf28-echanges-fournisseurs.json" with { type: "json" };
import vf53 from "../donnees/vf53-reception-avis.json" with { type: "json" };
import vf55 from "../donnees/vf55-lot-fournisseur.json" with { type: "json" };
import vf91 from "../donnees/vf91-reception-complete.json" with { type: "json" };
import vf29 from "../donnees/vf29-reprise.json" with { type: "json" };
import vf49 from "../donnees/vf49-reprise-inventaire.json" with { type: "json" };
import vf64 from "../donnees/vf64-date-ouverture.json" with { type: "json" };
import vf30 from "../donnees/vf30-traiteur.json" with { type: "json" };
import vf31 from "../donnees/vf31-anomalies.json" with { type: "json" };
import vf60 from "../donnees/vf60-prix-factures-anomalies.json" with { type: "json" };
import vf39 from "../donnees/vf39-anomalies-seuils.json" with { type: "json" };
import vf40 from "../donnees/vf40-registres-hors-ligne.json" with { type: "json" };
import vf41 from "../donnees/vf41-suites-finance.json" with { type: "json" };
import vf42 from "../donnees/vf42-menu-du-jour.json" with { type: "json" };
import vf44 from "../donnees/vf44-devise-de-tenue.json" with { type: "json" };
import vf45 from "../donnees/vf45-prestataires-successifs.json" with { type: "json" };
import vf47 from "../donnees/vf47-profil-odata.json" with { type: "json" };
import vf46 from "../donnees/vf46-credits-fournisseur.json" with { type: "json" };
import vf43 from "../donnees/vf43-avis-resident.json" with { type: "json" };
import vf48 from "../donnees/vf48-imputation-traiteur.json" with { type: "json" };
import vf03 from "../donnees/vf03-prix-contrats.json" with { type: "json" };
import vf03b from "../donnees/vf03b-portee-tarification.json" with { type: "json" };
import vf04 from "../donnees/vf04-recettes.json" with { type: "json" };
import vf04b from "../donnees/vf04b-photos.json" with { type: "json" };
import vf05 from "../donnees/vf05-gabarits.json" with { type: "json" };
import vf05b from "../donnees/vf05b-nutrition.json" with { type: "json" };
import vf06 from "../donnees/vf06-couts.json" with { type: "json" };
import vf88 from "../donnees/vf88-cout-bottin.json" with { type: "json" };
import vf89 from "../donnees/vf89-couts-menus.json" with { type: "json" };
import vf90 from "../donnees/vf90-versions-cycles.json" with { type: "json" };
import vf08 from "../donnees/vf08-menus.json" with { type: "json" };
import vf11 from "../donnees/vf11-inventaire.json" with { type: "json" };
import vf12 from "../donnees/vf12-lots-congelation.json" with { type: "json" };
import vf23 from "../donnees/vf23-transferts.json" with { type: "json" };
import vf58 from "../donnees/vf58-lots-et-annulation.json" with { type: "json" };
import vf21 from "../donnees/vf21-prix-factures.json" with { type: "json" };
import vf22 from "../donnees/vf22-budgets.json" with { type: "json" };
import vf15 from "../donnees/vf15-synchronisation.json" with { type: "json" };
import vf09 from "../donnees/vf09-commandes.json" with { type: "json" };
import vf92 from "../donnees/vf92-cycle-de-vie-commandes.json" with { type: "json" };
import vf10 from "../donnees/vf10-reception.json" with { type: "json" };
import indexExigences from "../donnees/exigences/index.json" with { type: "json" };
import populationsEssai from "../../pentest/donnees/populations.json" with { type: "json" };
import { readdirSync, readFileSync } from "node:fs";

/** Données de test lues depuis JSON et validées au chargement : aucun littéral métier dans les tests (normes §6.2). */
/** Écran contrôlé à chaque largeur ; `estAvecAide` : bouton « Aide » du bandeau (toute page sous session, MT-11). */
export interface Ecran { readonly nom: string; readonly chemin: string; readonly titre: string; readonly estAvecAide: boolean }

function exiger(condition: boolean, message: string): void {
  if (!condition) throw new Error(`Données E2E invalides : ${message}`);
}

function texte(valeur: unknown, champ: string): string {
  exiger(typeof valeur === "string" && valeur.length > 0, `${champ} doit être un texte non vide`);
  return valeur as string;
}

function valeursAuGabarit(gabarit: string): void {
  exiger(/#/.test(gabarit), `le gabarit « ${gabarit} » doit contenir des # (chiffres générés au tir)`);
}

export const ECRANS: readonly Ecran[] = ecrans.ecrans.map((ecran) => ({
  nom: texte(ecran.nom, "ecrans[].nom"), chemin: texte(ecran.chemin, "ecrans[].chemin"), titre: texte(ecran.titre, "ecrans[].titre"),
  estAvecAide: ecran.aide !== false,
}));

export interface InstallationGabarit { readonly cas: string; readonly gabaritCode: string; readonly nom: string }


function structure(gabarit: { gabaritCode: string; nom: string }, champ: string): void {
  valeursAuGabarit(gabarit.gabaritCode);
  exiger(/^[A-Z0-9][A-Z0-9_#-]{0,29}$/.test(gabarit.gabaritCode), `${champ}.gabaritCode conforme au code de structure`);
  exiger(gabarit.nom.trim().length >= 2, `${champ}.nom d'au moins deux caractères`);
}

const INSTALLATIONS_MT03 = mt03.installations.map((installation): InstallationGabarit => {
  structure(installation, "installations[]");
  return { ...installation, cas: texte(installation.cas, "installations[].cas") };
});
const [CREATION, DOUBLON, FERMETURE] = INSTALLATIONS_MT03;
exiger(FERMETURE !== undefined, "au moins trois sites MT-03 (création, doublon, fermeture)");
structure(mt03.region, "region");
structure(mt03.lieu, "lieu");
exiger(/^[A-Za-z]+(\/[A-Za-z0-9_+-]+)+$/.test(mt03.implantation.fuseau), "implantation.fuseau IANA (Zone/Ville)");
exiger(/^[1-9]\d{0,4}$/.test(mt03.implantation.capacite), "implantation.capacite entière de 1 à 99 999");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(mt03.fermeture.date), "fermeture.date au format AAAA-MM-JJ");

export const MT03 = {
  tenant: texte(mt03.tenant, "tenant"),
  tenantVoisin: texte(mt03.tenantVoisin, "tenantVoisin"),
  creation: CREATION as InstallationGabarit,
  doublon: DOUBLON as InstallationGabarit,
  fermeture: FERMETURE as InstallationGabarit,
  region: mt03.region,
  lieu: mt03.lieu,
  implantation: { ...mt03.implantation, attendu: texte(mt03.implantation.attendu, "implantation.attendu") },
  dateFermeture: mt03.fermeture.date,
  attendus: {
    active: texte(mt03.attendus.active, "attendus.active"),
    inactive: texte(mt03.attendus.inactive, "attendus.inactive"),
    codeDejaUtilise: texte(mt03.attendus.codeDejaUtilise, "attendus.codeDejaUtilise"),
    installationFermee: texte(mt03.attendus.installationFermee, "attendus.installationFermee"),
  },
};

structure(vf01b.prestataire, "prestataire");
structure(vf01b.fournisseur, "fournisseur");
structure(vf01b.site, "site");
for (const [champ, date] of Object.entries(vf01b.affectation)) exiger(/^\d{4}-\d{2}-\d{2}$/.test(date), `affectation.${champ} au format AAAA-MM-JJ`);
exiger(vf01b.affectation.debut < vf01b.affectation.debutChevauchant, "affectation.debutChevauchant après le début (chevauchement)");

/** VF-01b — organisations partenaires et affectations aux sites. */
export const VF01B = {
  tenant: texte(vf01b.tenant, "tenant"),
  prestataire: vf01b.prestataire,
  fournisseur: { ...vf01b.fournisseur, numeroExterne: texte(vf01b.fournisseur.numeroExterne, "fournisseur.numeroExterne") },
  site: vf01b.site,
  affectation: vf01b.affectation,
  attendus: {
    aucuneAffectation: texte(vf01b.attendus.aucuneAffectation, "attendus.aucuneAffectation"),
    aVenir: texte(vf01b.attendus.aVenir, "attendus.aVenir"),
    terminee: texte(vf01b.attendus.terminee, "attendus.terminee"),
    chevauchement: texte(vf01b.attendus.chevauchement, "attendus.chevauchement"),
  },
};

structure(vf01d.site, "site");
structure(vf01d.prestataire, "prestataire");
exiger(vf01d.modification.nom.trim().length >= 2 && vf01d.autreSession.nom.trim().length >= 2, "noms modifiés d'au moins deux caractères");
exiger(/^[A-Za-z]+(\/[A-Za-z0-9_+-]+)+$/.test(vf01d.modification.fuseau), "modification.fuseau IANA (Zone/Ville)");
exiger(/^[1-9]\d{0,4}$/.test(vf01d.modification.capacite), "modification.capacite entière de 1 à 99 999");
for (const [champ, date] of Object.entries({ debut: vf01d.affectation.debut, fermeture: vf01d.fermeture.date })) {
  exiger(/^\d{4}-\d{2}-\d{2}$/.test(date), `${champ} au format AAAA-MM-JJ`);
}
exiger(vf01d.affectation.debut < vf01d.fermeture.date, "fermeture après le début de l'affectation (sinon refusée)");

/** VF-01d — modification d'un site sous verrou optimiste ; fermeture qui termine les affectations. */
export const VF01D = {
  tenant: texte(vf01d.tenant, "tenant"),
  site: vf01d.site,
  modification: vf01d.modification,
  autreSession: vf01d.autreSession,
  prestataire: vf01d.prestataire,
  affectation: vf01d.affectation,
  dateFermeture: vf01d.fermeture.date,
  attendus: Object.fromEntries(Object.entries(vf01d.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vf01d.attendus, string>>,
};

structure(vf01c.prestataire, "prestataire");
exiger(vf01c.prestataire.nature === "PRESTATAIRE", "prestataire.nature PRESTATAIRE");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(vf01c.affectation.debut), "affectation.debut au format AAAA-MM-JJ");
valeursAuGabarit(vf01c.role.gabaritCode);
valeursAuGabarit(vf01c.utilisateur.gabaritSujet);
exiger(/^[a-z0-9][a-z0-9#-]{1,39}$/.test(vf01c.role.gabaritCode), "role.gabaritCode conforme au code de rôle");

/** VF-01c — portée d'organisation : un utilisateur rattaché à un prestataire ne voit que les sites qu'il dessert. */
export const VF01C = {
  tenant: texte(vf01c.tenant, "tenant"),
  site: { code: texte(vf01c.site.code, "site.code"), nom: texte(vf01c.site.nom, "site.nom"), lieux: [] },
  prestataire: vf01c.prestataire,
  role: { gabaritCode: vf01c.role.gabaritCode, nom: texte(vf01c.role.nom, "role.nom"), permission: texte(vf01c.role.permission, "role.permission") },
  utilisateur: { gabaritSujet: vf01c.utilisateur.gabaritSujet, nomAffiche: texte(vf01c.utilisateur.nomAffiche, "utilisateur.nomAffiche") },
  affectation: { debut: vf01c.affectation.debut },
  libelles: {
    action: texte(vf01c.libelles.action, "libelles.action"), champ: texte(vf01c.libelles.champ, "libelles.champ"),
    enregistrer: texte(vf01c.libelles.enregistrer, "libelles.enregistrer"), actuelle: texte(vf01c.libelles.actuelle, "libelles.actuelle"),
    mettreFin: texte(vf01c.libelles.mettreFin, "libelles.mettreFin"),
    optionDonneurOrdre: texte(vf01c.libelles.optionDonneurOrdre, "libelles.optionDonneurOrdre"),
    option: texte(vf01c.libelles.option, "libelles.option"), region: texte(vf01c.libelles.region, "libelles.region"),
  },
  attendus: { donneurOrdre: texte(vf01c.attendus.donneurOrdre, "attendus.donneurOrdre"), aucun: texte(vf01c.attendus.aucun, "attendus.aucun"),
    nature: texte(vf01c.attendus.nature, "attendus.nature") },
};

export interface ValeurGabarit { readonly cas: string; readonly gabaritCode: string; readonly libelle: string }

const DATE = /^\d{4}-\d{2}-\d{2}$/;
valeursAuGabarit(mt04.catalogue.gabaritCode);
exiger(/^[a-z0-9][a-z0-9#-]{0,39}$/.test(mt04.catalogue.gabaritCode), "catalogue.gabaritCode conforme au code de catalogue");
const VALEURS_MT04 = mt04.valeurs.map((valeur): ValeurGabarit => {
  valeursAuGabarit(valeur.gabaritCode);
  exiger(/^[A-Z0-9][A-Z0-9_.#-]{0,39}$/.test(valeur.gabaritCode), `valeurs[].gabaritCode de « ${valeur.cas} »`);
  return { cas: texte(valeur.cas, "valeurs[].cas"), gabaritCode: valeur.gabaritCode, libelle: texte(valeur.libelle, "valeurs[].libelle") };
});
const [PREMIERE_VALEUR, SECONDE_VALEUR] = VALEURS_MT04;
exiger(SECONDE_VALEUR !== undefined, "au moins deux valeurs MT-04 (cible, puis cible de remplacement)");
valeursAuGabarit(mt04.correspondance.gabaritCodeSource);
valeursAuGabarit(mt04.typeInstallation.gabaritCode);
exiger(DATE.test(mt04.retrait.date) && DATE.test(mt04.remplacement.date), "dates de retrait et de remplacement au format AAAA-MM-JJ");
exiger(/^\d{1,4}$/.test(mt04.donneesReference.ordreValeur), "donneesReference.ordreValeur de 0 à 9999");

export const MT04 = {
  tenant: texte(mt04.tenant, "tenant"),
  tenantVoisin: texte(mt04.tenantVoisin, "tenantVoisin"),
  catalogue: { gabaritCode: mt04.catalogue.gabaritCode, libelle: texte(mt04.catalogue.libelle, "catalogue.libelle") },
  premiereValeur: PREMIERE_VALEUR as ValeurGabarit,
  secondeValeur: SECONDE_VALEUR as ValeurGabarit,
  systemeSource: texte(mt04.correspondance.systemeSource, "correspondance.systemeSource"),
  gabaritCodeSource: mt04.correspondance.gabaritCodeSource,
  dateRetrait: mt04.retrait.date,
  dateRemplacement: mt04.remplacement.date,
  typeInstallation: {
    gabaritCode: mt04.typeInstallation.gabaritCode,
    nom: texte(mt04.typeInstallation.nom, "typeInstallation.nom"),
    type: texte(mt04.typeInstallation.type, "typeInstallation.type"),
    chemin: texte(mt04.typeInstallation.chemin, "typeInstallation.chemin"),
    nouveau: texte(mt04.typeInstallation.nouveau, "typeInstallation.nouveau"),
    champType: texte(mt04.typeInstallation.champType, "typeInstallation.champType"),
    enregistrer: texte(mt04.typeInstallation.enregistrer, "typeInstallation.enregistrer"),
  },
  donneesReference: {
    libelleCatalogue: texte(mt04.donneesReference.libelleCatalogue, "donneesReference.libelleCatalogue"),
    libelleValeur: texte(mt04.donneesReference.libelleValeur, "donneesReference.libelleValeur"),
    ordreValeur: mt04.donneesReference.ordreValeur,
  },
  attendus: {
    enVigueur: texte(mt04.attendus.enVigueur, "attendus.enVigueur"),
    horsVigueur: texte(mt04.attendus.horsVigueur, "attendus.horsVigueur"),
    valeurDejaUtilisee: texte(mt04.attendus.valeurDejaUtilisee, "attendus.valeurDejaUtilisee"),
    cibleRequise: texte(mt04.attendus.cibleRequise, "attendus.cibleRequise"),
    suspendue: texte(mt04.attendus.suspendue, "attendus.suspendue"),
    dejaSuspendue: texte(mt04.attendus.dejaSuspendue, "attendus.dejaSuspendue"),
  },
};

valeursAuGabarit(mt01.locataire.gabaritCode);
exiger(/^[a-z0-9][a-z0-9#-]{1,39}$/.test(mt01.locataire.gabaritCode), "locataire.gabaritCode conforme au code de tenant");
exiger(mt01.locataire.languesActives.includes("fr-CA"), "locataire.languesActives contient fr-CA");
exiger(mt01.motifSuspension.trim().length >= 10, "motifSuspension d'au moins 10 caractères");

export const MT01 = {
  tenantDemo: texte(mt01.tenantDemo, "tenantDemo"),
  locataire: {
    gabaritCode: mt01.locataire.gabaritCode,
    nom: texte(mt01.locataire.nom, "locataire.nom"),
    languesActives: mt01.locataire.languesActives,
    fuseauHoraire: texte(mt01.locataire.fuseauHoraire, "locataire.fuseauHoraire"),
    administrateurInitial: texte(mt01.locataire.administrateurInitial, "locataire.administrateurInitial"),
  },
  motifSuspension: mt01.motifSuspension,
};

valeursAuGabarit(mt07.role.gabaritCode);
valeursAuGabarit(mt07.utilisateur.gabaritSujet);
exiger(/^[a-z0-9][a-z0-9#-]{1,39}$/.test(mt07.role.gabaritCode), "role.gabaritCode conforme au code de rôle");

export const MT07 = {
  tenant: texte(mt07.tenant, "tenant"),
  role: { gabaritCode: mt07.role.gabaritCode, nom: texte(mt07.role.nom, "role.nom"),
    permission: texte(mt07.role.permission, "role.permission") },
  utilisateur: { gabaritSujet: mt07.utilisateur.gabaritSujet, nomAffiche: texte(mt07.utilisateur.nomAffiche, "utilisateur.nomAffiche") },
  attendus: { actif: texte(mt07.attendus.actif, "attendus.actif"), toutLeTenant: texte(mt07.attendus.toutLeTenant, "attendus.toutLeTenant") },
};

exiger(st14.utilisatrice.identifiant !== st14.refus.identifiant, "st14 : l'utilisatrice refusée est distincte (le verrouillage d'un compte ne gêne pas l'autre)");
exiger(Object.values(st14.fournisseur).every((selecteur) => selecteur.startsWith("#")), "st14 : sélecteurs d'identifiant de la page du fournisseur");

/** ST-14 — connexion par le compte de l'organisation : Keycloak de la pile, fédéré à l'annuaire LDAP fictif (ADR 0026). */
export const ST14 = { ...st14, utilisatrice: { identifiant: texte(st14.utilisatrice.identifiant, "utilisatrice.identifiant"),
  motDePasse: texte(st14.utilisatrice.motDePasse, "utilisatrice.motDePasse") } };

valeursAuGabarit(mt05.valeur.gabaritCode);
exiger(/^[a-z][a-z-]*\.[a-z][a-z-]*$/.test(mt05.famille), "famille : « module.famille »");
exiger(mt05.attendus.domaine.startsWith(`${mt05.famille}.`), "le domaine attendu appartient à la famille filtrée");

/** MT-05 — journal de configuration : modification journalisée, versions, intégrité, export de preuve. */
export const MT05 = { ...mt05, tenant: texte(mt05.tenant, "tenant") };

exiger(new Set(mt06.composition).size === mt06.composition.length && mt06.composition.length >= 1 && mt06.composition.length <= 12,
  "composition : 1 à 12 indicateurs sans doublon");

/** MT-06 a — tableau de bord composé par le tenant, menus filtrés par les permissions. */
export const MT06 = { ...mt06, tenant: texte(mt06.tenant, "tenant") };

valeursAuGabarit(mt06b.formulaire.gabaritCode);
exiger(/^[a-z0-9-]{1,40}$/.test(mt06b.formulaire.gabaritCode.replace(/#/g, "0")), "formulaire : code de 1 à 40 minuscules, chiffres, -");

/** MT-06 b — formulaire rédigé dans l'interface, publication refusée à son auteur. */
export const MT06B = { ...mt06b, tenant: texte(mt06b.tenant, "tenant") };

exiger(Object.values(mt08.destinataires).every((adresses) => adresses.length >= 1 && adresses.length <= 20
  && adresses.every((adresse) => /^[^\s@]+@[^\s@]+\.[a-z]{2,}$/.test(adresse))), "destinataires : 1 à 20 adresses courriel valides par type");
exiger(Object.keys(mt08.destinataires).every((type) => type in mt08.libelles), "libellé de chaque type désigné");

/** MT-08 a — destinataires désignés dans l'interface, notification préparée à la mise en exception d'un échange fictif. */
export const MT08 = { ...mt08, tenant: texte(mt08.tenant, "tenant"),
  premierDestinataire: texte(mt08.destinataires.MESSAGE_EN_EXCEPTION[0], "destinataires.MESSAGE_EN_EXCEPTION[0]") };

exiger(Object.values(mt08b.durees).every((jours) => /^\d+$/.test(jours) && Number(jours) >= 30 && Number(jours) <= 3650),
  "durees : nombres entiers de jours dans les bornes de la plateforme");
exiger(Object.keys({ ...mt08b.durees, ...mt08b.horsBornes }).every((categorie) => categorie in mt08b.libelles), "libellé de chaque catégorie");

/** MT-08 b — durée de conservation fixée dans l'interface ; durée hors bornes refusée sur son champ. */
export const MT08B = { ...mt08b, tenant: texte(mt08b.tenant, "tenant"),
  duree: texte(mt08b.durees.NOTIFICATIONS, "durees.NOTIFICATIONS"), horsBornesConsultations: texte(mt08b.horsBornes.CONSULTATIONS_SENSIBLES,
    "horsBornes.CONSULTATIONS_SENSIBLES") };

exiger(mt08c.categorie.trim() !== "", "mt08c-archivage : catégorie protégée");

export const MT08C = { ...mt08c, tenant: texte(mt08c.tenant, "tenant") };

exiger(/^https:\/\/[^\s/]+/.test(mt11.ajout.lienValide) && !mt11.ajout.lienInvalide.startsWith("https://")
  && !mt11.ajout.lienInvalide.startsWith("/"), "mt11-aide : un lien sûr et un lien refusé (https:// ou chemin interne)");
exiger(mt11.ecranConsigne.toLocaleLowerCase().includes(mt11.recherche), "mt11-aide : la recherche retrouve l'écran de la consigne");
exiger(mt11.cheminConsigne.startsWith("/") && mt11.cleConsigne.length > 0, "mt11-aide : écran de la consigne (clé d'aide et chemin interne)");

const ECRANS_MT11 = [...Object.values(mt11.ajout.parLargeur), mt11.ajout.refus];
exiger(new Set([...ECRANS_MT11.map((ecran) => ecran.cle), mt11.cleConsigne]).size === ECRANS_MT11.length + 1,
  "mt11-aide : un écran distinct par largeur, pour le refus et pour la consigne (les largeurs tournent en parallèle)");

/** MT-11 — aide contextuelle de l'écran (consigne de démonstration), index des aides, complément ajouté par l'organisation. */
export const MT11 = { ...mt11, tenant: texte(mt11.tenant, "tenant") };

/** Écran du complément ajouté par la largeur (projet Playwright) en cours : aucune autre largeur n'y touche. */
export function ecranAjoutMt11(projet: string): { readonly cle: string; readonly ecran: string } {
  const ecran = (mt11.ajout.parLargeur as Readonly<Record<string, { cle: string; ecran: string } | undefined>>)[projet];
  exiger(ecran !== undefined, `mt11-aide : aucun écran d'ajout pour ${projet}`);
  return ecran as { cle: string; ecran: string };
}

exiger(mt09.motifTropCourt.trim().length < 5 && mt09.gabaritMotif.length >= 5 && mt09.gabaritMotif.includes("#"),
  "motifs : un trop court, un gabarit valide et unique");

/** MT-09 a — export complet demandé dans l'interface, archive téléchargée, demande consignée au registre. */
export const MT09 = { ...mt09, tenant: texte(mt09.tenant, "tenant") };

exiger(mt09b.demandeur !== mt09b.approbateur, "demandeur et approbateur distincts (double validation)");
exiger(mt09b.motifDestruction.trim().length >= 10 && mt09b.motifSuspension.trim().length >= 10, "motifs de 10 caractères au moins");

/** MT-09 b — tenant fictif inscrit, suspendu, détruit après double validation, attesté (API ; écran avec MT-01 bis). */
export const MT09B = mt09b;

exiger(mt09c.periodeInversee.fin < mt09c.periodeInversee.debut, "période inversée : fin antérieure au début");

/** MT-09 c — isolement vérifié, journal des consultations filtré, dossier de preuves téléchargé. */
export const MT09C = { ...mt09c, tenant: texte(mt09c.tenant, "tenant") };

exiger(mt01bis.demandeur !== mt01bis.approbateur, "console : demandeur et approbateur distincts");
exiger(mt01bis.motifSuspension.length >= 10 && mt01bis.motifDestruction.length >= 10, "console : motifs de 10 caractères au moins");

/** MT-01 bis — console de la plateforme dans l'interface : inscription, suspension, destruction à deux personnes. */
export const MT01BIS = mt01bis;

exiger(st12a.exports > Number(st12a.seuil), "ST-12 a : plus d'exports que le seuil, pour franchir le seuil");

/** ST-12 a — règle des exports fixée dans l'interface, exports réels répétés par l'API (ADR 0196), événement ouvert au registre et sa fiche. */
export const ST12A = { ...st12a, tenant: texte(st12a.tenant, "tenant") };

exiger(mt02ter.pageProtegee.startsWith("/") && !mt02ter.pageProtegee.startsWith("/connexion"), "MT-02 ter : page protégée interne");

/** MT-02 ter — aucune page sans session : connexion par un profil de démonstration, expiration, déconnexion. */
export const MT02TER = { ...mt02ter, profil: texte(mt02ter.profil, "profil") };

exiger(eft006.profils.demonstration !== eft006.profils.voisine, "eft006 : deux profils de connexion distincts (un même sujet, deux tenants)");
exiger(eft006.recette.gabaritNom.includes("Isolement") && Number.isInteger(eft006.recette.portionsBase) && eft006.recette.portionsBase >= 1,
  "eft006 : gabarit de la recette (nom, portions de base entières)");

/** EFT-006 — un même utilisateur affecté à deux tenants ne voit, dans chacun, que les données de ce tenant (profils MT-02 ter). */
export const EFT006 = { ...eft006, tenant: texte(eft006.tenant, "tenant") };

/* ---- Exigences fonctionnelles du devis (scénarios : docs/dossier-analyse/04_roadmap/03_scenarios_e2e_exigences.md) ---- */


exiger(ef014.acces.every((acces) => ["GET", "POST"].includes(acces.methode) && acces.chemin.startsWith("/api/v1/")),
  "EF-014 : accès GET ou POST vers l'API");

/** EF-014 — créer, modifier et valider selon les droits accordés : refus côté serveur hors du rôle. */
export const EF014 = { ...ef014, tenant: texte(ef014.tenant, "tenant") };

valeursAuGabarit(mt10a.locataire.gabaritCode);
valeursAuGabarit(mt10a.role.gabaritCode);
exiger(mt10a.role.permissions.includes(mt10a.module.permission) && mt10a.role.permissions.includes(mt10a.moduleRequis.permission),
  "MT-10 a : le rôle porte les permissions du module et du module requis");
exiger(mt10a.operateur.permissions.every((permission) => permission.startsWith("plateforme.")), "MT-10 a : permissions de plateforme");

/** MT-10 a — modules activables par tenant depuis la console ; refus côté serveur d'un module désactivé. */
export const MT10A = mt10a;

valeursAuGabarit(mt10b.locataire.gabaritCode);
valeursAuGabarit(mt10b.role.gabaritCode);
valeursAuGabarit(mt10b.offre.gabaritCode);
valeursAuGabarit(mt10b.offrePlafonnee.gabaritCode);
valeursAuGabarit(mt10b.nouvelUtilisateur.gabaritSujet);
exiger(mt10b.operateur.permissions.every((permission) => permission.startsWith("plateforme.")), "MT-10 b : permissions de plateforme");
exiger(mt10b.role.permissions.includes(mt10b.offre.optionnel.permission), "MT-10 b : le rôle porte la permission du module optionnel");
exiger(mt10b.offrePlafonnee.plafondLicences >= mt10b.offrePlafonnee.licencesIncluses, "MT-10 b : plafond au moins égal aux licences incluses");

/** MT-10 b — offres de la plateforme, attribution à un tenant, plafond de licences nommées. */
export const MT10B = mt10b;

valeursAuGabarit(mt10c.locataire.gabaritCode);
valeursAuGabarit(mt10c.offre.gabaritCode);
valeursAuGabarit(mt10c.taxe.gabaritCode);
exiger(/^\d{4}-\d{2}$/.test(mt10c.periode), "MT-10 c : période AAAA-MM");
exiger(mt10c.operateur.permissions.includes("plateforme.facturation.administrer"), "MT-10 c : permission de facturation");

/** MT-10 c — taxes, calcul, validation et export des préfactures. */
export const MT10C = mt10c;

/* ---- Scénarios E2E ajoutés le 22 novembre 2026 (e2e/scenarios/*.md) ---- */

valeursAuGabarit(mt12a.locataire.gabaritCode);
valeursAuGabarit(mt12a.role.gabaritCode);
exiger(mt12a.operateur.permissions.every((permission) => permission.startsWith("plateforme.")), "MT-12 a : permissions de plateforme");
exiger(mt12a.rattachee.oid !== mt12a.sansCompte.oid, "MT-12 a : la personne rattachée et celle sans compte sont distinctes");
exiger(mt12a.repertoire.etendue.startsWith(`api://${mt12a.repertoire.audience}/`), "MT-12 a : l'étendue désigne l'API dont l'audience est attendue");

/** MT-12 a — fournisseur d'identité du tenant joué par le bac à sable Entra ID ; adresses selon le lieu d'exécution. */
export const MT12A = { ...mt12a, bacASable: { navigateur: process.env["VINAFOOD_E2E_ENTRA"] ?? "http://localhost:8126",
  api: process.env["VINAFOOD_E2E_ENTRA_API"] ?? "http://entra-bac-a-sable:8080" } };

/* ---- Refus et cas limites par exigence fonctionnelle (26 novembre 2026, e2e/scenarios/refus-par-exigence.md) ---- */

/** Demande refusée par le serveur : qui l'envoie (organisation, sujet), quoi (méthode, chemin, corps) et la réponse RFC 9457 attendue. */
export interface Refus {
  readonly exigence: string; readonly action: string; readonly organisation: "proprietaire" | "voisine"; readonly sujet: string;
  readonly methode: "GET" | "POST"; readonly chemin: string; readonly corps?: unknown; readonly statut: number;
  readonly attendu: Readonly<Record<string, unknown>>;
}

interface RefusBrut {
  readonly exigence: string; readonly action: string; readonly organisation: string; readonly sujet: string; readonly methode: string;
  readonly chemin: string; readonly corps?: unknown; readonly statut: number; readonly attendu: { readonly code?: string;
    readonly erreurs?: readonly { readonly champ: string; readonly code: string }[] };
}

const STATUTS_REFUS = [400, 403, 404, 409, 422];

/** Un refus 400 nomme ses champs fautifs ; un 403 est le refus de droit ; un 404 dit l'élément introuvable (jamais « interdit »). */
function attenduCoherent(refus: RefusBrut): boolean {
  const code = refus.attendu.code ?? "";
  if (refus.statut === 400) return (refus.attendu.erreurs?.length ?? 0) > 0 || code === "commun.requete.illisible";
  if (refus.statut === 403) return code === "commun.securite.acces-refuse";
  if (refus.statut === 404) return code.endsWith("introuvable");
  return code.length > 0;
}

function refusValides(liste: readonly RefusBrut[], jeu: string): readonly Refus[] {
  exiger(liste.length > 0, `${jeu} : au moins un refus`);
  exiger(new Set(liste.map((refus) => refus.action)).size === liste.length, `${jeu} : actions en double`);
  return liste.map((refus): Refus => {
    const champ = `${jeu} « ${refus.action} »`;
    exiger(/^EF-0\d{2}$/.test(refus.exigence), `${champ} : exigence EF-0nn`);
    exiger(["proprietaire", "voisine"].includes(refus.organisation), `${champ} : organisation proprietaire ou voisine`);
    exiger(["GET", "POST"].includes(refus.methode) && refus.chemin.startsWith("/api/v1/"), `${champ} : GET ou POST vers l'API`);
    exiger(STATUTS_REFUS.includes(refus.statut) && attenduCoherent(refus), `${champ} : statut et réponse attendue cohérents`);
    return { ...refus, organisation: refus.organisation as Refus["organisation"], methode: refus.methode as Refus["methode"],
      sujet: texte(refus.sujet, `${champ}.sujet`) };
  });
}

/** Organisation propriétaire des données et organisation voisine (isolation) d'un jeu de refus. */
function organisations(jeu: { readonly tenant: string; readonly tenantVoisin: string }) {
  exiger(jeu.tenant !== jeu.tenantVoisin, "deux organisations distinctes");
  return { proprietaire: texte(jeu.tenant, "tenant"), voisine: texte(jeu.tenantVoisin, "tenantVoisin") };
}

/** EF-007, EF-012, EF-016 — structure, connecteurs et catalogues : refus et isolement. */
export const EF012R = { ...ef012r, organisations: organisations(ef012r), refus: refusValides(ef012r.refus, "EF-012") };

valeursAuGabarit(ef003.catalogue.gabaritCode);
exiger(ef003.attendus.versionCourante.includes(ef003.autreSession.libelle), "EF-003 : le rappel montre le libellé de l'autre session");

/** EF-003 — édition concurrente : l'autre session enregistre pendant que la modale est ouverte (VM-03, ADR 0040). */
export const EF003 = { ...ef003, tenant: texte(ef003.tenant, "tenant") };

exiger(/^[a-z0-9-]+$/.test(vm02.organisation), "VM-02 : code d'organisation (minuscules, chiffres, -)");
exiger(/^[A-Za-z0-9_-]{43}$/.test(vm02.jetonBidon), "VM-02 : jeton bidon au format d'un vrai lien (43 caractères Base64 URL), refusé en 422 et non en 400");
exiger(vm02.identifiantInexistant !== vm02.compte.identifiant,
  "VM-02 : le refus vise un compte inexistant, jamais le compte de démonstration (un échec lui imposerait un délai progressif)");
exiger(vm02.reglesNonRespectees.erreurs.length === vm02.reglesNonRespectees.messages.length
  && vm02.reglesNonRespectees.erreurs.every((erreur) => erreur.champ === "motDePasse" && erreur.code.startsWith("identite.mot-de-passe.")),
"VM-02 : un message attendu par règle non respectée, toutes sur le champ motDePasse");

exiger(/^[0-9]{6}$/.test(vm06.codeFaux) && /^[0-9]{6}$/.test(vm06.codeJuste) && vm06.codeFaux !== vm06.codeJuste,
  "VM-06 : deux codes TOTP distincts de 6 chiffres (faux, juste)");
exiger(/^[A-Za-z0-9_-]{43,}$/.test(vm06.defi.defi), "VM-06 : défi simulé au format d'un vrai défi (256 bits en Base64 URL)");
exiger(vm06.enrolement.uri.startsWith("otpauth://totp/") && /^([A-Z2-7]{4} )*[A-Z2-7]{1,4}$/.test(vm06.enrolement.cle),
  "VM-06 : URL otpauth et clé Base32 groupée par 4");
exiger(vm06.enrolement.cote >= 21 && vm06.enrolement.cote <= 57 && (vm06.enrolement.cote - 17) % 4 === 0,
  "VM-06 : côté d'un code QR de version 1 à 10 (21 à 57 modules)");
exiger(vm06.codesSecours.length === 10 && new Set(vm06.codesSecours).size === 10, "VM-06 : dix codes de secours distincts");
exiger(vm06.annuaire.urlNonChiffree.startsWith("ldap://"), "VM-06 : URL non chiffrée (ldap://) refusée à la saisie");
valeursAuGabarit(vm06.annuaire.gabaritGroupe);
valeursAuGabarit(vm06.annuaire.gabaritPlage);
Object.entries(vm06.attendus).forEach(([cle, valeur]) => { texte(valeur, `attendus.${cle}`); });

/**
 * Matrice du code QR simulé : damier de `cote` modules (une chaîne de « 0 » et « 1 » par rangée, sans zone de silence), comme la
 * rend l'API à l'enrôlement.
 */
function matriceQr(cote: number): readonly string[] {
  return Array.from({ length: cote }, (_, rangee) => Array.from({ length: cote }, (_, colonne) => String((rangee + colonne) % 2)).join(""));
}

/**
 * VM-02 — connexion par compte local, mot de passe oublié et définition du mot de passe. Compte de démonstration créé par le
 * changeset `demo` (mot de passe de démonstration documenté comme tel, jamais un secret réel).
 */
export const VM02 = { ...vm02, compte: { identifiant: texte(vm02.compte.identifiant, "compte.identifiant"),
  motDePasse: texte(vm02.compte.motDePasse, "compte.motDePasse") } };

/**
 * VM-06 — annuaire LDAPS et second facteur hors réseau : réponses du serveur simulées au format du contrat, session réelle
 * ouverte par le compte local de VM-02.
 */
export const VM06 = { ...vm06, enrolement: { ...vm06.enrolement, qr: matriceQr(vm06.enrolement.cote) } };

/** VF-07 — contingent, cycle et site du jeu de démonstration (prevision/demo.sql, menu/demo.sql) : les modales s'ouvrent sans rien créer. */
export const VF07 = {
  contingent: texte(vf07.contingent, "vf07.contingent"),
  cycle: texte(vf07.cycle, "vf07.cycle"),
  site: texte(vf07.site, "vf07.site"),
  debut: texte(vf07.debut, "vf07.debut"),
  dureeProposee: texte(vf07.dureeProposee, "vf07.dureeProposee"),
  exception: texte(vf07.exception, "vf07.exception"),
};

const { demonstration: vf13Demonstration, ...vf13Textes } = vf13;

/**
 * VF-13 — journée du site et registres, sur le camp de démonstration. Le jeu de démonstration (production/demo.sql) date sa journée
 * du jour de la migration : la spec ne s'y fie pas et pose elle-même, par l'API, la production du dîner, un surplus et une perte du
 * jour s'ils manquent (`demonstration`), pour ne dépendre ni d'une base vierge ni du jour de sa création (VF-57). La perte excessive
 * est refusée par le serveur (EF-63) tant qu'elle n'est pas confirmée, et l'essai revient corriger la quantité au lieu de confirmer.
 */
export const VF13 = { ...textes(vf13Textes, "vf13"), demonstration: { ...vf13Demonstration,
  tenant: texte(vf13Demonstration.tenant, "vf13.demonstration.tenant") } };
exiger(VF13.demonstration.production.some((ligne) => ligne.recetteId === VF13.demonstration.surplus.recetteId),
  "vf13.demonstration : le surplus vient d'un mets produit au dîner");
exiger(/^\d+$/.test(VF13.quantiteExcessive), "vf13.quantiteExcessive doit être un entier");

/**
 * VF-24 — rapports de coûts : textes de l'écran et rapport sans donnée (année 2021, antérieure au jeu de démonstration). Les
 * périodes comparées (les deux mois révolus) sont calculées au tir : le jeu de démonstration (pilotage/demo.sql) sert au dîner des
 * deux sites fictifs les 120 jours qui précèdent la migration. Rien n'est écrit : un rapport se lit, un export se télécharge.
 */
export const VF24 = textes(vf24, "vf24");
exiger(VF24.cheminAucuneDonnee.startsWith(`${VF24.chemin}?`), "vf24.cheminAucuneDonnee doit viser l'écran des rapports");

/**
 * VF-51 — rapports comptables (achats reçus, valeur de l'inventaire, coût par convive) dans l'écran des rapports de VF-24 : libellés
 * des choix et des colonnes ; rien n'est écrit.
 */
export const VF51 = textes(vf51, "vf51");
exiger(VF51.chemin === VF24.chemin, "vf51.chemin doit viser l'écran des rapports");
exiger(/^\d{4}-\d{2}-01$/u.test(VF51.moisAchats), "vf51.moisAchats doit être le premier jour d'un mois (AAAA-MM-01)");

/**
 * VF-25 — tableaux de bord par profil : libellés de l'écran `/` ; l'utilisateur des tirs lit les rapports et les coûts sur tout le
 * tenant de démonstration, les quatre profils lui sont donc offerts. Rien n'est écrit.
 */
export const VF25 = textes(vf25, "vf25");
exiger(VF25.chemin === "/", "vf25.chemin doit viser l'accueil");
exiger(VF25.cheminProfilInconnu.startsWith("/?profil="), "vf25.cheminProfilInconnu doit demander un profil à l'accueil");

/**
 * VF-14 — alertes métier (EF-47) : liste `/alertes` (filtres dans l'adresse), carte du tableau de bord et seuils du tenant. Le
 * contenu de la liste dépend de l'instant (alertes calculées à la lecture) : les tirs ne vérifient que ce qui ne varie pas. Seul un
 * enregistrement refusé (seuil hors bornes) est tenté : rien n'est écrit.
 */
export const VF14 = textes(vf14, "vf14");
exiger(VF14.chemin === "/alertes", "vf14.chemin doit viser la liste des alertes");
exiger(VF14.cheminParametres === "/administration/alertes", "vf14.cheminParametres doit viser les seuils des alertes");
exiger(VF14.texteDenree.length >= 2, "vf14.texteDenree doit compter au moins deux caractères");

/** VF-50 — abonnement aux alertes et avis : libellés de l'écran des alertes et de la section des rôles ; rien n'est enregistré. */
export const VF50 = textes(vf50, "vf50");
exiger(VF50.chemin === VF14.chemin, "vf50.chemin doit viser la liste des alertes");
exiger(VF50.cheminParametres === VF14.cheminParametres, "vf50.cheminParametres doit viser les seuils des alertes");
export const VF52 = textes(vf52, "vf52");
exiger(VF52.chemin === "/administration/tableau-de-bord", "vf52.chemin doit viser l'écran « Tableau de bord de l'organisation »");
export const VF56 = textes(vf56, "vf56");
exiger(VF56.cheminProfils === VF52.chemin, "vf56.cheminProfils doit viser l'écran « Tableau de bord de l'organisation »");
exiger(VF56.cheminAvis === `${VF50.chemin}#mes-avis`, "vf56.cheminAvis doit viser la section « Mes avis » de la liste des alertes");
export const VF59 = textes(vf59, "vf59");
exiger(VF59.chemin === VF50.chemin, "vf59.chemin doit viser la liste des alertes");
exiger(VF59.cheminParametres === VF50.cheminParametres, "vf59.cheminParametres doit viser les paramètres des alertes");

/**
 * VF-16 — prévisions de présence : site, facteur et libellés du jeu de démonstration (prevision/presences-facteurs.sql) ; les
 * modales s'ouvrent sans rien enregistrer.
 */
export const VF16 = {
  chemin: texte(vf16.chemin, "vf16.chemin"),
  site: texte(vf16.site, "vf16.site"),
  afficher: texte(vf16.afficher, "vf16.afficher"),
  pourquoi: texte(vf16.pourquoi, "vf16.pourquoi"),
  saisirReel: texte(vf16.saisirReel, "vf16.saisirReel"),
  titreSaisie: texte(vf16.titreSaisie, "vf16.titreSaisie"),
  facteurs: texte(vf16.facteurs, "vf16.facteurs"),
  titreFacteurs: texte(vf16.titreFacteurs, "vf16.titreFacteurs"),
  facteurDeclare: texte(vf16.facteurDeclare, "vf16.facteurDeclare"),
  parametres: texte(vf16.parametres, "vf16.parametres"),
  titreParametres: texte(vf16.titreParametres, "vf16.titreParametres"),
};

/**
 * VF-02 — denrée et article du jeu de démonstration (catalogue/demo.sql) : la recherche par code produit du fournisseur la
 * retrouve, et sa fiche ouvre chaque modale sans rien enregistrer.
 */
export const VF02 = {
  denreeId: texte(vf02.denreeId, "vf02.denreeId"),
  denree: texte(vf02.denree, "vf02.denree"),
  codeArticle: texte(vf02.codeArticle, "vf02.codeArticle"),
  resultatRecherche: texte(vf02.resultatRecherche, "vf02.resultatRecherche"),
  onglets: Object.fromEntries(Object.entries(vf02.onglets).map(([cle, valeur]) => [cle, texte(valeur, `vf02.onglets.${cle}`)])) as
    Record<keyof typeof vf02.onglets, string>,
  libelles: Object.fromEntries(Object.entries(vf02.libelles).map(([cle, valeur]) => [cle, texte(valeur, `vf02.libelles.${cle}`)])) as
    Record<keyof typeof vf02.libelles, string>,
  titres: Object.fromEntries(Object.entries(vf02.titres).map(([cle, valeur]) => [cle, texte(valeur, `vf02.titres.${cle}`)])) as
    Record<keyof typeof vf02.titres, string>,
};
exiger(/^[0-9a-f-]{36}$/.test(VF02.denreeId), "vf02.denreeId doit être un UUID");
exiger(Object.keys(VF02.onglets).length === 4, "vf02.onglets : les quatre onglets de la fiche");
exiger(Object.values(VF02.titres).every((titre) => titre.includes("{}")), "vf02.titres : chaque titre nomme la denrée ou l'article par {}");

/** Titre de modale du jeu VF-02, où « {} » est remplacé par la denrée ou l'article. */
export function titreVf02(gabarit: string, valeur: string): string {
  return gabarit.replace("{}", valeur);
}

/**
 * VF-26 — fédération du tenant : un groupe provisionné simulé au format du contrat (le jeu de démonstration n'en a pas) ; les
 * modales s'ouvrent sans rien émettre ni enregistrer.
 */
export const VF26 = {
  chemin: texte(vf26.chemin, "vf26.chemin"),
  titre: texte(vf26.titre, "vf26.titre"),
  routeGroupes: texte(vf26.routeGroupes, "vf26.routeGroupes"),
  scim: {
    configuration: texte(vf26.scim.configuration, "vf26.scim.configuration"),
    utilisateurs: texte(vf26.scim.utilisateurs, "vf26.scim.utilisateurs"),
    jetonFactice: texte(vf26.scim.jetonFactice, "vf26.scim.jetonFactice"),
  },
  groupe: { ...vf26.groupe, id: texte(vf26.groupe.id, "vf26.groupe.id"), nom: texte(vf26.groupe.nom, "vf26.groupe.nom") },
  attendus: Object.fromEntries(Object.entries(vf26.attendus).map(([cle, valeur]) => [cle, texte(valeur, `vf26.attendus.${cle}`)])) as
    Record<keyof typeof vf26.attendus, string>,
};
exiger(/^[0-9a-f-]{36}$/.test(VF26.groupe.id), "vf26.groupe.id doit être un UUID");
exiger(VF26.scim.configuration.startsWith("/scim/v2/") && VF26.scim.utilisateurs.startsWith("/scim/v2/"),
  "vf26.scim : chemins du point SCIM relayé par le client");
exiger(/^[0-9a-f-]{36}\.[A-Za-z0-9_-]{43}$/.test(VF26.scim.jetonFactice), "vf26.scim.jetonFactice : format d'un jeton SCIM (tenant.secret)");
exiger(VF26.groupe.nom.startsWith("E2E-VF26"), "vf26.groupe.nom : préfixe E2E-VF26, jamais un nom de client");
exiger(VF26.attendus.rolesDuGroupe.endsWith(VF26.groupe.nom), "vf26.attendus.rolesDuGroupe nomme le groupe simulé");
function textes<T extends Readonly<Record<string, unknown>>>(valeurs: T, champ: string): Record<keyof T, string> {
  return Object.fromEntries(Object.entries(valeurs).map(([cle, valeur]) => [cle, texte(valeur, `${champ}.${cle}`)])) as
    Record<keyof T, string>;
}

/**
 * VF-03 — liste en examen et contrat du jeu de démonstration (tarification/demo.sql). Le seul chargement enregistré est un
 * fichier dont une ligne cite un code produit inconnu : la liste est rejetée, aucun prix n'est appliqué et le jeu de
 * démonstration reste intact d'un tir à l'autre.
 */
export const VF03 = {
  listeEnExamenId: texte(vf03.listeEnExamenId, "vf03.listeEnExamenId"),
  contratId: texte(vf03.contratId, "vf03.contratId"),
  fournisseur: texte(vf03.fournisseur, "vf03.fournisseur"),
  numeroContrat: texte(vf03.numeroContrat, "vf03.numeroContrat"),
  ligneSuspecte: vf03.ligneSuspecte,
  codeSuspect: texte(vf03.codeSuspect, "vf03.codeSuspect"),
  variationSuspecte: texte(vf03.variationSuspecte, "vf03.variationSuspecte"),
  joursAvantVigueur: vf03.joursAvantVigueur,
  fichierRejete: { nom: texte(vf03.fichierRejete.nom, "vf03.fichierRejete.nom"),
    contenu: texte(vf03.fichierRejete.contenu, "vf03.fichierRejete.contenu") },
  onglets: textes(vf03.onglets, "vf03.onglets"),
  libelles: textes(vf03.libelles, "vf03.libelles"),
  titres: textes(vf03.titres, "vf03.titres"),
  textes: textes(vf03.textes, "vf03.textes"),
};
exiger([VF03.listeEnExamenId, VF03.contratId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf03 : identifiants en UUID");
exiger(Number.isInteger(VF03.ligneSuspecte) && VF03.ligneSuspecte >= 2, "vf03.ligneSuspecte : numéro de ligne du fichier (≥ 2)");
exiger(Number.isInteger(VF03.joursAvantVigueur) && VF03.joursAvantVigueur >= 0 && VF03.joursAvantVigueur <= 366,
  "vf03.joursAvantVigueur : entre 0 et 366 jours (borne du serveur)");
exiger(VF03.fichierRejete.contenu.startsWith("code_produit;prix\n"), "vf03.fichierRejete : en-tête du gabarit CSV");
exiger(Object.keys(VF03.onglets).length === 3, "vf03.onglets : les trois onglets de l'écran");
exiger([VF03.titres.accepterLigne, VF03.titres.rejeterLigne, VF03.titres.prixConvenu].every((titre) => titre.includes("{}")),
  "vf03.titres : les titres de ligne et de contrat les nomment par {}");

interface ProfilVf03b {
  readonly role: { readonly gabaritCode: string; readonly nom: string; readonly permissions: readonly string[] };
  readonly gabaritSujet: string;
  readonly nomAffiche: string;
}

function profilVf03b(profil: ProfilVf03b, champ: string): ProfilVf03b {
  valeursAuGabarit(profil.gabaritSujet);
  valeursAuGabarit(profil.role.gabaritCode);
  exiger(/^[a-z0-9][a-z0-9#-]{1,39}$/.test(profil.role.gabaritCode), `${champ}.role.gabaritCode conforme au code de rôle`);
  exiger(profil.role.permissions.length > 0 && profil.role.permissions.every((p) => p.startsWith("tarification.")),
    `${champ}.role.permissions : permissions de la tarification`);
  return { role: { gabaritCode: profil.role.gabaritCode, nom: texte(profil.role.nom, `${champ}.role.nom`),
    permissions: profil.role.permissions }, gabaritSujet: profil.gabaritSujet, nomAffiche: texte(profil.nomAffiche, `${champ}.nomAffiche`) };
}

/** VF-03b — périmètre de la tarification : le fournisseur rattaché, le chef de site d'un prestataire (ADR 0139). */
export const VF03B = {
  tenant: texte(vf03b.tenant, "vf03b.tenant"),
  fournisseurId: texte(vf03b.fournisseurId, "vf03b.fournisseurId"),
  campId: texte(vf03b.campId, "vf03b.campId"),
  numeroContrat: texte(vf03b.numeroContrat, "vf03b.numeroContrat"),
  joursAvantVigueur: vf03b.joursAvantVigueur,
  fichierRejete: { nom: texte(vf03b.fichierRejete.nom, "vf03b.fichierRejete.nom"),
    contenu: texte(vf03b.fichierRejete.contenu, "vf03b.fichierRejete.contenu") },
  fournisseur: profilVf03b(vf03b.fournisseur, "vf03b.fournisseur"),
  chefDeSite: { ...profilVf03b(vf03b.chefDeSite, "vf03b.chefDeSite"),
    prestataire: { gabaritCode: vf03b.chefDeSite.prestataire.gabaritCode, nom: texte(vf03b.chefDeSite.prestataire.nom, "vf03b.prestataire.nom") },
    debutAffectation: texte(vf03b.chefDeSite.debutAffectation, "vf03b.chefDeSite.debutAffectation") },
  onglets: textes(vf03b.onglets, "vf03b.onglets"),
  libelles: textes(vf03b.libelles, "vf03b.libelles"),
  textes: textes(vf03b.textes, "vf03b.textes"),
} as const;

exiger([VF03B.tenant, VF03B.fournisseurId, VF03B.campId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf03b : identifiants en UUID");
exiger(Number.isInteger(VF03B.joursAvantVigueur) && VF03B.joursAvantVigueur >= 0 && VF03B.joursAvantVigueur <= 366,
  "vf03b.joursAvantVigueur : entre 0 et 366 jours (borne du serveur)");
exiger(VF03B.fichierRejete.contenu.startsWith("code_produit;prix\n"), "vf03b.fichierRejete : en-tête du gabarit CSV");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(VF03B.chefDeSite.debutAffectation), "vf03b.chefDeSite.debutAffectation au format AAAA-MM-JJ");
valeursAuGabarit(VF03B.chefDeSite.prestataire.gabaritCode);

/** Titre ou libellé du jeu VF-03, où « {} » est remplacé par le numéro de ligne ou de contrat. */
export function titreVf03(gabarit: string, valeur: string | number): string {
  return gabarit.replace("{}", String(valeur));
}

/** Date d'entrée en vigueur au format ISO, `jours` après aujourd'hui (la borne du serveur est relative au jour du tir). */
export function dateDansJours(jours: number): string {
  const date = new Date();
  date.setDate(date.getDate() + jours);
  return date.toISOString().slice(0, 10);
}

/**
 * VF-04 — bottin de recettes du jeu de démonstration : « Poulet à la crème » (v1 remplacée, v2 active), « Pouding aux biscuits »
 * (v1 active, v2 en brouillon) et « Crêpes » (brouillon seul). Aucun tir n'écrit : le doublon est refusé, l'activation n'est pas
 * confirmée et le brouillon refusé n'est pas enregistré ; le jeu de démonstration reste intact d'un tir à l'autre.
 */
export const VF04 = {
  pouletId: texte(vf04.pouletId, "vf04.pouletId"),
  poudingId: texte(vf04.poudingId, "vf04.poudingId"),
  crepesId: texte(vf04.crepesId, "vf04.crepesId"),
  poulet: texte(vf04.poulet, "vf04.poulet"),
  pouding: texte(vf04.pouding, "vf04.pouding"),
  crepes: texte(vf04.crepes, "vf04.crepes"),
  typePlat: texte(vf04.typePlat, "vf04.typePlat"),
  allergeneExclu: texte(vf04.allergeneExclu, "vf04.allergeneExclu"),
  portions: vf04.portions,
  portionsDoublon: texte(vf04.portionsDoublon, "vf04.portionsDoublon"),
  versionRemplacee: vf04.versionRemplacee,
  versionBrouillonPouding: vf04.versionBrouillonPouding,
  quantitesA148: textes(vf04.quantitesA148, "vf04.quantitesA148"),
  allergenes: textes(vf04.allergenes, "vf04.allergenes"),
  libelles: textes(vf04.libelles, "vf04.libelles"),
  titres: textes(vf04.titres, "vf04.titres"),
  textes: textes(vf04.textes, "vf04.textes"),
};
exiger([VF04.pouletId, VF04.poudingId, VF04.crepesId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf04 : identifiants en UUID");
exiger(Number.isInteger(VF04.portions) && VF04.portions >= 1 && VF04.portions <= 100_000,
  "vf04.portions : nombre entier de portions à produire de 1 à 100 000 (borne du serveur)");
exiger([VF04.versionRemplacee, VF04.versionBrouillonPouding].every((numero) => Number.isInteger(numero) && numero >= 1),
  "vf04 : numéros de version entiers positifs");
exiger(VF04.titres.activation.includes("{}"), "vf04.titres.activation : le titre nomme la version par {}");
exiger(Object.values(VF04.allergenes).every((allergene) => allergene.includes(" : ")),
  "vf04.allergenes : présence et allergène écrits (« Contient : Lait »)");

/**
 * VF-04b — photographies de recette (EF-07) : chaque tir crée sa recette par l'API, puis ajoute, renomme et retire ses
 * photographies par l'interface. L'image déposée est fictive.
 */
export const VF04B = {
  gabaritRecette: texte(vf04b.gabaritRecette, "vf04b.gabaritRecette"),
  portionsBase: vf04b.portionsBase,
  image: textes(vf04b.image, "vf04b.image"),
  fichierRefuse: textes(vf04b.fichierRefuse, "vf04b.fichierRefuse"),
  texteRemplacement: texte(vf04b.texteRemplacement, "vf04b.texteRemplacement"),
  texteModifie: texte(vf04b.texteModifie, "vf04b.texteModifie"),
  secondeTexte: texte(vf04b.secondeTexte, "vf04b.secondeTexte"),
  libelles: textes(vf04b.libelles, "vf04b.libelles"),
  impression: {
    sectionsGardees: vf04b.impression.sectionsGardees.map((section, rang) => texte(section, `vf04b.impression.sectionsGardees[${String(rang)}]`)),
    historique: texte(vf04b.impression.historique, "vf04b.impression.historique"),
  },
  textes: textes(vf04b.textes, "vf04b.textes"),
};
exiger(VF04B.impression.sectionsGardees.length >= 4, "vf04b.impression.sectionsGardees : ingrédients, préparation, allergènes et service (CA-11)");
exiger(Number.isInteger(VF04B.portionsBase) && VF04B.portionsBase >= 1, "vf04b.portionsBase : nombre entier de portions positif");
exiger([VF04B.image.typeMedia, VF04B.fichierRefuse.typeMedia].every((type) => ["image/jpeg", "image/png"].includes(type)),
  "vf04b : types déclarés admis par le sélecteur (JPEG ou PNG) ; le refus vient des octets");
exiger([VF04B.texteRemplacement, VF04B.texteModifie, VF04B.secondeTexte].every((texteRemplacement) =>
  texteRemplacement.trim().length >= 1 && texteRemplacement.length <= 250), "vf04b : textes de remplacement de 1 à 250 caractères");

/** VF-05 — gabarit de démonstration « Sauté de protéines » : la protéine se remplace par le tofu ou la dinde (EF-02). */
export const VF05 = {
  sauteId: texte(vf05.sauteId, "vf05.sauteId"),
  saute: texte(vf05.saute, "vf05.saute"),
  pouletId: texte(vf05.pouletId, "vf05.pouletId"),
  tofuId: texte(vf05.tofuId, "vf05.tofuId"),
  dindeId: texte(vf05.dindeId, "vf05.dindeId"),
  categorie: texte(vf05.categorie, "vf05.categorie"),
  options: vf05.options.map((option, rang) => texte(option, `vf05.options[${String(rang)}]`)),
  libelles: textes(vf05.libelles, "vf05.libelles"),
  textes: textes(vf05.textes, "vf05.textes"),
};
exiger([VF05.sauteId, VF05.pouletId, VF05.tofuId, VF05.dindeId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf05 : identifiants en UUID");
exiger(VF05.options.length >= 2 && (VF05.options[0] ?? "").endsWith("(prévue)"),
  "vf05.options : la denrée prévue d'abord, suivie d'au moins un substitut");

/** VF-05b — valeur nutritive par portion du gabarit de démonstration, selon la composante choisie (EF-30, EF-02). */
export const VF05B = {
  libelles: textes(vf05b.libelles, "vf05b.libelles"),
  textes: textes(vf05b.textes, "vf05b.textes"),
};
exiger(/^\d[\d\s,]* kcal$/.test(VF05B.textes.energiePoulet) && /^\d[\d\s,]* kcal$/.test(VF05B.textes.energieTofu),
  "vf05b.textes.energie* : valeur arrondie suivie de son unité");

/** VF-06 — coût de revient au camp de démonstration, à la date des prix figée (EF-08, EF-10, EF-12). */
export const VF06 = {
  chemin: texte(vf06.chemin, "vf06.chemin"),
  site: texte(vf06.site, "vf06.site"),
  siteSansContrat: texte(vf06.siteSansContrat, "vf06.siteSansContrat"),
  date: texte(vf06.date, "vf06.date"),
  saute: texte(vf06.saute, "vf06.saute"),
  creme: texte(vf06.creme, "vf06.creme"),
  farineId: texte(vf06.farineId, "vf06.farineId"),
  libelles: textes(vf06.libelles, "vf06.libelles"),
  textes: textes(vf06.textes, "vf06.textes"),
};
exiger(/^\d{4}-\d{2}-\d{2}$/.test(VF06.date), "vf06.date au format AAAA-MM-JJ");
exiger(/^[0-9a-f-]{36}$/.test(VF06.farineId), "vf06.farineId en UUID");

/** VF-88 — coût au bottin et sur la fiche du gabarit de démonstration, au site choisi (EF-02, EF-05, EF-08). */
export const VF88 = {
  bottin: texte(vf88.bottin, "vf88.bottin"),
  libelles: textes(vf88.libelles, "vf88.libelles"),
  textes: textes(vf88.textes, "vf88.textes"),
};
exiger(/^[1-9]\d*$/.test(VF88.textes.portions) && VF88.textes.lot.includes(VF88.textes.portions),
  "vf88.textes.portions : entier positif, repris dans le libellé du lot");

/**
 * VF-89 — coûts des menus (EF-11) : coûts par plat dans la grille du cycle d'hiver du camp, stratégie du coût par convive sur l'écran
 * des règles. Rien n'est écrit : la variante servie et le coût pondéré sont vérifiés par les scénarios API d'EF-11.
 */
export const VF89 = {
  libelles: textes(vf89.libelles, "vf89.libelles"),
  textes: textes(vf89.textes, "vf89.textes"),
};

/**
 * VF-90 — versions, retours par cellule et portée des règles (EF-18, EF-20, EF-27) : lignée du cycle d'hiver 2028 (version 1
 * remplacée, version 2 en brouillon, menu/demo-007), commande « Créer une nouvelle version » du cycle
 * d'été approuvé, éditeur des commentaires par repas du retour du cycle de printemps, portée dans la modale d'ajout d'une règle. Rien
 * n'est écrit : la création, le retour et les règles figées sont vérifiés par les scénarios API d'EF-27 et d'EF-20.
 */
export const VF90 = {
  cycleRemplaceId: vf90.cycleRemplaceId,
  cycleNouvelleVersionId: vf90.cycleNouvelleVersionId,
  libelles: textes(vf90.libelles, "vf90.libelles"),
  textes: textes(vf90.textes, "vf90.textes"),
};
exiger([VF90.cycleRemplaceId, VF90.cycleNouvelleVersionId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf90 : identifiants des cycles en UUID");

/** Titre du jeu VF-04, où « {} » est remplacé par le numéro de version. */
export function titreVf04(gabarit: string, numero: number): string {
  return gabarit.replace("{}", String(numero));
}

const JOUR_ISO = /^\d{4}-\d{2}-\d{2}$/;

/**
 * VF-32 — historique des licences du tenant de démonstration (locataire/releves-licences.sql : sept relevés fictifs). La période
 * vide précède toute donnée ; la période inversée est refusée par le serveur sur le champ « Du ».
 */
export const VF32 = {
  chemin: texte(vf32.chemin, "vf32.chemin"),
  titre: texte(vf32.titre, "vf32.titre"),
  periodeVide: { du: texte(vf32.periodeVide.du, "vf32.periodeVide.du"), au: texte(vf32.periodeVide.au, "vf32.periodeVide.au") },
  periodeInversee: { du: texte(vf32.periodeInversee.du, "vf32.periodeInversee.du"), au: texte(vf32.periodeInversee.au, "vf32.periodeInversee.au") },
  attendus: textes(vf32.attendus, "vf32.attendus"),
};
exiger([VF32.periodeVide.du, VF32.periodeVide.au, VF32.periodeInversee.du, VF32.periodeInversee.au].every((jour) => JOUR_ISO.test(jour)),
  "vf32 : jours au format AAAA-MM-JJ");
exiger(VF32.periodeVide.du <= VF32.periodeVide.au, "vf32.periodeVide : du ≤ au");
exiger(VF32.periodeInversee.du > VF32.periodeInversee.au, "vf32.periodeInversee : du > au");

/**
 * VF-08 — menus du cycle d'hiver du camp (menu/demo-002-menus.sql) : la grille, les contrôles, le coût prévisionnel et les
 * modales s'ouvrent sans rien enregistrer ; le jeu de démonstration reste intact d'un tir à l'autre.
 */
export const VF08 = textes(vf08, "vf08");
exiger([VF08.cycleId, VF08.cycleEnValidationId, VF08.cycleApprouveId, VF08.cycleRetourneId].every((id) => /^[0-9a-f-]{36}$/.test(id)),
  "vf08 : identifiants des cycles en UUID");
exiger(VF08.titreRetour.includes(VF08.cycleEnValidation), "vf08.titreRetour nomme le cycle en validation");
exiger(VF08.reglesChemin.startsWith("/planification/"), "vf08.reglesChemin : écran de la planification");
exiger(VF08.titreChoix.endsWith(VF08.composer.slice(VF08.composer.indexOf(":") + 2)), "vf08 : la modale de choix nomme le repas composé");
exiger(VF08.titreHistorique.endsWith(VF08.cycle), "vf08.titreHistorique nomme le cycle");
exiger(VF08.titreFamilles === VF08.classerMets && VF08.classerMets.endsWith(VF08.metsDuChoix), "vf08 : familles du mets servi au dîner du jour 1");

/**
 * VF-17 — popularité relative du camp de démonstration (prevision/demo, menu/demo) : quatre semaines de dîners et de soupers où le
 * sauté de protéines et le pouding aux biscuits sont offerts ensemble. Rien n'est enregistré : le jeu reste intact d'un tir à l'autre.
 */
export const VF17 = textes(vf17, "vf17");
exiger(VF17.chemin.startsWith("/planification/"), "vf17.chemin : écran de la planification");
exiger(/^[0-9a-f-]{36}$/.test(VF17.cycleId), "vf17.cycleId doit être un UUID");
exiger(VF17.titreCarte.endsWith(VF17.repas), "vf17.titreCarte nomme le repas choisi");
exiger(VF17.titreChoix.endsWith(VF17.composer.slice(VF17.composer.indexOf(":") + 2)), "vf17 : la modale de choix nomme le repas composé");

/**
 * VF-19 — recommandations expliquées du cycle d'hiver du camp de démonstration (menu/demo) : propositions affichées, modale de
 * refus contrôlée sans être envoyée, réemploi des surplus lu dans le registre. Rien n'est décidé : le jeu reste intact d'un tir à
 * l'autre (accepter modifierait le cycle de démonstration).
 */
const { cycleIngredients: vf19Cycle, ...vf19Textes } = vf19;

/**
 * VF-19 — recommandations. Les propositions « ingrédients communs » se lisent sur un cycle propre à la spec (`cycleIngredients`,
 * retrouvé par son nom ou créé par l'API) : le poulet à la crème au dîner du jour 1, le sauté de protéines au dîner du jour 2. Le
 * remplacement du poulet par le sauté retire la farine, que seul le poulet emploie : une proposition existe quel que soit l'état du
 * cycle d'hiver de démonstration, que d'autres specs et la date du jour font varier (VF-57).
 */
export const VF19 = { ...textes(vf19Textes, "vf19"), cycleIngredients: { ...vf19Cycle,
  nom: texte(vf19Cycle.nom, "vf19.cycleIngredients.nom") } };
exiger(DATE.test(VF19.cycleIngredients.debut), "vf19.cycleIngredients.debut : date AAAA-MM-JJ");
exiger(VF19.cycleIngredients.repas.every((repas) => repas.jour >= 1 && repas.jour <= VF19.cycleIngredients.dureeJours),
  "vf19.cycleIngredients.repas : jours du cycle");
exiger(VF19.chemin === VF17.chemin, "vf19.chemin : l'écran des recommandations de vf17");
exiger(VF19.cycleId === VF17.cycleId, "vf19.cycleId : le cycle d'hiver de vf17");
exiger(["ingredients-communs", "mets-apprecies", "reemploi-surplus"].includes(VF19.strategie), "vf19.strategie : stratégie du registre");
exiger(VF19.strategieReemploi === "reemploi-surplus", "vf19.strategieReemploi : stratégie du réemploi des surplus");
exiger(VF19.cheminSurplus === VF13.cheminSurplus, "vf19.cheminSurplus : le registre des surplus de vf13");
exiger(VF19.accepter.endsWith(": ") && VF19.refuser.endsWith(": "), "vf19 : « Accepter » et « Refuser » précèdent le nom de la proposition");
exiger(VF19.reemploi.startsWith("^"), "vf19.reemploi : expression ancrée au début de la cellule");

/**
 * VF-20 — simulation de scénarios sur le cycle d'hiver du camp de démonstration (menu/demo-005 : deux scénarios enregistrés sur la
 * semaine du 14 décembre 2026). Rien n'est enregistré ni appliqué : le jeu reste intact d'un tir à l'autre.
 */
export const VF20 = textes(vf20, "vf20");
exiger(VF20.chemin === VF19.chemin, "vf20.chemin : l'écran des recommandations de vf19");
exiger(VF20.cycleId === VF19.cycleId, "vf20.cycleId : le cycle d'hiver de vf19");
exiger(VF20.champCycle !== VF19.champCycle, "vf20.champCycle : distinct du champ des propositions (deux formulaires sur la page)");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(VF20.premierJour), "vf20.premierJour : date AAAA-MM-JJ");
exiger(VF20.scenarioPresences !== VF20.scenarioRemplacement, "vf20 : deux scénarios distincts à comparer");
exiger([VF20.comparer, VF20.relire, VF20.appliquer].every((gabarit) => gabarit.includes("{}")), "vf20 : le scénario est nommé par {}");

/**
 * VF-18 — quantités recommandées par mets (EF-25, EF-64) sur le jeu de démonstration : présences réelles et paramètres de
 * `prevision demo-002`, portions servies de `production demo-003`, souper du jour 1 du cycle d'été approuvé (`menu demo-003`,
 * premier jour servi le 7 juin 2027). Rien n'est enregistré.
 */
export const VF18 = textes(vf18, "vf18");
exiger(VF18.chemin === VF16.chemin, "vf18.chemin : l'écran des prévisions (fiche 11)");
exiger(VF18.journee.startsWith("/site/journee?siteId="), "vf18.journee : « Ma journée » d'un site (fiche 02)");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(VF18.jourMenuApprouve), "vf18.jourMenuApprouve : jour ISO servi par le cycle approuvé (menu demo-003)");
exiger(VF18.journee.includes(`jour=${VF18.jourMenuApprouve}`), "vf18.journee : « Ma journée » du jour servi par le cycle approuvé");
exiger(VF18.titreQuantites.endsWith(VF18.quantitesDuSouper.slice(VF18.quantitesDuSouper.indexOf(":") + 2)),
  "vf18 : la section des quantités nomme le repas choisi");
exiger(VF18.tableauQuantites.endsWith(VF18.quantitesDuSouper.slice(VF18.quantitesDuSouper.indexOf(":") + 2)),
  "vf18 : le tableau des quantités nomme le repas choisi");

/**
 * VF-11 — inventaire du camp de démonstration (inventaire/demo-*.sql) : entrées, une prise hebdomadaire terminée, motifs et
 * périodicités du tenant. Rien n'est enregistré : les écritures sont refusées par le serveur (saisie invalide) ou simulées, et la
 * prise en cours est servie par une route simulée ; le jeu de démonstration reste intact d'un tir à l'autre.
 */
export const VF11 = {
  chemin: texte(vf11.chemin, "vf11.chemin"),
  cheminPrises: texte(vf11.cheminPrises, "vf11.cheminPrises"),
  site: texte(vf11.site, "vf11.site"),
  denree: texte(vf11.denree, "vf11.denree"),
  motif: texte(vf11.motif, "vf11.motif"),
  periodicite: texte(vf11.periodicite, "vf11.periodicite"),
  periodeInversee: textes(vf11.periodeInversee, "vf11.periodeInversee"),
  libelles: textes(vf11.libelles, "vf11.libelles"),
  textes: textes(vf11.textes, "vf11.textes"),
};
exiger(VF11.chemin.startsWith("/site/") && VF11.cheminPrises.startsWith("/site/"), "vf11 : écrans du groupe « Site au quotidien »");
exiger(VF11.site.startsWith("DEMO-"), "vf11.site : site de démonstration, jamais un nom de client");
exiger([VF11.periodeInversee.du, VF11.periodeInversee.au].every((jour) => /^\d{4}-\d{2}-\d{2}$/.test(jour)), "vf11.periodeInversee : AAAA-MM-JJ");
exiger(VF11.periodeInversee.du > VF11.periodeInversee.au, "vf11.periodeInversee : du > au");
exiger([VF11.libelles.plus, VF11.libelles.enregistrerCompte, VF11.libelles.confirmerCompte].every((libelle) => libelle.endsWith(VF11.denree)),
  "vf11 : les commandes de la carte nomment la denrée comptée");

/**
 * VF-12 — lots et péremption, registre de congélation (EF-34, EF-44) du camp de démonstration (inventaire/demo.sql : lot de farine
 * proche de sa péremption, surplus de poulet à la crème congelé). Rien n'est enregistré : les saisies envoyées sont refusées par le
 * serveur (péremption absente, retrait au-delà du reste) ; la date limite calculée s'affiche sans enregistrer.
 */
export const VF12 = {
  chemin: texte(vf12.chemin, "vf12.chemin"),
  cheminCongelation: texte(vf12.cheminCongelation, "vf12.cheminCongelation"),
  site: texte(vf12.site, "vf12.site"),
  lotDemo: texte(vf12.lotDemo, "vf12.lotDemo"),
  surplusCongele: texte(vf12.surplusCongele, "vf12.surplusCongele"),
  duree: texte(vf12.duree, "vf12.duree"),
  quantiteExcessive: texte(vf12.quantiteExcessive, "vf12.quantiteExcessive"),
  libelles: textes(vf12.libelles, "vf12.libelles"),
  textes: textes(vf12.textes, "vf12.textes"),
};
exiger(VF12.chemin.startsWith("/site/") && VF12.cheminCongelation.startsWith("/site/registres?registre=congelation&siteId="),
  "vf12 : écrans du groupe « Site au quotidien », registre de congélation d'un site");
exiger(VF12.site.startsWith("DEMO-"), "vf12.site : site de démonstration, jamais un nom de client");
exiger(/^\d+$/.test(VF12.quantiteExcessive), "vf12.quantiteExcessive doit être un entier");
exiger([VF12.libelles.sortir, VF12.libelles.titreRetrait].every((libelle) => libelle.endsWith(VF12.surplusCongele)),
  "vf12 : la commande et la modale de retrait nomment le surplus congelé");

/**
 * VF-23 — transactions intersites du jeu de démonstration (finance/demo.sql) : un transfert de denrées reçu par la cafétéria et une
 * production centralisée à approuver, envoyés par une autre personne que la session E2E. Rien n'est enregistré : l'envoi incomplet
 * et le refus sans motif sont refusés par le serveur, et le seuil n'est pas remplacé.
 */
export const VF23 = {
  chemin: texte(vf23.chemin, "vf23.chemin"),
  siteEmetteur: texte(vf23.siteEmetteur, "vf23.siteEmetteur"),
  siteBeneficiaire: texte(vf23.siteBeneficiaire, "vf23.siteBeneficiaire"),
  transfertRecu: texte(vf23.transfertRecu, "vf23.transfertRecu"),
  transfertAApprouver: texte(vf23.transfertAApprouver, "vf23.transfertAApprouver"),
  denree: texte(vf23.denree, "vf23.denree"),
  rechercheDenree: texte(vf23.rechercheDenree, "vf23.rechercheDenree"),
  libelles: textes(vf23.libelles, "vf23.libelles"),
  textes: textes(vf23.textes, "vf23.textes"),
};
exiger(VF23.chemin.startsWith("/site/"), "vf23 : écran du groupe « Site au quotidien »");
exiger([VF23.siteEmetteur, VF23.siteBeneficiaire].every((site) => site.startsWith("DEMO-")) && VF23.siteEmetteur !== VF23.siteBeneficiaire,
  "vf23 : deux sites de démonstration distincts, jamais un nom de client");
exiger([VF23.transfertRecu, VF23.transfertAApprouver].every((numero) => /^T-\d{4}-\d{4}$/.test(numero)), "vf23 : numéros T-AAAA-NNNN");
exiger(VF23.denree.startsWith(VF23.rechercheDenree) && VF23.rechercheDenree.length >= 2, "vf23.rechercheDenree : début du nom, 2 caractères au moins");
exiger(VF23.libelles.decider.endsWith(VF23.transfertAApprouver) && VF23.libelles.titreDecision.endsWith(VF23.transfertAApprouver),
  "vf23 : la décision nomme le transfert à approuver");

/**
 * VF-58 — lots dans les transferts et annulation en transit (EF-54) : le lot de farine F-2611 du camp de démonstration
 * (inventaire/demo.sql). L'envoi incomplet est refusé par le serveur sans rien sortir ; l'envoi de 0,001 kg est aussitôt annulé, ce
 * qui rend la quantité et le lot au camp : seul un transfert annulé s'ajoute au jeu de démonstration.
 */
export const VF58 = {
  chemin: texte(vf58.chemin, "vf58.chemin"),
  siteEmetteur: texte(vf58.siteEmetteur, "vf58.siteEmetteur"),
  siteBeneficiaire: texte(vf58.siteBeneficiaire, "vf58.siteBeneficiaire"),
  denree: texte(vf58.denree, "vf58.denree"),
  rechercheDenree: texte(vf58.rechercheDenree, "vf58.rechercheDenree"),
  lot: texte(vf58.lot, "vf58.lot"),
  typeCharge: texte(vf58.typeCharge, "vf58.typeCharge"),
  quantiteEnvoyee: texte(vf58.quantiteEnvoyee, "vf58.quantiteEnvoyee"),
  quantiteExcedentaire: texte(vf58.quantiteExcedentaire, "vf58.quantiteExcedentaire"),
  motif: texte(vf58.motif, "vf58.motif"),
  libelles: textes(vf58.libelles, "vf58.libelles"),
  textes: textes(vf58.textes, "vf58.textes"),
};
exiger(VF58.chemin === VF23.chemin, "vf58 : même écran que VF-23");
exiger([VF58.siteEmetteur, VF58.siteBeneficiaire].every((site) => site.startsWith("DEMO-")) && VF58.siteEmetteur !== VF58.siteBeneficiaire,
  "vf58 : deux sites de démonstration distincts, jamais un nom de client");
exiger(VF58.denree.startsWith(VF58.rechercheDenree) && VF58.rechercheDenree.length >= 2, "vf58.rechercheDenree : début du nom, 2 caractères au moins");
exiger(VF58.libelles.quantiteLot.endsWith(VF58.lot) && VF58.libelles.lots.endsWith(VF58.denree), "vf58 : libellés du lot et de la denrée");

/**
 * VF-21 — contrôle des prix facturés du jeu de démonstration (finance/demo.sql) : la facture F-2026-0001 de la commande C-2026-0003,
 * datée dans la semaine 2026-W49, porte une ligne en écart déjà couverte par la demande de crédit émise CR-2026-0001. Rien n'est
 * enregistré : la commande inconnue et le refus sans motif sont refusés par le serveur, et les paramètres ne sont pas remplacés.
 */
export const VF21 = {
  chemin: texte(vf21.chemin, "vf21.chemin"),
  semaine: texte(vf21.semaine, "vf21.semaine"),
  facture: texte(vf21.facture, "vf21.facture"),
  commande: texte(vf21.commande, "vf21.commande"),
  commandeInconnue: texte(vf21.commandeInconnue, "vf21.commandeInconnue"),
  demande: texte(vf21.demande, "vf21.demande"),
  article: texte(vf21.article, "vf21.article"),
  libelles: textes(vf21.libelles, "vf21.libelles"),
  textes: textes(vf21.textes, "vf21.textes"),
};
exiger(VF21.chemin.startsWith("/finances/prix-factures?semaine=") && VF21.chemin.endsWith(VF21.semaine),
  "vf21 : écran du groupe « Finances », ouvert sur la semaine de démonstration");
exiger(/^\d{4}-W\d{2}$/.test(VF21.semaine), "vf21.semaine : semaine ISO AAAA-Www");
exiger(/^F-\d{4}-\d{4}$/.test(VF21.facture), "vf21.facture : numéro F-AAAA-NNNN fictif");
exiger([VF21.commande, VF21.commandeInconnue].every((numero) => /^C-\d{4}-\d{4}$/.test(numero)) && VF21.commande !== VF21.commandeInconnue,
  "vf21 : numéros de commande C-AAAA-NNNN distincts");
exiger(/^CR-\d{4}-\d{4}$/.test(VF21.demande), "vf21.demande : numéro CR-AAAA-NNNN");
exiger(VF21.libelles.ouvrirDemande.endsWith(VF21.demande) && VF21.libelles.titreDemande.endsWith(VF21.demande),
  "vf21 : l'ouverture et la modale nomment la demande");

/**
 * VF-22 — budgets du jeu de démonstration (finance/demo.sql) : le camp de démonstration a un budget 2026 approuvé ; la facture
 * F-2026-0001 reste en partie à payer. Rien n'est enregistré : le débours sans montant est refusé par le serveur, et les seuils ne
 * sont pas remplacés.
 */
export const VF22 = {
  chemin: texte(vf22.chemin, "vf22.chemin"),
  cheminPrevisionnel: texte(vf22.cheminPrevisionnel, "vf22.cheminPrevisionnel"),
  exercice: texte(vf22.exercice, "vf22.exercice"),
  site: texte(vf22.site, "vf22.site"),
  facture: texte(vf22.facture, "vf22.facture"),
  libelles: textes(vf22.libelles, "vf22.libelles"),
  textes: textes(vf22.textes, "vf22.textes"),
};
exiger(VF22.chemin === `/finances/budgets?exercice=${VF22.exercice}`, "vf22 : écran du groupe « Finances », ouvert sur l'exercice de démonstration");
exiger(/^\d{4}$/.test(VF22.exercice), "vf22.exercice : année AAAA");
exiger(VF22.cheminPrevisionnel.startsWith(`${VF22.chemin}&site=`),
  "vf22.cheminPrevisionnel : l'exercice restreint au camp de démonstration (le prévisionnel « tous les sites » est borné à 20 sites)");
exiger(/^F-\d{4}-\d{4}$/.test(VF22.facture), "vf22.facture : numéro F-AAAA-NNNN fictif");
exiger(VF22.libelles.ouvrirBudget.endsWith(`${VF22.site} ${VF22.exercice}`) && VF22.libelles.titreBudget.endsWith(`${VF22.site} ${VF22.exercice}`),
  "vf22 : l'ouverture et la modale nomment le budget du site de démonstration");
exiger(VF22.libelles.debourser.endsWith(VF22.facture) && VF22.libelles.titreDebours.endsWith(VF22.facture), "vf22 : le débours nomme la facture");

/**
 * VF-15 — tablette hors ligne sur le camp de démonstration (paramètre de 48 h, synchronisation/demo.sql). Rien n'est enregistré :
 * la réception attendue est ajoutée aux données téléchargées et le serveur de synchronisation répond « conflit » par des routes
 * simulées ; la saisie est abandonnée au profit de la donnée du serveur.
 */
export const VF15 = {
  chemin: texte(vf15.chemin, "vf15.chemin"),
  site: texte(vf15.site, "vf15.site"),
  routePaquet: texte(vf15.routePaquet, "vf15.routePaquet"),
  routeLots: texte(vf15.routeLots, "vf15.routeLots"),
  reception: vf15.reception,
  conflit: { auteur: texte(vf15.conflit.auteur, "vf15.conflit.auteur"), modifieLe: texte(vf15.conflit.modifieLe, "vf15.conflit.modifieLe") },
  quantiteLivree: texte(vf15.quantiteLivree, "vf15.quantiteLivree"),
  libelles: textes(vf15.libelles, "vf15.libelles"),
  textes: textes(vf15.textes, "vf15.textes"),
};
exiger(VF15.chemin === "/site/synchronisation", "vf15 : écran du groupe « Site au quotidien »");
exiger(!VF15.site.includes("—") && VF15.site.includes("démonstration"), "vf15.site : nom d'un site de démonstration, jamais un client");
exiger([VF15.reception.commandeId, ...VF15.reception.articles.map((article) => article.denreeId)].every((id) => /^[0-9a-f-]{36}$/.test(id)),
  "vf15.reception : identifiants en UUID");
exiger(VF15.reception.articles.length === 1, "vf15.reception : un seul article (la carte de conflit le nomme)");
exiger(VF15.libelles.carteConflit === `${VF15.reception.numero} — ${VF15.reception.articles[0]?.denreeNom ?? ""}`,
  "vf15.libelles.carteConflit : numéro de la réception et denrée");
exiger(/^\d+$/.test(VF15.quantiteLivree), "vf15.quantiteLivree : entier");

/**
 * VF-09 — commandes du jeu de démonstration (approvisionnement/demo.sql) : un brouillon, une commande à valider et une commande
 * envoyée du camp de démonstration. Rien n'est enregistré : les saisies refusées ne changent aucun état.
 */
export const VF09 = textes(vf09, "vf09");
exiger([VF09.brouillonId, VF09.aValiderId, VF09.envoyeeId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf09 : identifiants des commandes en UUID");
exiger([VF09.brouillon, VF09.aValider, VF09.envoyee].every((numero) => /^C-\d{4}-\d{4}$/.test(numero)), "vf09 : numéros C-AAAA-NNNN");
exiger(VF09.titreRetour.includes(VF09.aValider), "vf09.titreRetour nomme la commande à valider");
exiger(VF09.fichierBon === `${VF09.envoyee}.pdf`, "vf09.fichierBon : numéro de la commande envoyée");
exiger(VF09.titreCanal.endsWith(VF09.regler.slice(VF09.regler.lastIndexOf(" de ") + 4)), "vf09 : la modale du canal nomme le fournisseur");
exiger(VF09.listeChemin.startsWith("/approvisionnement/"), "vf09.listeChemin : écran de l'approvisionnement");

/**
 * VF-92 — cycle de vie des commandes, sur la commande envoyée de vf09 (approvisionnement/demo.sql) : statut de la liste et modales
 * de l'avenant et de l'annulation. Rien n'est enregistré : seules des saisies refusées avant l'envoi sont faites.
 */
export const VF92 = textes(vf92, "vf92");
exiger(VF92.envoyeeId === VF09.envoyeeId && VF92.envoyee === VF09.envoyee, "vf92 : la commande envoyée de vf09");
exiger(VF92.listeChemin === VF09.listeChemin && VF92.legendeListe === VF09.legendeListe, "vf92 : la liste des commandes de vf09");
exiger(VF92.titreAvenant.endsWith(VF92.envoyee) && VF92.titreAnnulation.endsWith(VF92.envoyee), "vf92 : les modales nomment la commande");

/**
 * VF-10 — réception de la commande envoyée C-2026-0003 du camp de démonstration (approvisionnement/demo.sql, demo-002-receptions),
 * laissée à réceptionner. Rien n'est enregistré : seul un bon incomplet est envoyé, et refusé.
 */
export const VF10 = textes(vf10, "vf10");
exiger([VF10.envoyeeId, VF10.brouillonId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf10 : identifiants des commandes en UUID");
exiger(VF10.envoyeeId === VF09.envoyeeId && VF10.envoyee === VF09.envoyee, "vf10 : la commande à recevoir est la commande envoyée de vf09");
exiger(VF10.brouillonId === VF09.brouillonId, "vf10.brouillonId : le brouillon de vf09, qui ne se réceptionne pas");
exiger(VF10.listeChemin.startsWith("/approvisionnement/"), "vf10.listeChemin : écran de l'approvisionnement");
exiger(Number(VF10.cibleTablette) >= 44, "vf10.cibleTablette : au moins 44 px");

/**
 * VF-29 — reprise des données : lot de démonstration (integration/demo.sql) et deux fichiers FICTIFS de denrées, l'un valide,
 * l'autre dont chaque ligne est rejetée. Les lots déposés sont seulement validés : rien n'est appliqué, le catalogue de
 * démonstration reste intact d'un tir à l'autre (l'application elle-même est couverte par les tests du serveur et du client).
 */
export const VF29 = {
  chemin: texte(vf29.chemin, "vf29.chemin"),
  lotDemonstration: textes(vf29.lotDemonstration, "vf29.lotDemonstration"),
  fichierValide: textes(vf29.fichierValide, "vf29.fichierValide"),
  fichierEnErreur: textes(vf29.fichierEnErreur, "vf29.fichierEnErreur"),
  libelles: textes(vf29.libelles, "vf29.libelles"),
  titres: textes(vf29.titres, "vf29.titres"),
  textes: textes(vf29.textes, "vf29.textes"),
};
const ENTETE_DENREES = "code;nom;categorie;unite_principale\n";
exiger(VF29.chemin === "/administration/connecteurs?onglet=reprise", "vf29.chemin : onglet de la reprise de l'écran des connecteurs");
exiger(/^L-\d{4}$/.test(VF29.lotDemonstration.numero), "vf29.lotDemonstration.numero : numéro L-NNNN");
exiger([VF29.fichierValide, VF29.fichierEnErreur].every((fichier) => fichier.contenu.startsWith(ENTETE_DENREES)
  && fichier.nom.endsWith(".csv")), "vf29 : fichiers CSV au gabarit des denrées");
exiger([VF29.fichierValide, VF29.fichierEnErreur].every((fichier) => fichier.contenu.split("\n").slice(1)
  .every((ligne) => ligne === "" || ligne.startsWith("E2E-VF29-"))), "vf29 : codes fictifs préfixés E2E-VF29-, jamais un code réel");

/**
 * VF-49 — inventaire d'ouverture : un fichier FICTIF qui vise le camp de démonstration, déjà exploité (inventaire/demo.sql) ; il est
 * rejeté à chaque tir, donc rien n'est jamais écrit au journal (l'application est couverte par les tests du serveur et le BDD 65).
 */
export const VF49 = {
  chemin: texte(vf49.chemin, "vf49.chemin"),
  fichierSiteExploite: textes(vf49.fichierSiteExploite, "vf49.fichierSiteExploite"),
  libelles: textes(vf49.libelles, "vf49.libelles"),
  textes: textes(vf49.textes, "vf49.textes"),
};
exiger(VF49.chemin === VF29.chemin, "vf49.chemin : onglet de la reprise, comme vf29");
exiger(VF49.fichierSiteExploite.contenu.startsWith("site;denree;quantite;unite;cout_unitaire;lieu;numero_lot;peremption\n")
  && VF49.fichierSiteExploite.contenu.includes("DEMO-CAMP;"), "vf49.fichierSiteExploite : gabarit de l'ouverture, camp de démonstration exploité");
exiger(Object.values(VF29.titres).slice(1).every((titre) => titre.includes("{}")), "vf29.titres : le lot est nommé par {}");

/**
 * VF-64 — date d'ouverture de l'inventaire repris : fichier FICTIF qui vise le camp de démonstration, déjà exploité ; ses lignes sont
 * rejetées à chaque tir, rien n'est écrit au journal. Les dates refusées sont fixes et le restent quel que soit le jour du tir.
 */
export const VF64 = {
  chemin: texte(vf64.chemin, "vf64.chemin"),
  fichier: textes(vf64.fichier, "vf64.fichier"),
  libelles: textes(vf64.libelles, "vf64.libelles"),
  textes: textes(vf64.textes, "vf64.textes"),
  dates: textes(vf64.dates, "vf64.dates"),
};
exiger(VF64.chemin === VF29.chemin, "vf64.chemin : onglet de la reprise, comme vf29");
exiger(VF64.fichier.contenu.includes("DEMO-CAMP;"), "vf64.fichier : camp de démonstration exploité, jamais écrit");
exiger(Object.values(VF64.dates).every((date) => /^\d{4}-\d{2}-\d{2}$/.test(date)), "vf64.dates : AAAA-MM-JJ");

/**
 * VF-27 — connecteur financier (EF-56, ENF-04) : connecteur « demonstration », correspondances, chargement en quarantaine et engagement
 * envoyé du jeu de démonstration (integration/demo.sql). Seul un essai de connexion est provoqué (il ne touche que la santé du
 * connecteur) ; aucun chargement n'est déclenché, les modales se referment sans rien enregistrer : le jeu reste intact d'un tir à l'autre.
 */
export const VF27 = {
  chemin: texte(vf27.chemin, "vf27.chemin"),
  cheminBudgets: texte(vf27.cheminBudgets, "vf27.cheminBudgets"),
  centreCouts: texte(vf27.centreCouts, "vf27.centreCouts"),
  fournisseur: texte(vf27.fournisseur, "vf27.fournisseur"),
  budgetRejete: texte(vf27.budgetRejete, "vf27.budgetRejete"),
  commande: texte(vf27.commande, "vf27.commande"),
  libelles: textes(vf27.libelles, "vf27.libelles"),
  titres: textes(vf27.titres, "vf27.titres"),
  textes: textes(vf27.textes, "vf27.textes"),
};
exiger(VF27.chemin === "/administration/connecteurs?onglet=financier", "vf27.chemin : onglet du connecteur financier de l'écran des connecteurs");
exiger(VF27.cheminBudgets.startsWith("/finances/budgets"), "vf27.cheminBudgets : écran des budgets (fraîcheur des données comptables)");
exiger([VF27.centreCouts, VF27.fournisseur, VF27.budgetRejete].every((code) => code.includes("-DEMO-")),
  "vf27 : codes comptables fictifs du jeu de démonstration (-DEMO-), jamais un code réel");
exiger(/^C-\d{4}-\d{4}$/.test(VF27.commande), "vf27.commande : numéro C-AAAA-NNNN");
exiger(VF27.titres.quarantaine.includes("{}"), "vf27.titres.quarantaine : le type de données est nommé par {}");

/**
 * VF-28 — échanges fournisseurs (EF-09, EF-37, EF-41) : connecteur de démonstration, journal et avis de livraison du jeu de
 * démonstration (integration/demo.sql). Seul un essai de connexion est provoqué (il ne fait que s'inscrire au journal) ; les modales
 * se referment sans rien enregistrer, si bien que le jeu reste intact d'un tir à l'autre.
 */
export const VF28 = {
  chemin: texte(vf28.chemin, "vf28.chemin"),
  fournisseur: texte(vf28.fournisseur, "vf28.fournisseur"),
  hote: texte(vf28.hote, "vf28.hote"),
  avis: texte(vf28.avis, "vf28.avis"),
  commande: texte(vf28.commande, "vf28.commande"),
  libelles: textes(vf28.libelles, "vf28.libelles"),
  titres: textes(vf28.titres, "vf28.titres"),
  textes: textes(vf28.textes, "vf28.textes"),
};
exiger(VF28.chemin === "/administration/connecteurs", "vf28.chemin : écran des connecteurs, onglet par défaut");
exiger(VF28.fournisseur.includes("démonstration"), "vf28.fournisseur : fournisseur fictif du jeu de démonstration");
exiger(VF28.hote.endsWith(".example"), "vf28.hote : domaine réservé .example, jamais un hôte réel");
exiger(/^ASN-DEMO-\d{4}$/.test(VF28.avis) && /^C-\d{4}-\d{4}$/.test(VF28.commande), "vf28 : avis ASN-DEMO-NNNN et commande C-AAAA-NNNN");
exiger(Object.values(VF28.titres).slice(2).every((titre) => titre.includes("{}")), "vf28.titres : le fournisseur ou l'avis est nommé par {}");

/**
 * VF-53 — avis de livraison fictif ASN-DEMO-0001 de la commande C-2026-0003 (integration/demo.sql, vf53-demo-avis-lots), proposé à
 * la réception laissée à réceptionner par VF-10. Lecture seule : rien n'est enregistré.
 */
export const VF53 = textes(vf53, "vf53");
exiger(VF53.receptionChemin === `${VF10.listeChemin}/${VF10.envoyeeId}`, "vf53.receptionChemin : la réception de la commande de vf10");
exiger(VF53.commande === VF10.envoyee && VF53.avis === VF28.avis, "vf53 : la commande de vf10 et l'avis de démonstration de vf28");
exiger(Number(VF53.cibleTablette) >= 44, "vf53.cibleTablette : au moins 44 px");

/**
 * VF-55 — lot du fournisseur et avis hors ligne : une réception attendue fictive, avec ce que l'avis annonce pour son article, est
 * ajoutée au paquet téléchargé (le jeu de démonstration n'en a aucune en cours) ; la recherche d'un numéro de lot lit le lot de
 * démonstration de vf12. Rien n'est enregistré.
 */
export const VF55 = {
  reception: vf55.reception,
  lot: texte(vf55.reception.articles[0]?.annonce.lot, "vf55.reception.articles[0].annonce.lot"),
  peremption: texte(vf55.reception.articles[0]?.annonce.peremptionLe, "vf55.reception.articles[0].annonce.peremptionLe"),
  quantite: String(vf55.reception.articles[0]?.annonce.quantite),
  lotMalForme: texte(vf55.lotMalForme, "vf55.lotMalForme"),
  numeroInconnu: texte(vf55.numeroInconnu, "vf55.numeroInconnu"),
  libelles: textes(vf55.libelles, "vf55.libelles"),
  textes: textes(vf55.textes, "vf55.textes"),
};
exiger(VF55.textes.aucunNumero.includes(VF55.numeroInconnu), "vf55.textes.aucunNumero : cite le numéro inconnu");
exiger(VF55.textes.propose.endsWith(vf55.reception.articles[0]?.annonce.numeroAvis ?? "?"), "vf55.textes.propose : cite l'avis");

/**
 * VF-91 — réception complète (EF-39, EF-41, EF-42) : la réception de la commande de vf10 est relue telle que le serveur la rend, puis
 * présentée attestée avec un reliquat attendu (deuxième livraison), ou en cours avec un article retourné ; les lieux et les substituts
 * sont simulés. Seuls des refus locaux sont provoqués (motif du solde vide, photo absente) : rien n'est enregistré.
 */
export const VF91 = {
  routeReception: texte(vf91.routeReception, "vf91.routeReception"),
  routeLieux: texte(vf91.routeLieux, "vf91.routeLieux"),
  routeSubstituts: texte(vf91.routeSubstituts, "vf91.routeSubstituts"),
  acte: textes(vf91.acte, "vf91.acte"),
  bonPrecedent: textes(vf91.bonPrecedent, "vf91.bonPrecedent"),
  bonCourant: textes(vf91.bonCourant, "vf91.bonCourant"),
  lieu: textes(vf91.lieu, "vf91.lieu"),
  substitut: { ...textes({ articleId: vf91.substitut.articleId, denreeId: vf91.substitut.denreeId, denree: vf91.substitut.denree,
    uniteId: vf91.substitut.uniteId, codeProduit: vf91.substitut.codeProduit, format: vf91.substitut.format }, "vf91.substitut"),
  facteur: vf91.substitut.facteur, prix: vf91.substitut.prix },
  recherche: texte(vf91.recherche, "vf91.recherche"),
  libelles: textes(vf91.libelles, "vf91.libelles"),
  textes: textes(vf91.textes, "vf91.textes"),
};
exiger([VF91.routeLieux, VF91.routeSubstituts].every((route) => route.startsWith(VF91.routeReception)),
  "vf91 : les lieux et les substituts sont des routes de la réception");
exiger([VF91.lieu.id, VF91.substitut.articleId, VF91.substitut.denreeId, VF91.substitut.uniteId].every((id) => /^[0-9a-f-]{36}$/.test(id)),
  "vf91 : identifiants en UUID");
exiger(VF91.acte.par.includes("E2E") && VF91.substitut.denree.includes("E2E") && VF91.lieu.nom.includes("E2E"),
  "vf91 : données simulées marquées E2E, jamais un nom réel");
exiger(VF91.substitut.facteur > 0 && VF91.substitut.prix > 0, "vf91.substitut : facteur et prix positifs");
exiger(VF91.substitut.denree.includes(VF91.recherche) && VF91.recherche.length >= 2, "vf91.recherche : trouve le substitut, 2 caractères au moins");
exiger(VF91.textes.choisir.startsWith(`Choisir ${VF91.substitut.denree} (${VF91.substitut.codeProduit}`)
  && VF91.textes.choisi.endsWith(`${VF91.substitut.denree} (${VF91.substitut.codeProduit}, ${VF91.substitut.format})`),
  "vf91.textes : choix et rappel nomment le substitut simulé");
exiger(VF91.textes.livraisonPrecedente.includes(VF91.bonPrecedent.numero), "vf91.textes.livraisonPrecedente : cite le bon précédent");
exiger([VF91.acte.le, VF91.bonPrecedent.livreeLe, VF91.bonCourant.livreeLe].every((jour) => /^\d{4}-\d{2}-\d{2}/.test(jour)),
  "vf91 : jours au format ISO");

/**
 * VF-30 — espace résident et examen des demandes de traiteur (EF du service de traiteur) : seuls des refus sont provoqués
 * (champs vides, délai minimal), si bien qu'aucune demande n'est enregistrée et que le jeu de démonstration reste intact.
 */
export const VF30 = textes(vf30, "vf30");
exiger(VF30.cheminMesDemandes === "/resident/traiteur" && VF30.cheminNouvelleDemande.startsWith(VF30.cheminMesDemandes),
  "vf30 : écrans de l'espace résident sous /resident/traiteur");
exiger(VF30.cheminExamen.startsWith("/site/traiteur?siteId="), "vf30.cheminExamen : examen d'un site désigné");
exiger(/^\d{2}:\d{2}$/.test(VF30.heureFictive) && /^\d+$/.test(VF30.personnesFictives), "vf30 : heure HH:MM et nombre entier");
exiger(VF30.lieuFictif.includes("E2E-VF30"), "vf30.lieuFictif : lieu fictif marqué E2E-VF30");

/**
 * VF-31 — anomalies de saisie (EF-63) et journal d'audit des saisies (EF-62) : les listes dépendent de l'instant, seuls les onglets,
 * les filtres, un refus de période et l'export CSV des anomalies filtrées (VF-83) sont éprouvés ; rien n'est écrit.
 */
export const VF31 = textes(vf31, "vf31");
exiger(VF31.chemin === "/administration/anomalies" && VF31.cheminSaisies === "/administration/saisies",
  "vf31 : écrans des anomalies et du journal des saisies");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(VF31.debutFictif) && /^\d{4}-\d{2}-\d{2}$/.test(VF31.finFictive) && VF31.finFictive < VF31.debutFictif,
  "vf31 : période fictive inversée (fin avant début), dates AAAA-MM-JJ");

/**
 * VF-39 — seuils des anomalies (EF-63), onglet des journaux et anomalies : seul un seuil hors bornes est soumis, refusé par champ,
 * si bien que les paramètres du tenant restent intacts.
 */
export const VF39 = {
  chemin: texte(vf39.chemin, "vf39.chemin"),
  titre: texte(vf39.titre, "vf39.titre"),
  onglets: texte(vf39.onglets, "vf39.onglets"),
  onglet: texte(vf39.onglet, "vf39.onglet"),
  controles: vf39.controles.map((controle, rang) => texte(controle, `vf39.controles[${String(rang)}]`)),
  controlePrix: texte(vf39.controlePrix, "vf39.controlePrix"),
  tolerance: texte(vf39.tolerance, "vf39.tolerance"),
  toleranceHorsBornes: texte(vf39.toleranceHorsBornes, "vf39.toleranceHorsBornes"),
  enregistrer: texte(vf39.enregistrer, "vf39.enregistrer"),
  erreurSeuil: texte(vf39.erreurSeuil, "vf39.erreurSeuil"),
};
exiger(VF39.chemin === "/administration/anomalies/seuils", "vf39 : écran des seuils des anomalies");
exiger(VF39.controles.includes(VF39.controlePrix), "vf39.controlePrix : un des contrôles listés");
exiger(/^\d+$/.test(VF39.toleranceHorsBornes) && Number(VF39.toleranceHorsBornes) > 100, "vf39.toleranceHorsBornes : entier au-delà de 100 %");

/**
 * VF-60 — prix facturé hors du prix convenu (EF-63) : le contrôle se règle en pourcentage puis en montant de la ligne, et se filtre dans
 * la liste des anomalies. Seul un montant hors bornes est soumis, refusé par champ : les paramètres du tenant restent intacts.
 */
export const VF60 = {
  cheminSeuils: texte(vf60.cheminSeuils, "vf60.cheminSeuils"),
  cheminAnomalies: texte(vf60.cheminAnomalies, "vf60.cheminAnomalies"),
  titreSeuils: texte(vf60.titreSeuils, "vf60.titreSeuils"),
  titreAnomalies: texte(vf60.titreAnomalies, "vf60.titreAnomalies"),
  controle: texte(vf60.controle, "vf60.controle"),
  tolerancePourcentage: texte(vf60.tolerancePourcentage, "vf60.tolerancePourcentage"),
  toleranceMontant: texte(vf60.toleranceMontant, "vf60.toleranceMontant"),
  bornesMontant: texte(vf60.bornesMontant, "vf60.bornesMontant"),
  montantHorsBornes: texte(vf60.montantHorsBornes, "vf60.montantHorsBornes"),
  enregistrer: texte(vf60.enregistrer, "vf60.enregistrer"),
  erreurMontant: texte(vf60.erreurMontant, "vf60.erreurMontant"),
  filtreType: texte(vf60.filtreType, "vf60.filtreType"),
  type: texte(vf60.type, "vf60.type"),
};
exiger(VF60.cheminSeuils === "/administration/anomalies/seuils" && VF60.cheminAnomalies === "/administration/anomalies",
  "vf60 : écrans des seuils et des anomalies");
exiger(/^\d+$/.test(VF60.montantHorsBornes) && Number(VF60.montantHorsBornes) > 10_000, "vf60.montantHorsBornes : entier au-delà de 10 000");

/**
 * VF-40 — registres hors ligne (EF-38, EF-58, ENF-15) et durée hors ligne du tenant : les registres du site viennent d'une route
 * simulée (identifiants fictifs), la saisie reste en attente hors ligne et la durée hors bornes est refusée ; rien n'est écrit.
 */
export const VF40 = {
  cheminSynchronisation: texte(vf40.cheminSynchronisation, "vf40.cheminSynchronisation"),
  cheminParametres: texte(vf40.cheminParametres, "vf40.cheminParametres"),
  site: texte(vf40.site, "vf40.site"),
  routePaquet: texte(vf40.routePaquet, "vf40.routePaquet"),
  registres: vf40.registres,
  portionsProduites: texte(vf40.portionsProduites, "vf40.portionsProduites"),
  dureeHorsBornes: texte(vf40.dureeHorsBornes, "vf40.dureeHorsBornes"),
  libelles: textes(vf40.libelles, "vf40.libelles"),
  textes: textes(vf40.textes, "vf40.textes"),
};
exiger(VF40.cheminParametres === "/administration/synchronisation", "vf40.cheminParametres : écran d'administration de la durée");
exiger(VF40.site.includes("démonstration"), "vf40.site : site de démonstration, jamais un client");
exiger(JSON.stringify(VF40.registres).match(/"nom(Mets)?":"[^"]*"/gu)?.every((nom) => nom.includes("E2E-VF40")) ?? false,
  "vf40.registres : noms fictifs marqués E2E-VF40");
exiger(Number(VF40.dureeHorsBornes) > 720, "vf40.dureeHorsBornes : au-delà de la borne de 720 h");
exiger(VF40.textes.metsEnAttente === VF40.registres.production.productions[0]?.nomMets, "vf40.textes.metsEnAttente : le mets saisi");

/**
 * VF-41 — suites de la finance (EF-43, EF-51) : export CSV du contrôle (téléchargement), pièces jointes de la demande de
 * démonstration (fichier exigé avant tout envoi : rien n'est déposé), file de reprise des imputations servie par une route simulée
 * (identifiants fictifs marqués E2E-VF41) ; rien n'est écrit.
 */
export const VF41 = {
  cheminControle: texte(vf41.cheminControle, "vf41.cheminControle"),
  cheminBudgets: texte(vf41.cheminBudgets, "vf41.cheminBudgets"),
  demande: texte(vf41.demande, "vf41.demande"),
  routeImputations: texte(vf41.routeImputations, "vf41.routeImputations"),
  imputations: vf41.imputations,
  libelles: textes(vf41.libelles, "vf41.libelles"),
  textes: textes(vf41.textes, "vf41.textes"),
};
exiger(VF41.cheminControle.startsWith("/finances/prix-factures?semaine=") && VF41.cheminBudgets.startsWith("/finances/budgets"),
  "vf41 : écrans du groupe « Finances »");
exiger(VF41.libelles.ouvrirDemande.endsWith(VF41.demande) && VF41.libelles.titreDemande.endsWith(VF41.demande),
  "vf41 : l'ouverture et la modale nomment la demande de démonstration");
exiger(VF41.imputations.elements.every((imputation) => imputation.reference.includes("E2E-VF41"))
  && VF41.libelles.relancer.endsWith(VF41.imputations.elements[0]?.reference ?? "?"), "vf41.imputations : références fictives marquées E2E-VF41");

/** VF-42 — menu du jour de l'espace résident (EF-58, EF-03) : cycle approuvé de démonstration à la cafétéria ; lecture seule. */
export const VF42 = textes(vf42, "vf42");
exiger(VF42.chemin.startsWith("/resident/menu-du-jour?site="), "vf42.chemin : menu du jour d'un site désigné");
exiger(VF42.site.includes("démonstration"), "vf42.site : site de démonstration, jamais un client");

/**
 * VF-44 — devise de tenue et taux de change (EF-51 ; ADR 0172) : onglet « Devises » des budgets, liste servie par une route
 * simulée (taux fictif marqué e2e-vf44) ; rien n'est écrit, l'ajout sans date est refusé par le serveur.
 */
export const VF44 = {
  cheminBudgets: texte(vf44.cheminBudgets, "vf44.cheminBudgets"),
  routeTaux: texte(vf44.routeTaux, "vf44.routeTaux"),
  taux: vf44.taux,
  libelles: textes(vf44.libelles, "vf44.libelles"),
  textes: textes(vf44.textes, "vf44.textes"),
};
exiger(VF44.cheminBudgets.startsWith("/finances/budgets"), "vf44 : écran du groupe « Finances »");
exiger(VF44.taux.elements.every((taux) => taux.ajoutePar === "e2e-vf44"), "vf44.taux : taux fictif marqué e2e-vf44");

/**
 * VF-45 — changement de prestataire (EF-51, EF-53 ; ADR 0173) : consommation simulée d'un relais fictif desservi par deux prestataires
 * (marqué e2e-vf45), saisie d'un budget sur une période refusée par le serveur ; rien n'est écrit.
 */
export const VF45 = {
  cheminBudgets: texte(vf45.cheminBudgets, "vf45.cheminBudgets"),
  routeConsommation: texte(vf45.routeConsommation, "vf45.routeConsommation"),
  consommation: vf45.consommation,
  libelles: textes(vf45.libelles, "vf45.libelles"),
  textes: textes(vf45.textes, "vf45.textes"),
};
exiger(VF45.cheminBudgets.startsWith("/finances/budgets"), "vf45 : écran du groupe « Finances »");
exiger(VF45.consommation.sites.every((site) => site.siteNom.includes("e2e-vf45") && site.parts.length === 2),
  "vf45.consommation : relais fictif marqué e2e-vf45, desservi par deux prestataires");

/**
 * VF-47 — profil OData du connecteur comptable (EF-56, ENF-04, ADR 0175) : la lecture du connecteur de démonstration est présentée
 * comme SAP BTP pour faire paraître la section ; le profil est le vrai (défaut) ; un nom invalide est refusé, rien n'est écrit.
 */
export const VF47 = {
  chemin: texte(vf47.chemin, "vf47.chemin"),
  routeConnecteur: texte(vf47.routeConnecteur, "vf47.routeConnecteur"),
  protocoleOData: texte(vf47.protocoleOData, "vf47.protocoleOData"),
  nomInvalide: texte(vf47.nomInvalide, "vf47.nomInvalide"),
  libelles: textes(vf47.libelles, "vf47.libelles"),
  textes: textes(vf47.textes, "vf47.textes"),
} as const;
exiger(VF47.chemin.startsWith("/administration/connecteurs?onglet=financier"), "vf47.chemin : onglet du connecteur financier");
exiger(!/^[A-Za-z_][A-Za-z0-9_]{0,127}$/u.test(VF47.nomInvalide), "vf47.nomInvalide : n'est pas un identifiant OData");

/**
 * VF-46 — réponse du fournisseur par le portail (EF-43, ADR 0174) : un fournisseur rattaché à Distribution Nord lit sa demande émise
 * de démonstration et ouvre le refus ; rien n'est écrit (le refus sans motif est retenu par le client, puis abandonné).
 */
export const VF46 = {
  tenant: texte(vf46.tenant, "vf46.tenant"),
  fournisseurId: texte(vf46.fournisseurId, "vf46.fournisseurId"),
  chemin: texte(vf46.chemin, "vf46.chemin"),
  demande: texte(vf46.demande, "vf46.demande"),
  fournisseur: vf46.fournisseur,
  libelles: textes(vf46.libelles, "vf46.libelles"),
  textes: textes(vf46.textes, "vf46.textes"),
} as const;
exiger([VF46.tenant, VF46.fournisseurId].every((id) => /^[0-9a-f-]{36}$/.test(id)), "vf46 : identifiants en UUID");
exiger(VF46.chemin.startsWith("/fournisseur/"), "vf46.chemin : écran de l'espace fournisseur");
valeursAuGabarit(VF46.fournisseur.gabaritSujet);
valeursAuGabarit(VF46.fournisseur.role.gabaritCode);
exiger(VF46.fournisseur.role.permissions.includes("finance.controle.repondre"), "vf46.fournisseur : détient la réponse du portail");
exiger(Object.values(VF46.libelles).filter((libelle) => libelle.endsWith(VF46.demande)).length >= 5,
  "vf46.libelles : les commandes nomment la demande de démonstration");

/**
 * VF-43 — avis au résident par courriel consenti (ADR 0171) : le canal étant désactivé dans la démonstration, les références et le
 * dépôt sont simulés ; rien n'est écrit et le paramètre du tenant n'est jamais modifié.
 */
export const VF43 = textes(vf43, "vf43");
exiger(VF43.courrielFictif.endsWith("@exemple.test"), "vf43.courrielFictif : adresse fictive en exemple.test");
exiger(VF43.cheminExamen.startsWith("/site/traiteur?siteId="), "vf43.cheminExamen : examen d'un site désigné");

/* ---- VF-48 — imputation des services de traiteur servis (ADR 0176) : onglet des paramètres et coût du service ---- */
export const VF48 = textes(vf48, "vf48");
exiger(VF48.cheminExamen.startsWith("/site/traiteur?siteId="), "vf48.cheminExamen : examen d'un site désigné");
exiger(VF48.routeDetail.endsWith(VF48.demandeServie), "vf48.routeDetail : détail de la demande servie simulée");
exiger(VF48.imputeConsommation.includes(VF48.referenceFictive), "vf48.imputeConsommation : nomme la référence fictive");

/* ---- VF-37 — exigences fonctionnelles du client : scénarios de validation pilotés par JSON (ADR 0165) ----
 *
 * `donnees/exigences/index.json` énumère EF-01 à EF-64 (libellés reformulés) et les constantes de la démonstration ; chaque
 * `donnees/exigences/EF-xx.json` porte l'exigence, les stories qui la servent, ses écarts connus et ses scénarios. Un scénario est
 * joué au nom d'une population (rôle par défaut du gabarit de tenant, rattachement d'organisation) ; ses étapes sont des appels
 * d'API vérifiés (statut, valeurs du corps, refus d'une autre population) ou des actions à l'écran (naviguer, saisir, cliquer,
 * voir). Les textes portent des gabarits « {nom} » : variable du scénario (valeur unique au tir), constante de la démonstration,
 * valeur mémorisée d'une réponse précédente ou date calculée (`aujourdhui`, `jour+N`, `lundi+N`, `semaine+N`, `mois+N`, `annee`).
 */

export type MethodeHttp = "GET" | "POST" | "PUT" | "DELETE";
export const POPULATION_ADMINISTRATEUR = "administrateur";

/** Vérification d'une valeur du corps JSON, désignée par un chemin (`elements[code=X].prix`, `lignes[0].quantite`, "" = racine). */
export interface VerificationCorps {
  readonly chemin: string; readonly egal?: unknown; readonly contient?: unknown; readonly existe?: boolean;
  readonly auMoins?: number; readonly auPlus?: number; readonly longueur?: number; readonly longueurMin?: number;
}

/** Pièce jointe d'un envoi multipart : fichier lu dans `e2e/donnees/`. */
export interface FichierEnvoye { readonly champ: string; readonly nom: string; readonly type: string; readonly source: string }

export interface AppelApi {
  readonly methode: MethodeHttp; readonly chemin: string; readonly population?: string; readonly corps?: unknown;
  readonly texte?: string; readonly typeContenu?: string; readonly fichier?: FichierEnvoye;
  readonly entetes?: Readonly<Record<string, string>>;
}

export type Etape =
  | { readonly genre: "api"; readonly appel: AppelApi; readonly statut: readonly number[];
    readonly verifier: readonly VerificationCorps[]; readonly texteContient: readonly string[];
    readonly memoriser: Readonly<Record<string, string>>; readonly repeter: boolean }
  | { readonly genre: "ecran"; readonly ecran: string; readonly parametres: string }
  | { readonly genre: "aller"; readonly chemin: string; readonly titre?: string }
  | { readonly genre: "voir"; readonly texte: string; readonly dans?: string }
  | { readonly genre: "absent"; readonly texte: string; readonly dans?: string }
  | { readonly genre: "ligne"; readonly textes: readonly string[] }
  | { readonly genre: "saisir"; readonly champ: string; readonly valeur: string }
  | { readonly genre: "choisir"; readonly champ: string; readonly option: string }
  | { readonly genre: "cocher"; readonly champ: string }
  | { readonly genre: "cliquer"; readonly nom: string; readonly role: "button" | "link" | "tab" | "menuitem" };

export interface Scenario {
  readonly titre: string; readonly population: string; readonly variables: Readonly<Record<string, string>>;
  readonly etapes: readonly Etape[];
}

/** Ce qui n'est pas livré d'une exigence partiellement servie, et la story qui le reprend. */
export interface Ecart { readonly description: string; readonly story: string }

export interface Exigence {
  readonly id: string; readonly libelle: string; readonly stories: readonly string[]; readonly ecarts: readonly Ecart[];
  readonly scenarios: readonly Scenario[];
}

type Brut = Readonly<Record<string, unknown>>;

const CHAMPS_ETAPE: Readonly<Record<string, readonly string[]>> = {
  api: ["api", "statut", "verifier", "texteContient", "memoriser", "repeter"], ecran: ["ecran", "parametres"],
  aller: ["aller", "titre"], voir: ["voir", "dans"], absent: ["absent", "dans"], ligne: ["ligne"], saisir: ["saisir", "valeur"],
  choisir: ["choisir", "option"], cocher: ["cocher"], cliquer: ["cliquer", "role"],
};
const CHAMPS_APPEL = ["methode", "chemin", "population", "corps", "texte", "typeContenu", "fichier", "entetes"];
const CHAMPS_VERIFICATION = ["chemin", "egal", "contient", "existe", "auMoins", "auPlus", "longueur", "longueurMin"];
const ROLES_CLIC = ["button", "link", "tab", "menuitem"];
/** Dates calculées au tir, dans le fuseau de la plateforme. */
export const VARIABLE_CALCULEE = /^(aujourdhui|annee|(jour|lundi|semaine|mois)[+-]\d+)$/;
/** Gabarit « {nom} » : un nom de variable, de constante ou de date calculée, jamais une accolade quelconque d'un corps. */
export const GABARIT = /\{([A-Za-z][\w+-]*)\}/g;

/** Populations des scénarios : l'administratrice de démonstration et les rôles par défaut du gabarit de tenant (pentest, VF-35). */
export const POPULATIONS_ESSAI: readonly { readonly code: string; readonly organisation: string; readonly permissions: readonly string[] }[] =
  populationsEssai.populations;
const POPULATIONS = new Set([POPULATION_ADMINISTRATEUR, ...POPULATIONS_ESSAI.map((population) => population.code)]);

function objet(valeur: unknown, champ: string): Brut {
  exiger(typeof valeur === "object" && valeur !== null && !Array.isArray(valeur), `${champ} doit être un objet`);
  return valeur as Brut;
}

function liste(valeur: unknown, champ: string): readonly unknown[] {
  exiger(Array.isArray(valeur), `${champ} doit être une liste`);
  return valeur as readonly unknown[];
}

function seulement(brut: Brut, permis: readonly string[], champ: string): void {
  const inconnus = Object.keys(brut).filter((cle) => !permis.includes(cle) && !cle.startsWith("$"));
  exiger(inconnus.length === 0, `${champ} : champ(s) inconnu(s) ${inconnus.join(", ")}`);
}

function dictionnaire(valeur: unknown, champ: string): Readonly<Record<string, string>> {
  if (valeur === undefined) return {};
  return Object.fromEntries(Object.entries(objet(valeur, champ)).map(([cle, texteBrut]) => [cle, texte(texteBrut, `${champ}.${cle}`)]));
}

function verification(brut: unknown, champ: string): VerificationCorps {
  const lue = objet(brut, champ);
  seulement(lue, CHAMPS_VERIFICATION, champ);
  exiger(typeof lue["chemin"] === "string", `${champ}.chemin doit être un texte ("" = racine)`);
  exiger(Object.keys(lue).filter((cle) => cle !== "chemin" && !cle.startsWith("$")).length === 1,
    `${champ} : exactement un critère (${CHAMPS_VERIFICATION.slice(1).join(", ")})`);
  for (const cle of ["auMoins", "auPlus", "longueur", "longueurMin"]) {
    exiger(lue[cle] === undefined || typeof lue[cle] === "number", `${champ}.${cle} doit être un nombre`);
  }
  exiger(lue["existe"] === undefined || typeof lue["existe"] === "boolean", `${champ}.existe doit être un booléen`);
  return lue as unknown as VerificationCorps;
}

function fichier(brut: unknown, champ: string): FichierEnvoye {
  const lu = objet(brut, champ);
  seulement(lu, ["champ", "nom", "type", "source"], champ);
  return { champ: texte(lu["champ"], `${champ}.champ`), nom: texte(lu["nom"], `${champ}.nom`), type: texte(lu["type"], `${champ}.type`),
    source: texte(lu["source"], `${champ}.source`) };
}

function appel(brut: unknown, champ: string): AppelApi {
  const lu = objet(brut, champ);
  seulement(lu, CHAMPS_APPEL, champ);
  const methode = texte(lu["methode"], `${champ}.methode`);
  exiger(["GET", "POST", "PUT", "DELETE"].includes(methode), `${champ}.methode : GET, POST, PUT ou DELETE`);
  const chemin = texte(lu["chemin"], `${champ}.chemin`);
  exiger(chemin.startsWith("/api/v1/"), `${champ}.chemin doit viser l'API (/api/v1/…)`);
  exiger(lu["corps"] === undefined || lu["texte"] === undefined, `${champ} : corps JSON ou texte, pas les deux`);
  const population = lu["population"] === undefined ? undefined : texte(lu["population"], `${champ}.population`);
  exiger(population === undefined || POPULATIONS.has(population), `${champ}.population inconnue`);
  return {
    methode: methode as MethodeHttp, chemin,
    ...(population === undefined ? {} : { population }),
    ...(lu["corps"] === undefined ? {} : { corps: lu["corps"] }),
    ...(lu["texte"] === undefined ? {} : { texte: texte(lu["texte"], `${champ}.texte`) }),
    ...(lu["typeContenu"] === undefined ? {} : { typeContenu: texte(lu["typeContenu"], `${champ}.typeContenu`) }),
    ...(lu["fichier"] === undefined ? {} : { fichier: fichier(lu["fichier"], `${champ}.fichier`) }),
    ...(lu["entetes"] === undefined ? {} : { entetes: dictionnaire(lu["entetes"], `${champ}.entetes`) }),
  };
}

function statuts(valeur: unknown, champ: string): readonly number[] {
  const lus = Array.isArray(valeur) ? valeur as unknown[] : [valeur];
  exiger(lus.length > 0 && lus.every((statut) => typeof statut === "number" && statut >= 200 && statut < 600),
    `${champ}.statut : code HTTP attendu (ou liste de codes)`);
  return lus as number[];
}

function etapeApi(lue: Brut, champ: string): Etape {
  return {
    genre: "api", appel: appel(lue["api"], `${champ}.api`), statut: statuts(lue["statut"], champ),
    verifier: liste(lue["verifier"] ?? [], `${champ}.verifier`).map((brut, rang) => verification(brut, `${champ}.verifier[${rang}]`)),
    texteContient: liste(lue["texteContient"] ?? [], `${champ}.texteContient`).map((brut, rang) => texte(brut, `${champ}.texteContient[${rang}]`)),
    memoriser: dictionnaire(lue["memoriser"], `${champ}.memoriser`), repeter: lue["repeter"] === true,
  };
}

function etapeNavigation(genre: string, lue: Brut, champ: string): Etape | undefined {
  const valeur = (cle: string) => texte(lue[cle], `${champ}.${cle}`);
  if (genre === "ecran") return { genre, ecran: valeur("ecran"), parametres: lue["parametres"] === undefined ? "" : valeur("parametres") };
  if (genre === "aller") return { genre, chemin: valeur("aller"), ...(lue["titre"] === undefined ? {} : { titre: valeur("titre") }) };
  return undefined;
}

function etapeConstat(genre: string, lue: Brut, champ: string): Etape | undefined {
  const dans = lue["dans"] === undefined ? {} : { dans: texte(lue["dans"], `${champ}.dans`) };
  if (genre === "voir") return { genre, texte: texte(lue["voir"], `${champ}.voir`), ...dans };
  if (genre === "absent") return { genre, texte: texte(lue["absent"], `${champ}.absent`), ...dans };
  if (genre === "ligne") return { genre, textes: liste(lue["ligne"], `${champ}.ligne`).map((brut, rang) => texte(brut, `${champ}.ligne[${rang}]`)) };
  return undefined;
}

function etapeSaisie(genre: string, lue: Brut, champ: string): Etape | undefined {
  const valeur = (cle: string) => texte(lue[cle], `${champ}.${cle}`);
  if (genre === "saisir") {
    exiger(typeof lue["valeur"] === "string", `${champ}.valeur doit être un texte (vide pour effacer)`);
    return { genre, champ: valeur("saisir"), valeur: lue["valeur"] as string };
  }
  if (genre === "choisir") return { genre, champ: valeur("choisir"), option: valeur("option") };
  if (genre === "cocher") return { genre, champ: valeur("cocher") };
  return undefined;
}

function etapeEcran(genre: string, lue: Brut, champ: string): Etape {
  return etapeNavigation(genre, lue, champ) ?? etapeConstat(genre, lue, champ) ?? etapeSaisie(genre, lue, champ) ?? etapeClic(lue, champ);
}

function etapeClic(lue: Brut, champ: string): Etape {
  const role = lue["role"] === undefined ? "button" : texte(lue["role"], `${champ}.role`);
  exiger(ROLES_CLIC.includes(role), `${champ}.role : ${ROLES_CLIC.join(", ")}`);
  return { genre: "cliquer", nom: texte(lue["cliquer"], `${champ}.cliquer`), role: role as "button" };
}

function etape(brut: unknown, champ: string): Etape {
  const lue = objet(brut, champ);
  const genres = Object.keys(CHAMPS_ETAPE).filter((genre) => genre in lue);
  exiger(genres.length === 1, `${champ} : une seule action parmi ${Object.keys(CHAMPS_ETAPE).join(", ")}`);
  const genre = genres[0] ?? "";
  seulement(lue, CHAMPS_ETAPE[genre] ?? [], champ);
  return genre === "api" ? etapeApi(lue, champ) : etapeEcran(genre, lue, champ);
}

/** Noms « {nom} » d'une valeur quelconque (texte, objet, liste). */
export function gabaritsDe(valeur: unknown): readonly string[] {
  if (typeof valeur === "string") return [...valeur.matchAll(GABARIT)].map((trouve) => trouve[1] ?? "");
  if (typeof valeur !== "object" || valeur === null) return [];
  return Object.values(valeur).flatMap((element) => gabaritsDe(element));
}

/** Chaque gabarit est connu au moment où l'étape le lit : variable, constante, date calculée ou valeur mémorisée plus tôt. */
function gabaritsConnus(scenario: Scenario, constantes: Readonly<Record<string, string>>, champ: string): void {
  const connus = new Set([...Object.keys(scenario.variables), ...Object.keys(constantes)]);
  scenario.etapes.forEach((lue, rang) => {
    const inconnus = gabaritsDe(lue).filter((nom) => !connus.has(nom) && !VARIABLE_CALCULEE.test(nom));
    exiger(inconnus.length === 0, `${champ}.etapes[${rang}] : gabarit(s) inconnu(s) ${inconnus.map((nom) => `{${nom}}`).join(", ")}`);
    if (lue.genre === "api") Object.keys(lue.memoriser).forEach((nom) => connus.add(nom));
  });
}

/** Une étape qui prouve : appel d'API (statut, corps) ou constat à l'écran ; naviguer seul ne valide rien. */
const PROUVE = new Set(["api", "voir", "absent", "ligne"]);

function scenario(brut: unknown, champ: string, constantes: Readonly<Record<string, string>>): Scenario {
  const lu = objet(brut, champ);
  seulement(lu, ["titre", "population", "variables", "etapes"], champ);
  const population = lu["population"] === undefined ? POPULATION_ADMINISTRATEUR : texte(lu["population"], `${champ}.population`);
  exiger(POPULATIONS.has(population), `${champ}.population « ${population} » inconnue (${[...POPULATIONS].join(", ")})`);
  const variables = dictionnaire(lu["variables"], `${champ}.variables`);
  Object.entries(variables).forEach(([nom, gabarit]) => {
    exiger(gabarit.includes("#"), `${champ}.variables.${nom} : gabarit à # (valeur unique au tir)`);
  });
  const lu2: Scenario = { titre: texte(lu["titre"], `${champ}.titre`), population, variables,
    etapes: liste(lu["etapes"], `${champ}.etapes`).map((brutEtape, rang) => etape(brutEtape, `${champ}.etapes[${rang}]`)) };
  exiger(lu2.etapes.some((lue) => PROUVE.has(lue.genre)), `${champ} : au moins une étape qui prouve (api, voir, absent, ligne)`);
  gabaritsConnus(lu2, constantes, champ);
  return lu2;
}

function ecarts(valeur: unknown, champ: string): readonly Ecart[] {
  return liste(valeur ?? [], champ).map((brut, rang) => {
    const lu = objet(brut, `${champ}[${rang}]`);
    seulement(lu, ["description", "story"], `${champ}[${rang}]`);
    const story = texte(lu["story"], `${champ}[${rang}].story`);
    exiger(/^VF-\d{2}[a-z]?$/.test(story), `${champ}[${rang}].story : identifiant VF-xx`);
    return { description: texte(lu["description"], `${champ}[${rang}].description`), story };
  });
}

/** Valide un fichier d'exigence ; chaque erreur nomme le fichier et le champ fautif. */
export function lireExigence(brut: unknown, fichierSource: string, constantes: Readonly<Record<string, string>>): Exigence {
  const champ = fichierSource;
  const lue = objet(brut, champ);
  seulement(lue, ["id", "libelle", "stories", "ecarts", "scenarios"], champ);
  const id = texte(lue["id"], `${champ}.id`);
  exiger(/^EF-\d{2}$/.test(id) && fichierSource === `${id}.json`, `${champ}.id : EF-nn, identique au nom du fichier`);
  const stories = liste(lue["stories"], `${champ}.stories`).map((story, rang) => texte(story, `${champ}.stories[${rang}]`));
  exiger(stories.length > 0 && stories.every((story) => /^VF-\d{2}[a-z]?$/.test(story)), `${champ}.stories : au moins une story VF-xx`);
  const scenarios = liste(lue["scenarios"], `${champ}.scenarios`)
    .map((brutScenario, rang) => scenario(brutScenario, `${champ}.scenarios[${rang}]`, constantes));
  exiger(scenarios.length > 0, `${champ}.scenarios : au moins un scénario`);
  exiger(new Set(scenarios.map((lu) => lu.titre)).size === scenarios.length, `${champ}.scenarios : titres en double`);
  return { id, libelle: texte(lue["libelle"], `${champ}.libelle`), stories, ecarts: ecarts(lue["ecarts"], `${champ}.ecarts`), scenarios };
}

/** Liste de référence EF-01 à EF-64 (libellés reformulés) et constantes de la démonstration. */
export const INDEX_EXIGENCES = {
  tenant: texte(indexExigences.tenant, "exigences/index.json.tenant"),
  constantes: dictionnaire(indexExigences.constantes, "exigences/index.json.constantes"),
  exigences: indexExigences.exigences.map((exigence, rang) => ({
    id: texte(exigence.id, `exigences/index.json.exigences[${rang}].id`),
    libelle: texte(exigence.libelle, `exigences/index.json.exigences[${rang}].libelle`),
  })),
};
exiger(INDEX_EXIGENCES.exigences.every((exigence, rang) => exigence.id === `EF-${String(rang + 1).padStart(2, "0")}`),
  "exigences/index.json : EF-01 à EF-64 dans l'ordre, sans trou");

const DOSSIER_EXIGENCES = new URL("../donnees/exigences/", import.meta.url);

/** Fichiers `EF-xx.json` présents, validés ; le libellé est celui de l'index. */
export const EXIGENCES: readonly Exigence[] = readdirSync(DOSSIER_EXIGENCES).filter((nom) => /^EF-.*\.json$/.test(nom)).sort()
  .map((nom) => {
    const exigence = lireExigence(JSON.parse(readFileSync(new URL(nom, DOSSIER_EXIGENCES), "utf-8")), nom, INDEX_EXIGENCES.constantes);
    const reference = INDEX_EXIGENCES.exigences.find((entree) => entree.id === exigence.id);
    exiger(reference !== undefined, `${nom} : ${exigence.id} absente de exigences/index.json`);
    exiger(reference?.libelle === exigence.libelle, `${nom}.libelle : identique à celui de exigences/index.json`);
    return exigence;
  });

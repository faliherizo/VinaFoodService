import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useConsommation, usePrevisionnel, useReferencesBudgets } from "../../application/cas-utilisation/useBudgets";
import type {
  CompteAPayer, Consommation, FiltresBudgets as Filtres, Frequence, ParametresDevise, ReferencesBudgets, SemainePrevisionnel,
} from "../../domaine/modele/Budgets";
import { fraicheurComptable, versCsv } from "../../domaine/regle/budgets";
import { FiltresBudgets } from "../composant/FiltresBudgets";
import { GraphiquePrevisionnel } from "../composant/GraphiquePrevisionnel";
import { IndicateursBudgets } from "../composant/IndicateursBudgets";
import { Onglets } from "../composant/Onglets";
import { PanneauBudgets } from "../composant/PanneauBudgets";
import { PanneauComptesAPayer } from "../composant/PanneauComptesAPayer";
import { PanneauDevises } from "../composant/PanneauDevises";
import { PanneauImputations } from "../composant/PanneauImputations";
import { PanneauJournal } from "../composant/PanneauJournal";
import { TableauPeriodes } from "../composant/TableauPeriodes";
import { COLONNES_SITES, TableauParts, TableauSites } from "../composant/TableauSites";
import { useFormatJour } from "../composant/useFormatsControle";
import { ModaleBudget } from "../modale/ModaleBudget";
import { ModaleDebours } from "../modale/ModaleDebours";
import { ModaleDeviseTenue } from "../modale/ModaleDeviseTenue";
import { ModaleParametresBudget } from "../modale/ModaleParametresBudget";
import { ModalePrevisionnel } from "../modale/ModalePrevisionnel";
import { ModaleSaisieBudget, type BudgetARevoir } from "../modale/ModaleSaisieBudget";
import { ModaleTauxChange } from "../modale/ModaleTauxChange";

interface Proprietes {
  /** `finance.budget.saisir` : saisir ou réviser un budget, saisir un débours. */
  readonly peutSaisir: boolean;
  /** `finance.budget.approuver` : approuver la révision d'une autre personne. */
  readonly peutApprouver: boolean;
  /** `finance.previsionnel.saisir` : saisir le prévisionnel hebdomadaire de son site (EF-52). */
  readonly peutSaisirPrevisionnel: boolean;
  /** `finance.parametrer` : seuils d'alerte de l'écart au budget. */
  readonly peutParametrer: boolean;
}

type Modale = { readonly nature: "saisie" } | { readonly nature: "parametres" } | { readonly nature: "revision"; readonly budget: BudgetARevoir }
  | { readonly nature: "budget"; readonly id: string; readonly titre: string } | { readonly nature: "debours"; readonly compte: CompteAPayer }
  | { readonly nature: "previsionnel"; readonly siteId: string; readonly siteNom: string; readonly semaines: readonly SemainePrevisionnel[];
    readonly devise: string } | { readonly nature: "deviseTenue"; readonly parametres: ParametresDevise } | { readonly nature: "taux" };

/** Sous 36rem (téléphone), le graphique cède d'office la place à son tableau (maquette 18, responsive). */
const PETIT_ECRAN = "(max-width: 36rem)";

function estPetitEcran(): boolean {
  return typeof window.matchMedia === "function" && window.matchMedia(PETIT_ECRAN).matches;
}

/** Filtres gardés dans l'adresse ; sans exercice, celui du jour ; sans fréquence, l'hebdomadaire si le tenant la propose. */
function useFiltres(references: ReferencesBudgets): [Filtres, (filtres: Filtres) => void] {
  const [parametres, setParametres] = useSearchParams();
  const parDefaut = references.frequences.includes("HEBDOMADAIRE") ? "HEBDOMADAIRE" : references.frequences[0] ?? "MENSUELLE";
  const exercice = Number(parametres.get("exercice") ?? references.exerciceCourant);
  const filtres: Filtres = { exercice: Number.isInteger(exercice) ? exercice : references.exerciceCourant, siteId: parametres.get("site") ?? "",
    prestataireId: references.porteeLimitee ? "" : parametres.get("prestataire") ?? "",
    frequence: (parametres.get("frequence") as Frequence | null) ?? parDefaut };
  const changer = (suivants: Filtres) => setParametres({ exercice: String(suivants.exercice), frequence: suivants.frequence,
    ...(suivants.siteId === "" ? {} : { site: suivants.siteId }), ...(suivants.prestataireId === "" ? {} : { prestataire: suivants.prestataireId }) });
  return [filtres, changer];
}

/** Export CSV du tableau par site, en-têtes dans la langue de l'interface. */
function useExporter(): (consommation: Consommation) => void {
  const { t } = useTranslation();
  const enregistrer = useEnregistrerFichier();
  return (consommation: Consommation) => {
    const entetes = [...COLONNES_SITES.filter((cle) => cle !== "ecart").map((cle) => t(`budgets.sites.colonne.${cle}`)),
      t("budgets.export.ecart"), t("budgets.export.statut")];
    const lignes = consommation.sites.map((site) => [site.siteNom, site.prestataireNom ?? "", site.budgetAnnuel, site.realise, site.engage,
      site.aPayer, site.ecartPourcentage ?? "", t(`budgets.statut.${site.statut}`)]);
    enregistrer({ nom: t("budgets.export.nom", { exercice: consommation.exercice }),
      contenu: new Blob([versCsv([entetes, ...lignes])], { type: "text/csv;charset=utf-8" }) });
  };
}

/** Prévisionnel des six dernières semaines et réel ; « Modifier le prévisionnel » pour le prestataire d'un seul site. */
function SectionPrevisionnel({ references, siteId, devise, peutSaisir, onModifier }: { readonly references: ReferencesBudgets;
  readonly siteId: string; readonly devise: string; readonly peutSaisir: boolean; readonly onModifier: (modale: Modale) => void }) {
  const { t } = useTranslation();
  const previsionnel = usePrevisionnel(references.semaineCourante, siteId);
  const [enTableau, setEnTableau] = useState(estPetitEcran);
  const site = references.sites.find((candidat) => candidat.id === siteId);
  const donnees = previsionnel.data;
  return (
    <section aria-label={t("budgets.graphique.titreSection")}>
      {previsionnel.isPending && <p role="status">{t("commun.chargement")}</p>}
      {previsionnel.isError && <AlerteErreur erreur={previsionnel.error} />}
      {donnees !== undefined && (
        <>
          <GraphiquePrevisionnel previsionnel={donnees} devise={devise} enTableau={enTableau} onBasculer={() => setEnTableau(!enTableau)} />
          {peutSaisir && donnees.estModifiable && site !== undefined && (
            <button type="button" onClick={() => onModifier({ nature: "previsionnel", siteId: site.id, siteNom: site.nom, semaines: donnees.semaines,
              devise })}>{t("budgets.previsionnel.ouvrir")}</button>
          )}
        </>
      )}
    </section>
  );
}

/** Indicateurs de l'exercice, ou l'invitation à saisir le budget d'un exercice qui n'en a aucun. */
function Synthese({ consommation, peutSaisir, onSaisir }: { readonly consommation: Consommation; readonly peutSaisir: boolean;
  readonly onSaisir: () => void }) {
  const { t } = useTranslation();
  const sansBudget = consommation.sites.every((site) => site.statut === "SANS_BUDGET");
  if (!sansBudget) return <IndicateursBudgets consommation={consommation} />;
  return (
    <section aria-label={t("budgets.vide.titre")}>
      <p>{t("budgets.vide.message", { exercice: consommation.exercice })}</p>
      {peutSaisir && <button type="button" onClick={onSaisir}>{t("budgets.saisie.ouvrir")}</button>}
    </section>
  );
}

function ModaleOuverte({ modale, references, filtres, droits, annoncer, ouvrir, onFermer }: { readonly modale: Modale | null;
  readonly references: ReferencesBudgets; readonly filtres: Filtres; readonly droits: Proprietes; readonly annoncer: (message: string) => void;
  readonly ouvrir: (modale: Modale) => void; readonly onFermer: () => void }) {
  if (modale === null) return null;
  switch (modale.nature) {
    case "saisie":
      return <ModaleSaisieBudget references={references} exercice={filtres.exercice} siteId={filtres.siteId} onEnregistre={annoncer} onFermer={onFermer} />;
    case "revision":
      return <ModaleSaisieBudget references={references} exercice={filtres.exercice} siteId={filtres.siteId} revision={modale.budget}
        onEnregistre={annoncer} onFermer={onFermer} />;
    case "budget":
      return <ModaleBudget budgetId={modale.id} titre={modale.titre} peutSaisir={droits.peutSaisir} peutApprouver={droits.peutApprouver}
        onReviser={(budget) => ouvrir({ nature: "revision", budget })} onApprouve={annoncer} onFermer={onFermer} />;
    case "debours":
      return <ModaleDebours compte={modale.compte} aujourdhui={references.aujourdhui} onSaisi={annoncer} onFermer={onFermer} />;
    case "previsionnel":
      return <ModalePrevisionnel siteId={modale.siteId} siteNom={modale.siteNom} semaines={modale.semaines} devise={modale.devise} onSaisi={annoncer}
        onFermer={onFermer} />;
    case "deviseTenue":
      return <ModaleDeviseTenue parametres={modale.parametres} onEnregistre={annoncer} onFermer={onFermer} />;
    case "taux":
      return <ModaleTauxChange aujourdhui={references.aujourdhui} onEnregistre={annoncer} onFermer={onFermer} />;
    default:
      return <ModaleParametresBudget parametres={references.parametres} onEnregistre={annoncer} onFermer={onFermer} />;
  }
}

/** Onglets de l'information financière : par site, par période, budgets, comptes à payer, journal ; imputations et devises au paramétrage. */
function useOnglets(consommation: Consommation | undefined, filtres: Filtres, droits: Proprietes, actions: { readonly ouvrir: (modale: Modale) => void;
  readonly annoncer: (message: string) => void }) {
  const { ouvrir, annoncer } = actions;
  const { t } = useTranslation();
  const devise = consommation?.devise ?? "CAD";
  const debourser = droits.peutSaisir ? { onDebourser: (compte: CompteAPayer) => ouvrir({ nature: "debours", compte }) } : {};
  return [
    { cle: "sites", libelle: t("budgets.onglet.sites"), contenu: consommation === undefined ? null
      : <><TableauSites sites={consommation.sites} devise={devise} /><TableauParts sites={consommation.sites} devise={devise} /></> },
    { cle: "periodes", libelle: t("budgets.onglet.periodes"),
      contenu: consommation === undefined ? null : <TableauPeriodes periodes={consommation.periodes} devise={devise} /> },
    { cle: "budgets", libelle: t("budgets.onglet.budgets"), contenu: <PanneauBudgets exercice={filtres.exercice} siteId={filtres.siteId}
      onOuvrir={(budget) => ouvrir({ nature: "budget", id: budget.id, titre: t("budgets.detail.titre", { site: budget.siteNom, exercice: budget.exercice }) })} /> },
    { cle: "comptes", libelle: t("budgets.onglet.comptes"), contenu: <PanneauComptesAPayer exercice={filtres.exercice} siteId={filtres.siteId} {...debourser} /> },
    { cle: "journal", libelle: t("budgets.onglet.journal"), contenu: <PanneauJournal exercice={filtres.exercice} siteId={filtres.siteId} /> },
    ...(droits.peutParametrer ? [{ cle: "imputations", libelle: t("budgets.onglet.imputations"), contenu: <PanneauImputations onRelancee={annoncer} /> },
      { cle: "devises", libelle: t("budgets.onglet.devises"), contenu: <PanneauDevises
        onChangerTenue={(parametres) => ouvrir({ nature: "deviseTenue", parametres })} onAjouterTaux={() => ouvrir({ nature: "taux" })} /> }] : []),
  ];
}

/** Sous-titre (exercice, fraîcheur des données comptables), filtres et commandes de la page. */
function Barre({ references, filtres, changer, consommation, droits, ouvrir }: { readonly references: ReferencesBudgets; readonly filtres: Filtres;
  readonly changer: (filtres: Filtres) => void; readonly consommation: Consommation | undefined; readonly droits: Proprietes;
  readonly ouvrir: (modale: Modale) => void }) {
  const { t } = useTranslation();
  const jour = useFormatJour();
  const exporter = useExporter();
  const fraicheur = fraicheurComptable(references);
  return (
    <>
      <p className="periode-controle">{fraicheur.jour === null ? t("budgets.sousTitreSansEcriture", { exercice: filtres.exercice })
        : t("budgets.sousTitre", { exercice: filtres.exercice, jour: jour(fraicheur.jour) })}</p>
      {fraicheur.echec !== null && <p className="avertissement" role="note">{fraicheur.jour === null
        ? t("budgets.fraicheur.echecSansDonnees", { echec: jour(fraicheur.echec) })
        : t("budgets.fraicheur.echec", { jour: jour(fraicheur.jour), echec: jour(fraicheur.echec) })}</p>}
      <div className="barre-controle">
        <FiltresBudgets t={t} references={references} filtres={filtres} onChanger={changer} />
        <div className="actions">
          <button type="button" disabled={consommation === undefined}
            onClick={consommation === undefined ? undefined : () => exporter(consommation)}>
            {t("budgets.export.ouvrir")}</button>
          {droits.peutSaisir && <button type="button" onClick={() => ouvrir({ nature: "saisie" })}>{t("budgets.saisie.ouvrir")}</button>}
          {droits.peutParametrer && <button type="button" onClick={() => ouvrir({ nature: "parametres" })}>{t("budgets.parametres.ouvrir")}</button>}
        </div>
      </div>
    </>
  );
}

/** Contenu de la page une fois l'exercice, la portée et les seuils lus. */
function Budgets({ references, droits }: { readonly references: ReferencesBudgets; readonly droits: Proprietes }) {
  const { t } = useTranslation();
  const [filtres, changer] = useFiltres(references);
  const consommation = useConsommation(filtres);
  const [modale, setModale] = useState<Modale | null>(null);
  const [annonce, setAnnonce] = useState("");
  const annoncer = (message: string) => {
    setAnnonce(message);
    setModale(null);
  };
  const donnees = consommation.data;
  const onglets = useOnglets(donnees, filtres, droits, { ouvrir: setModale, annoncer });
  return (
    <>
      <Barre references={references} filtres={filtres} changer={changer} consommation={donnees} droits={droits} ouvrir={setModale} />
      <p role="status" aria-live="polite" className="annonce">{annonce}</p>
      {consommation.isPending && <p role="status">{t("commun.chargement")}</p>}
      {consommation.isError && <AlerteErreur erreur={consommation.error} />}
      {donnees !== undefined && <Synthese consommation={donnees} peutSaisir={droits.peutSaisir} onSaisir={() => setModale({ nature: "saisie" })} />}
      <SectionPrevisionnel references={references} siteId={filtres.siteId} devise={donnees?.devise ?? "CAD"} peutSaisir={droits.peutSaisirPrevisionnel}
        onModifier={setModale} />
      <Onglets libelle={t("budgets.onglets")} onglets={onglets} />
      <ModaleOuverte modale={modale} references={references} filtres={filtres} droits={droits} annoncer={annoncer} ouvrir={setModale}
        onFermer={() => setModale(null)} />
    </>
  );
}

/** Budgets et information financière (VF-22, EF-51 à EF-53 ; maquette 18) : vue du conseiller, ou du prestataire limitée à ses sites. */
export function PageBudgets(droits: Proprietes) {
  const { t } = useTranslation();
  const references = useReferencesBudgets();
  return (
    <main>
      <h1>{t("budgets.titre")}</h1>
      <p>{t("budgets.explication")}</p>
      {references.isPending && <p role="status">{t("commun.chargement")}</p>}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.data !== undefined && <Budgets references={references.data} droits={droits} />}
    </main>
  );
}

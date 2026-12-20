import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerBudget, useReviserBudget } from "../../application/cas-utilisation/useBudgets";
import { MOIS_EXERCICE, type ReferencesBudgets } from "../../domaine/modele/Budgets";
import { repartir, sommeSaisie } from "../../domaine/regle/budgets";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { useFormatDevise } from "../composant/useFormatsControle";

/** Budget dont on saisit une nouvelle révision : ses montants courants sont repris. */
export interface BudgetARevoir {
  readonly id: string;
  readonly siteNom: string;
  readonly prestataireNom: string;
  readonly exercice: number;
  readonly montants: readonly number[];
  readonly version: number;
}

interface Proprietes {
  readonly references: ReferencesBudgets;
  readonly exercice: number;
  readonly siteId: string;
  readonly revision?: BudgetARevoir;
  readonly onEnregistre: (message: string) => void;
  readonly onFermer: () => void;
}

const CHAMPS_ENTETE = ["siteId", "prestataireId", "exercice", "montants", "du", "au"];

function useNomsDesMois(): readonly string[] {
  const { i18n } = useTranslation();
  const format = new Intl.DateTimeFormat(i18n.language, { month: "long", timeZone: "UTC" });
  return Array.from({ length: MOIS_EXERCICE }, (_, rang) => format.format(new Date(Date.UTC(2026, rang, 1))));
}

/** Un montant par mois, la répartition égale d'un montant annuel, et le total tenu à jour. */
function MontantsMensuels({ montants, onChanger, erreur }: { readonly montants: readonly string[]; readonly onChanger: (montants: readonly string[]) => void;
  readonly erreur: Error | null }) {
  const { t } = useTranslation();
  const id = useId();
  const mois = useNomsDesMois();
  const devise = useFormatDevise();
  const [annuel, setAnnuel] = useState("");
  const total = sommeSaisie(montants);
  const proposition = repartir(annuel);
  return (
    <fieldset className="ligne-facture">
      <legend>{t("budgets.saisie.montants")}</legend>
      <div className="chargement-commande">
        <div className="champ">
          <label htmlFor={`${id}-annuel`}>{t("budgets.saisie.annuel")}</label>
          <input id={`${id}-annuel`} value={annuel} inputMode="decimal" onChange={(evenement) => setAnnuel(evenement.currentTarget.value)} />
        </div>
        <button type="button" disabled={proposition === null} onClick={proposition === null ? undefined : () => onChanger(proposition)}>
          {t("budgets.saisie.repartir")}</button>
      </div>
      <div className="mois-budget">
        {mois.map((nom, rang) => {
          const champ = `montants[${String(rang)}]`;
          const code = codeDuChamp(erreur, champ);
          return (
            <div className="champ" key={nom}>
              <label htmlFor={`${id}-${String(rang)}`}>{nom}</label>
              <input id={`${id}-${String(rang)}`} value={montants[rang]} inputMode="decimal" aria-invalid={code !== undefined}
                aria-describedby={code === undefined ? undefined : `${id}-${String(rang)}-erreur`}
                onChange={(evenement) => onChanger(montants.map((valeur, autre) => (autre === rang ? evenement.currentTarget.value : valeur)))} />
              <ErreurDeChamp id={`${id}-${String(rang)}-erreur`} code={code} />
            </div>
          );
        })}
      </div>
      <p aria-live="polite">{total === null ? t("budgets.saisie.totalIncomplet") : t("budgets.saisie.total", { montant: devise(total, "CAD") })}</p>
    </fieldset>
  );
}

/** Liste de choix reliée à son erreur de champ (`aria-describedby`, `aria-invalid`). */
function ChampChoix({ nom, libelle, valeur, vide, options, erreur, onChoisir }: { readonly nom: string; readonly libelle: string; readonly valeur: string;
  readonly vide: string; readonly options: readonly { readonly id: string; readonly nom: string }[]; readonly erreur: Error | null;
  readonly onChoisir: (valeur: string) => void }) {
  const id = useId();
  const code = codeDuChamp(erreur, nom);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <select id={id} name={nom} value={valeur} aria-invalid={code !== undefined} aria-describedby={code === undefined ? undefined : `${id}-erreur`}
        onChange={(evenement) => onChoisir(evenement.currentTarget.value)}>
        <option value="">{vide}</option>
        {options.map((option) => <option key={option.id} value={option.id}>{option.nom}</option>)}
      </select>
      <ErreurDeChamp id={`${id}-erreur`} code={code} />
    </div>
  );
}

/** Site, prestataire et exercice d'un nouveau budget ; le prestataire affecté au site est proposé. */
function Entete({ references, exercice, siteId, erreur }: { readonly references: ReferencesBudgets; readonly exercice: number;
  readonly siteId: string; readonly erreur: Error | null }) {
  const { t } = useTranslation();
  const id = useId();
  const prestataireDe = (site: string) => references.sites.find((candidat) => candidat.id === site)?.prestataireId ?? "";
  const [site, setSite] = useState(siteId);
  const [prestataire, setPrestataire] = useState(prestataireDe(siteId));
  const choisirSite = (valeur: string) => {
    setSite(valeur);
    setPrestataire(prestataireDe(valeur));
  };
  const code = codeDuChamp(erreur, "exercice");
  return (
    <>
      <ChampChoix nom="siteId" libelle={t("budgets.saisie.site")} valeur={site} vide={t("budgets.saisie.choisirSite")} options={references.sites}
        erreur={erreur} onChoisir={choisirSite} />
      <ChampChoix nom="prestataireId" libelle={t("budgets.saisie.prestataire")} valeur={prestataire} vide={t("budgets.saisie.choisirPrestataire")}
        options={references.prestataires} erreur={erreur} onChoisir={setPrestataire} />
      <div className="champ">
        <label htmlFor={id}>{t("budgets.saisie.exercice")}</label>
        <input id={id} name="exercice" defaultValue={String(exercice)} inputMode="numeric" aria-invalid={code !== undefined}
          aria-describedby={code === undefined ? undefined : `${id}-erreur`} />
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
    </>
  );
}

/** Champ de date relié à son erreur et à son aide. */
function ChampDate({ nom, libelle, aide, erreur }: { readonly nom: string; readonly libelle: string; readonly aide: string; readonly erreur: Error | null }) {
  const id = useId();
  const code = codeDuChamp(erreur, nom);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <input id={id} name={nom} type="date" aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      <p id={`${id}-aide`} className="aide">{aide}</p>
      <ErreurDeChamp id={`${id}-erreur`} code={code} />
    </div>
  );
}

/** Période de service du prestataire dans l'exercice (ADR 0173) ; vide, celle de son affectation au site. */
function ChampsPeriode({ erreur }: { readonly erreur: Error | null }) {
  const { t } = useTranslation();
  return (
    <>
      <ChampDate nom="du" libelle={t("budgets.saisie.du")} aide={t("budgets.saisie.periodeAide")} erreur={erreur} />
      <ChampDate nom="au" libelle={t("budgets.saisie.au")} aide={t("budgets.saisie.periodeAide")} erreur={erreur} />
    </>
  );
}

/** Saisie d'un budget en brouillon, ou d'une nouvelle révision sur la version lue (`finance.budget.saisir`). */
export function ModaleSaisieBudget({ references, exercice, siteId, revision, onEnregistre, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerBudget();
  const revue = useReviserBudget();
  const [montants, setMontants] = useState<readonly string[]>(revision === undefined ? Array.from({ length: MOIS_EXERCICE }, () => "")
    : revision.montants.map((montant) => montant.toFixed(2)));
  const erreur = revision === undefined ? creation.error : revue.error;
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    if (revision !== undefined) {
      revue.mutate({ id: revision.id, montants, version: revision.version },
        { onSuccess: () => onEnregistre(t("budgets.annonce.revise", { site: revision.siteNom, exercice: revision.exercice })) });
      return;
    }
    const formulaire = new FormData(evenement.currentTarget);
    const texte = (nom: string) => valeurDuChamp(formulaire, nom);
    creation.mutate({ siteId: texte("siteId"), prestataireId: texte("prestataireId"), exercice: texte("exercice"), montants, du: texte("du"),
      au: texte("au") },
      { onSuccess: () => onEnregistre(t("budgets.annonce.cree", { exercice: texte("exercice") })) });
  };
  const titre = revision === undefined ? t("budgets.saisie.titre")
    : t("budgets.saisie.titreRevision", { site: revision.siteNom, exercice: revision.exercice });
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        {revision === undefined ? <><Entete references={references} exercice={exercice} siteId={siteId} erreur={erreur} />
          <ChampsPeriode erreur={erreur} /></>
          : <p>{t("budgets.saisie.prestataireDe", { prestataire: revision.prestataireNom })}</p>}
        <MontantsMensuels montants={montants} onChanger={setMontants} erreur={erreur} />
        <ErreursRestantes erreur={erreur} champs={(champ) => CHAMPS_ENTETE.includes(champ) || champ.startsWith("montants[")} />
        <ErreurDeChamp id="montants-erreur" code={codeDuChamp(erreur, "montants")} />
        <p>{t("budgets.saisie.brouillon")}</p>
        <div className="actions">
          <button type="submit" disabled={creation.isPending || revue.isPending}>{t("budgets.saisie.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}

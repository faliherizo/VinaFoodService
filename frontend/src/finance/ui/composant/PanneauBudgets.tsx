import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useListeBudgets } from "../../application/cas-utilisation/useBudgets";
import { ETATS_BUDGET, type Budget, type EtatBudget } from "../../domaine/modele/Budgets";
import { useFormatDevise, useFormatJour } from "./useFormatsControle";

/** Une ligne par budget : révision courante, révision approuvée, montant annuel ; à 390 px, une carte par budget. */
function TableauBudgets({ budgets, onOuvrir }: { readonly budgets: readonly Budget[]; readonly onOuvrir: (budget: Budget) => void }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  const jour = useFormatJour();
  const colonnes = { site: t("budgets.liste.colonne.site"), prestataire: t("budgets.liste.colonne.prestataire"),
    periode: t("budgets.liste.colonne.periode"), montant: t("budgets.liste.colonne.montant"), etat: t("budgets.liste.colonne.etat"), revision: t("budgets.liste.colonne.revision"),
    actions: t("budgets.liste.colonne.actions") };
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.onglet.budgets")}</caption>
      <thead><tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr></thead>
      <tbody>
        {budgets.map((budget) => (
          <tr key={budget.id}>
            <th scope="row" data-libelle={colonnes.site}>{budget.siteNom}</th>
            <td data-libelle={colonnes.prestataire}>{budget.prestataireNom}</td>
            <td data-libelle={colonnes.periode}>{t("budgets.periode", { du: jour(budget.periodeDu), au: jour(budget.periodeAu) })}</td>
            <td data-libelle={colonnes.montant} className="montant">{montant(budget.montantAnnuel, budget.devise)}</td>
            <td data-libelle={colonnes.etat}>{t(`budgets.etat.${budget.etat}`)}</td>
            <td data-libelle={colonnes.revision}>{budget.revisionApprouvee === null
              ? t("budgets.liste.revisionSeule", { revision: budget.revision })
              : t("budgets.liste.revisions", { revision: budget.revision, approuvee: budget.revisionApprouvee })}</td>
            <td data-libelle={colonnes.actions}>
              <button type="button" onClick={() => onOuvrir(budget)}>{t("budgets.liste.ouvrir", { site: budget.siteNom, exercice: budget.exercice })}</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Budgets de l'exercice (et du site filtré), filtrés par état, par page. */
export function PanneauBudgets({ exercice, siteId, onOuvrir }: { readonly exercice: number; readonly siteId: string;
  readonly onOuvrir: (budget: Budget) => void }) {
  const { t } = useTranslation();
  const id = useId();
  const [etat, setEtat] = useState<EtatBudget | "">("");
  const [page, setPage] = useState(1);
  const budgets = useListeBudgets({ exercice, siteId, etat }, page);
  const choisir = (valeur: string) => {
    setEtat(valeur as EtatBudget | "");
    setPage(1);
  };
  return (
    <>
      <div className="champ">
        <label htmlFor={id}>{t("budgets.liste.filtreEtat")}</label>
        <select id={id} value={etat} onChange={(evenement) => choisir(evenement.currentTarget.value)}>
          <option value="">{t("budgets.liste.tousEtats")}</option>
          {ETATS_BUDGET.map((valeur) => <option key={valeur} value={valeur}>{t(`budgets.etat.${valeur}`)}</option>)}
        </select>
      </div>
      {budgets.isPending && <p role="status">{t("commun.chargement")}</p>}
      {budgets.isError && <AlerteErreur erreur={budgets.error} />}
      {budgets.data?.elements.length === 0 && <p>{t("budgets.liste.vide")}</p>}
      {budgets.data !== undefined && budgets.data.elements.length > 0 && (
        <>
          <TableauBudgets budgets={budgets.data.elements} onOuvrir={onOuvrir} />
          <Pagination page={page} totalPages={budgets.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useEcritures } from "../../application/cas-utilisation/useBudgets";
import { NATURES_ECRITURE, type Ecriture, type NatureEcriture } from "../../domaine/modele/Budgets";
import { MontantConverti } from "./MontantConverti";
import { useFormatJour } from "./useFormatsControle";

/** Une ligne par écriture, la plus récente d'abord ; montant signé. */
function TableauEcritures({ ecritures }: { readonly ecritures: readonly Ecriture[] }) {
  const { t } = useTranslation();
  const jour = useFormatJour();
  const colonnes = { date: t("budgets.journal.colonne.date"), nature: t("budgets.journal.colonne.nature"), site: t("budgets.journal.colonne.site"),
    reference: t("budgets.journal.colonne.reference"), montant: t("budgets.journal.colonne.montant") };
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.onglet.journal")}</caption>
      <thead><tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr></thead>
      <tbody>
        {ecritures.map((ecriture) => (
          <tr key={ecriture.id}>
            <th scope="row" data-libelle={colonnes.date}>{jour(ecriture.date)}</th>
            <td data-libelle={colonnes.nature}>{t(`budgets.nature.${ecriture.nature}`)}</td>
            <td data-libelle={colonnes.site}>{ecriture.siteNom}</td>
            <td data-libelle={colonnes.reference}>
              <span className="valeur-principale">{ecriture.reference}</span>
              <span className="precision">{t(`budgets.imputations.source.${ecriture.source}`)}</span>
            </td>
            <td data-libelle={colonnes.montant} className="montant"><MontantConverti {...ecriture} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Journal immuable des écritures (EF-51) : engagements, comptes à payer, débours, charges internes, crédits et charges. */
export function PanneauJournal({ exercice, siteId }: { readonly exercice: number; readonly siteId: string }) {
  const { t } = useTranslation();
  const id = useId();
  const [nature, setNature] = useState<NatureEcriture | "">("");
  const [page, setPage] = useState(1);
  const ecritures = useEcritures({ exercice, siteId, nature }, page);
  const choisir = (valeur: string) => {
    setNature(valeur as NatureEcriture | "");
    setPage(1);
  };
  return (
    <>
      <div className="champ">
        <label htmlFor={id}>{t("budgets.journal.filtreNature")}</label>
        <select id={id} value={nature} onChange={(evenement) => choisir(evenement.currentTarget.value)}>
          <option value="">{t("budgets.journal.toutesNatures")}</option>
          {NATURES_ECRITURE.map((valeur) => <option key={valeur} value={valeur}>{t(`budgets.nature.${valeur}`)}</option>)}
        </select>
      </div>
      {ecritures.isPending && <p role="status">{t("commun.chargement")}</p>}
      {ecritures.isError && <AlerteErreur erreur={ecritures.error} />}
      {ecritures.data?.elements.length === 0 && <p>{t("budgets.journal.vide")}</p>}
      {ecritures.data !== undefined && ecritures.data.elements.length > 0 && (
        <>
          <TableauEcritures ecritures={ecritures.data.elements} />
          <Pagination page={page} totalPages={ecritures.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

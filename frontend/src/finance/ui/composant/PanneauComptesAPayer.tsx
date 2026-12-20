import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useComptesAPayer } from "../../application/cas-utilisation/useBudgets";
import type { CompteAPayer } from "../../domaine/modele/Budgets";
import { MontantConverti } from "./MontantConverti";
import { useFormatDevise, useFormatJour } from "./useFormatsControle";

interface Proprietes {
  readonly exercice: number;
  readonly siteId: string;
  /** Absent : la personne ne peut pas saisir de débours. */
  readonly onDebourser?: (compte: CompteAPayer) => void;
}

/** Une ligne par facture ; le débours n'est proposé que sur un solde positif. */
function TableauComptes({ comptes, onDebourser }: { readonly comptes: readonly CompteAPayer[]; readonly onDebourser: Proprietes["onDebourser"] }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  const jour = useFormatJour();
  const colonnes = { facture: t("budgets.comptes.colonne.facture"), fournisseur: t("budgets.comptes.colonne.fournisseur"),
    site: t("budgets.comptes.colonne.site"), montant: t("budgets.comptes.colonne.montant"), debourse: t("budgets.comptes.colonne.debourse"),
    solde: t("budgets.comptes.colonne.solde") };
  const actions = t("budgets.comptes.colonne.actions");
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.onglet.comptes")}</caption>
      <thead>
        <tr>
          {Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}
          {onDebourser !== undefined && <th scope="col">{actions}</th>}
        </tr>
      </thead>
      <tbody>
        {comptes.map((compte) => (
          <tr key={compte.factureId}>
            <th scope="row" data-libelle={colonnes.facture}>
              <span className="valeur-principale">{compte.numero}</span><span className="precision">{jour(compte.date)}</span>
            </th>
            <td data-libelle={colonnes.fournisseur}>{compte.fournisseurNom}</td>
            <td data-libelle={colonnes.site}>{compte.siteNom}</td>
            <td data-libelle={colonnes.montant} className="montant"><MontantConverti {...compte} /></td>
            <td data-libelle={colonnes.debourse} className="montant">{montant(compte.debourse, compte.devise)}</td>
            <td data-libelle={colonnes.solde} className="montant">{montant(compte.solde, compte.devise)}</td>
            {onDebourser !== undefined && (
              <td data-libelle={actions}>
                {compte.solde > 0 && <button type="button" onClick={() => onDebourser(compte)}>{t("budgets.comptes.debourser", { numero: compte.numero })}</button>}
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Comptes à payer (EF-51) : chaque facture, son montant, ce qui en a été déboursé et son solde, par page. */
export function PanneauComptesAPayer({ exercice, siteId, onDebourser }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const comptes = useComptesAPayer(exercice, siteId, page);
  return (
    <>
      {comptes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {comptes.isError && <AlerteErreur erreur={comptes.error} />}
      {comptes.data?.elements.length === 0 && <p>{t("budgets.comptes.vide")}</p>}
      {comptes.data !== undefined && comptes.data.elements.length > 0 && (
        <>
          <TableauComptes comptes={comptes.data.elements} onDebourser={onDebourser} />
          <Pagination page={page} totalPages={comptes.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useImputationsEnReprise, useRelancerImputation } from "../../application/cas-utilisation/useBudgets";
import { ETATS_IMPUTATION, type EtatImputation, type ImputationEnReprise } from "../../domaine/modele/Budgets";

/** Instant lisible dans la langue de l'interface (jour et heure). */
function useFormatInstant(): (instant: string) => string {
  const { i18n } = useTranslation();
  const format = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeStyle: "short" });
  return (instant: string) => format.format(new Date(instant));
}

/** Une ligne par imputation en échec ; seule une imputation abandonnée se relance. */
function TableauImputations({ imputations, onRelancer, enCours }: { readonly imputations: readonly ImputationEnReprise[];
  readonly onRelancer: (imputation: ImputationEnReprise) => void; readonly enCours: boolean }) {
  const { t } = useTranslation();
  const instant = useFormatInstant();
  const colonnes = { fait: t("budgets.imputations.colonne.fait"), etat: t("budgets.imputations.colonne.etat"),
    essais: t("budgets.imputations.colonne.essais"), prochain: t("budgets.imputations.colonne.prochain"),
    echec: t("budgets.imputations.colonne.echec"), actions: t("budgets.imputations.colonne.actions") };
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.onglet.imputations")}</caption>
      <thead><tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr></thead>
      <tbody>
        {imputations.map((imputation) => {
          const source = t(`budgets.imputations.source.${imputation.source}`);
          const fait = imputation.reference ?? source;
          return (
            <tr key={imputation.id}>
              <th scope="row" data-libelle={colonnes.fait}>
                <span className="valeur-principale">{fait}</span>
                <span className="precision">
                  {imputation.reference === null ? "" : `${source} · `}{t(`budgets.imputations.genre.${imputation.genre}`)} · {instant(imputation.consigneeLe)}
                </span>
              </th>
              <td data-libelle={colonnes.etat}>{t(`budgets.imputations.etat.${imputation.etat}`)}</td>
              <td data-libelle={colonnes.essais}>{imputation.essais}</td>
              <td data-libelle={colonnes.prochain}>{imputation.prochainEssai === null ? "—" : instant(imputation.prochainEssai)}</td>
              <td data-libelle={colonnes.echec}>{imputation.dernierCode}</td>
              <td data-libelle={colonnes.actions}>
                {imputation.etat === "ABANDONNEE" && (
                  <button type="button" disabled={enCours} onClick={() => onRelancer(imputation)}>
                    {t("budgets.imputations.relancer", { fait })}</button>
                )}
              </td>
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}

/**
 * Imputations budgétaires en reprise (VF-41, EF-51) : une imputation qui échoue n'est jamais perdue ; elle est reprise d'office à
 * intervalles croissants, puis abandonnée après six échecs et relançable ici (`finance.parametrer`).
 */
export function PanneauImputations({ onRelancee }: { readonly onRelancee: (message: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  const [etat, setEtat] = useState<EtatImputation | "">("");
  const [page, setPage] = useState(1);
  const imputations = useImputationsEnReprise(etat, page);
  const relance = useRelancerImputation();
  const choisir = (valeur: string) => {
    setEtat(valeur as EtatImputation | "");
    setPage(1);
  };
  const relancer = (imputation: ImputationEnReprise) => relance.mutate(imputation.id,
    { onSuccess: () => onRelancee(t("budgets.imputations.relancee")) });
  return (
    <>
      <p>{t("budgets.imputations.explication")}</p>
      <div className="champ">
        <label htmlFor={id}>{t("budgets.imputations.filtreEtat")}</label>
        <select id={id} value={etat} onChange={(evenement) => choisir(evenement.currentTarget.value)}>
          <option value="">{t("budgets.imputations.tousEtats")}</option>
          {ETATS_IMPUTATION.map((valeur) => <option key={valeur} value={valeur}>{t(`budgets.imputations.etat.${valeur}`)}</option>)}
        </select>
      </div>
      {relance.isError && <AlerteErreur erreur={relance.error} />}
      {imputations.isPending && <p role="status">{t("commun.chargement")}</p>}
      {imputations.isError && <AlerteErreur erreur={imputations.error} />}
      {imputations.data?.elements.length === 0 && <p>{t("budgets.imputations.vide")}</p>}
      {imputations.data !== undefined && imputations.data.elements.length > 0 && (
        <>
          <TableauImputations imputations={imputations.data.elements} onRelancer={relancer} enCours={relance.isPending} />
          <Pagination page={page} totalPages={imputations.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

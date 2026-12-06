import { useTranslation } from "react-i18next";
import { useRetirerSaisie } from "../../application/cas-utilisation/useSynchronisation";
import type { OperationLocale } from "../../domaine/modele/Synchronisation";
import { formaterInstant, saisiesRecentes } from "../../domaine/regle/synchronisation";

function Resultat({ operation }: { readonly operation: OperationLocale }) {
  const { t } = useTranslation();
  const retrait = useRetirerSaisie();
  if (operation.statut !== "REFUSEE") return <>{t(`synchronisation.statut.${operation.statut}`)}</>;
  return (
    <div className="resultat-refus">
      <span>{t("synchronisation.statut.REFUSEE")} : {t(`commun.erreur.${operation.code ?? "commun.erreur-interne"}`,
        { defaultValue: t("commun.erreur.commun.erreur-interne") })}</span>
      <button type="button" onClick={() => { retrait.mutate(operation.id); }}
        aria-label={t("synchronisation.saisies.retirerLibelle", { saisie: operation.designation })}>
        {t("synchronisation.saisies.retirer")}</button>
    </div>
  );
}

/** Saisies de la session (maquette 16) : heure, saisie, site, résultat écrit ; à 390 px, chaque ligne devient une carte. */
export function SaisiesSession({ operations, nomSite }: { readonly operations: readonly OperationLocale[];
  readonly nomSite: (siteId: string) => string }) {
  const { t, i18n } = useTranslation();
  if (operations.length === 0) return <p>{t("synchronisation.saisies.aucune")}</p>;
  const colonnes = ["heure", "saisie", "site", "resultat"].map((colonne) => t(`synchronisation.saisies.colonne.${colonne}`));
  return (
    <table className="tableau-saisies">
      <caption className="visuellement-masque">{t("synchronisation.saisies.titre")}</caption>
      <thead><tr>{colonnes.map((colonne) => <th key={colonne} scope="col">{colonne}</th>)}</tr></thead>
      <tbody>
        {saisiesRecentes(operations).map((operation) => (
          <tr key={operation.id}>
            <td data-libelle={colonnes[0]}>{formaterInstant(operation.saisieLe, i18n.language)}</td>
            <td data-libelle={colonnes[1]}>{operation.designation}</td>
            <td data-libelle={colonnes[2]}>{nomSite(operation.siteId)}</td>
            <td data-libelle={colonnes[3]}><Resultat operation={operation} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

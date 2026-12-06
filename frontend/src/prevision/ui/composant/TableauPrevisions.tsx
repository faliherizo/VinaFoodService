import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { LignePrevision, TypePrevision } from "../../domaine/modele/Prevision";
import { ecartSigne, libelleType } from "../../domaine/regle/prevision";

interface Proprietes {
  readonly lignes: readonly LignePrevision[];
  readonly repas: readonly TypePrevision[];
  readonly onPourquoi: (ligne: LignePrevision) => void;
  /** Affiche les quantités recommandées des mets de ce repas (VF-18). */
  readonly onQuantites: (ligne: LignePrevision) => void;
}

function LignePresence({ ligne, repas, onPourquoi, onQuantites }: { readonly ligne: LignePrevision } & Omit<Proprietes, "lignes">) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  const date = formaterDateCivile(ligne.jour, i18n.language);
  const nomRepas = libelleType(repas, ligne.typeRepasId, i18n.language);
  return (
    <tr>
      <th scope="row" data-libelle={t("previsions.colonne.date")}>{date}</th>
      <td data-libelle={t("previsions.colonne.repas")}>{nomRepas}</td>
      <td data-libelle={t("previsions.colonne.prevu")} className="nombre">{nombre(ligne.prevu)}</td>
      <td data-libelle={t("previsions.colonne.prevision")} className="nombre">
        {nombre(ligne.prevision)}{ligne.repli && <span className="mention"> {t("previsions.repliCourt")}</span>}
      </td>
      <td data-libelle={t("previsions.colonne.intervalle")} className="nombre">
        {t("previsions.intervalle", { minimum: nombre(ligne.minimum), maximum: nombre(ligne.maximum) })}
      </td>
      <td data-libelle={t("previsions.colonne.reel")} className="nombre">
        {ligne.reel === null ? t("previsions.nonSaisi") : nombre(ligne.reel)}
      </td>
      <td data-libelle={t("previsions.colonne.ecart")} className="nombre">
        {ligne.ecart === null ? t("previsions.nonSaisi") : ecartSigne(ligne.ecart, nombre)}
      </td>
      <td>
        <button type="button" onClick={() => onPourquoi(ligne)}
          aria-label={t("previsions.pourquoiDe", { repas: nomRepas, date })}>{t("previsions.pourquoi")}</button>
      </td>
      <td>
        <button type="button" onClick={() => onQuantites(ligne)}
          aria-label={t("quantites.voirDe", { repas: nomRepas, date })}>{t("quantites.voir")}</button>
      </td>
    </tr>
  );
}

/** Présences prévues (VF-16, CA-5) : prévu par les contingents, prévision et intervalle, réel et écart, explication par ligne. */
export function TableauPrevisions({ lignes, repas, onPourquoi, onQuantites }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-previsions">
      <caption>{t("previsions.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("previsions.colonne.date")}</th>
          <th scope="col">{t("previsions.colonne.repas")}</th>
          <th scope="col">{t("previsions.colonne.prevu")}</th>
          <th scope="col">{t("previsions.colonne.prevision")}</th>
          <th scope="col">{t("previsions.colonne.intervalle")}</th>
          <th scope="col">{t("previsions.colonne.reel")}</th>
          <th scope="col">{t("previsions.colonne.ecart")}</th>
          <th scope="col">{t("previsions.colonne.explication")}</th>
          <th scope="col">{t("quantites.colonne.quantites")}</th>
        </tr>
      </thead>
      <tbody>
        {lignes.map((ligne) => (
          <LignePresence key={`${ligne.jour}-${ligne.typeRepasId}`} ligne={ligne} repas={repas} onPourquoi={onPourquoi}
            onQuantites={onQuantites} />
        ))}
      </tbody>
    </table>
  );
}

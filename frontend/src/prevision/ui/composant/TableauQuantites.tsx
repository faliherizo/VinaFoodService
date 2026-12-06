import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { MetsRecommande, QuantiteRecommandee } from "../../domaine/modele/Quantites";
import { formaterPourcentage } from "../../domaine/regle/popularite";

interface Proprietes {
  readonly mets: readonly MetsRecommande[];
  readonly legende: string;
  readonly onPourquoi: (nomMets: string, quantite: QuantiteRecommandee) => void;
}

type Traduction = ReturnType<typeof useTranslation>["t"];

/** Nom du mets, ou la mention d'un mets que le bottin ne connaît plus (aucune version active). */
function nomDuMets(mets: MetsRecommande, t: Traduction): string {
  return mets.nom ?? t("quantites.metsInconnu");
}

function LigneMets({ mets, onPourquoi }: { readonly mets: MetsRecommande } & Pick<Proprietes, "onPourquoi">) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  const nom = nomDuMets(mets, t);
  const quantite = mets.quantite;
  return (
    <tr>
      <th scope="row" data-libelle={t("quantites.colonne.mets")}>
        {nom}{!mets.auMenu && <span className="mention"> {t("quantites.horsMenu")}</span>}
      </th>
      <td data-libelle={t("quantites.colonne.part")} className="nombre">
        {quantite === null ? t("quantites.sansValeur") : formaterPourcentage(quantite.part, i18n.language)}
      </td>
      <td data-libelle={t("quantites.colonne.recommande")} className="nombre">
        {quantite === null ? t("quantites.sansValeur") : t("quantites.portions", { count: quantite.portions, nombre: nombre(quantite.portions) })}
        {quantite?.repli === true && <span className="mention"> {t("quantites.repliCourt")}</span>}
      </td>
      <td data-libelle={t("quantites.colonne.intervalle")} className="nombre">
        {quantite === null ? t("quantites.sansValeur")
          : t("quantites.intervalle", { minimum: nombre(quantite.minimum), maximum: nombre(quantite.maximum) })}
      </td>
      <td>
        {quantite === null ? t("quantites.aucuneQuantite") : (
          <button type="button" onClick={() => onPourquoi(nom, quantite)} aria-label={t("quantites.pourquoiDe", { mets: nom })}>
            {t("quantites.pourquoi")}
          </button>
        )}
      </td>
    </tr>
  );
}

/** Quantités recommandées des mets d'un repas (VF-18, EF-25) : part du mets, portions, intervalle et explication par mets. */
export function TableauQuantites({ mets, legende, onPourquoi }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-previsions">
      <caption>{legende}</caption>
      <thead>
        <tr>
          <th scope="col">{t("quantites.colonne.mets")}</th>
          <th scope="col">{t("quantites.colonne.part")}</th>
          <th scope="col">{t("quantites.colonne.recommande")}</th>
          <th scope="col">{t("quantites.colonne.intervalle")}</th>
          <th scope="col">{t("quantites.colonne.explication")}</th>
        </tr>
      </thead>
      <tbody>
        {mets.map((ligne) => <LigneMets key={ligne.recetteId} mets={ligne} onPourquoi={onPourquoi} />)}
      </tbody>
    </table>
  );
}

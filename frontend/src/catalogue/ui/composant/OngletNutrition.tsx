import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { References, ValeursNutritives } from "../../domaine/modele/Denree";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly valeurs: ValeursNutritives | null;
  readonly references: References;
}

/** Onglet « Valeurs nutritives » (EF-30) : base, puis nutriment, quantité et % de la valeur quotidienne calculé par le serveur. */
export function OngletNutrition({ valeurs, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  if (valeurs === null) return <p>{t("catalogue.nutrition.aucune")}</p>;
  const base = valeurs.portion === null ? t("catalogue.nutrition.baseValeur.CENT_GRAMMES")
    : t("catalogue.nutrition.parPortion", { valeur: formaterNombre(valeurs.portion.valeur, i18n.language),
      unite: libelleReference(references.unites, valeurs.portion.uniteId, i18n.language) });
  return (
    <>
      <p>{t("catalogue.nutrition.resumeBase", { base, reference: t(`catalogue.nutrition.reference.${valeurs.reference}`,
        { defaultValue: valeurs.reference }) })}</p>
      <table>
        <caption>{t("catalogue.nutrition.tableau")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("catalogue.nutrition.colonne.nutriment")}</th>
            <th scope="col">{t("catalogue.nutrition.colonne.quantite")}</th>
            <th scope="col">{t("catalogue.nutrition.colonne.valeurQuotidienne")}</th>
          </tr>
        </thead>
        <tbody>
          {valeurs.nutriments.map((valeur) => (
            <tr key={valeur.nutriment}>
              <th scope="row">{t(`catalogue.nutriment.${valeur.nutriment}`, { defaultValue: valeur.nutriment })}</th>
              <td>{`${formaterNombre(valeur.quantite, i18n.language)} ${t(`catalogue.uniteNutriment.${valeur.unite}`, { defaultValue: valeur.unite })}`}</td>
              <td>{valeur.pourcentageValeurQuotidienne === null ? t("catalogue.nutrition.sansValeurQuotidienne")
                : t("catalogue.nutrition.pourcentage", { valeur: formaterNombre(valeur.pourcentageValeurQuotidienne, i18n.language) })}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}

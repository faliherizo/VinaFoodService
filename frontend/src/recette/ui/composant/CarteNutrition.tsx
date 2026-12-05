import { useTranslation } from "react-i18next";
import { formaterListe, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useNutritionVersion } from "../../application/cas-utilisation/useNutrition";
import type { IngredientExclu, NutrimentRecette, NutritionVersion } from "../../domaine/modele/Nutrition";
import type { Substitutions } from "../../domaine/modele/Recette";

interface Proprietes {
  readonly recetteId: string;
  readonly numero: number;
  /** Composantes choisies (EF-02) : la valeur suit la variante lue. */
  readonly substitutions: Substitutions;
  /** Ouvre la désignation de l'unité « gramme », pour qui détient recette.approuver ; `null` : sans commande. */
  readonly onDesigner: (() => void) | null;
}

/** « 210 kcal » puis, si le nutriment est partiel, « Incomplet : manque Farine » écrit (jamais la couleur seule). */
function LigneNutriment({ nutriment }: { readonly nutriment: NutrimentRecette }) {
  const { t, i18n } = useTranslation();
  const unite = t(`catalogue.uniteNutriment.${nutriment.unite}`, { defaultValue: nutriment.unite });
  return (
    <tr>
      <th scope="row">{t(`catalogue.nutriment.${nutriment.nutriment}`, { defaultValue: nutriment.nutriment })}</th>
      <td className="nombre">
        {`${formaterNombre(nutriment.arrondie, i18n.language)} ${unite}`}
        {!nutriment.estComplet && <span className="detail-ligne">{t("recette.nutrition.incomplet",
          { denrees: formaterListe(nutriment.denreesManquantes, i18n.language) })}</span>}
      </td>
      <td className="nombre">{nutriment.pourcentageValeurQuotidienne === null ? t("catalogue.nutrition.sansValeurQuotidienne")
        : t("catalogue.nutrition.pourcentage", { valeur: formaterNombre(nutriment.pourcentageValeurQuotidienne, i18n.language) })}</td>
    </tr>
  );
}

function Exclus({ exclus }: { readonly exclus: readonly IngredientExclu[] }) {
  const { t } = useTranslation();
  if (exclus.length === 0) return null;
  return (
    <>
      <h3>{t("recette.nutrition.exclus")}</h3>
      <ul className="liste-recette">
        {exclus.map((exclu) => <li key={exclu.rang}>{t(`recette.nutrition.cause.${exclu.cause}`, { nom: exclu.nom })}</li>)}
      </ul>
    </>
  );
}

function TableauNutrition({ nutrition }: { readonly nutrition: NutritionVersion }) {
  const { t } = useTranslation();
  const norme = (code: string) => t(`catalogue.nutrition.reference.${code}`, { defaultValue: code });
  if (nutrition.nutriments.length === 0) return <><p>{t("recette.nutrition.aucunNutriment")}</p><Exclus exclus={nutrition.exclus} /></>;
  return (
    <>
      <table className="tableau-nutrition">
        <caption>{t("recette.nutrition.parPortion", { portions: nutrition.portionsBase })}</caption>
        <thead>
          <tr>
            <th scope="col">{t("catalogue.nutrition.colonne.nutriment")}</th>
            <th scope="col">{t("catalogue.nutrition.colonne.quantite")}</th>
            <th scope="col">{t("catalogue.nutrition.colonne.valeurQuotidienne")}</th>
          </tr>
        </thead>
        <tbody>{nutrition.nutriments.map((nutriment) => <LigneNutriment key={nutriment.nutriment} nutriment={nutriment} />)}</tbody>
      </table>
      <Exclus exclus={nutrition.exclus} />
      <p className="detail-ligne">{t("recette.nutrition.normes", { arrondi: norme(nutrition.arrondi),
        valeursQuotidiennes: norme(nutrition.valeursQuotidiennes) })}</p>
    </>
  );
}

function UniteNonDesignee({ onDesigner }: { readonly onDesigner: (() => void) | null }) {
  const { t } = useTranslation();
  return (
    <>
      <p>{t(onDesigner === null ? "recette.nutrition.nonDesigneeLecture" : "recette.nutrition.nonDesignee")}</p>
      {onDesigner !== null && <button type="button" className="commande-nutrition" onClick={onDesigner}>
        {t("recette.nutrition.designer")}</button>}
    </>
  );
}

/**
 * Valeur nutritive par portion (VF-05b, EF-30, CA-9) : calculée par le serveur sur la variante choisie, arrondie pour l'étiquette,
 * avec le % de la valeur quotidienne ; ce qui manque est écrit, jamais compté à 0 (ADR 0118).
 */
export function CarteNutrition({ recetteId, numero, substitutions, onDesigner }: Proprietes) {
  const { t } = useTranslation();
  const nutrition = useNutritionVersion(recetteId, numero, substitutions);
  return (
    <section aria-labelledby="titre-nutrition" className="carte-nutrition">
      <h2 id="titre-nutrition">{t("recette.nutrition.titre")}</h2>
      {nutrition.isPending && <p role="status">{t("commun.chargement")}</p>}
      {nutrition.isError && <AlerteErreur erreur={nutrition.error} />}
      {nutrition.isSuccess && (nutrition.data.uniteMasseDesignee ? <TableauNutrition nutrition={nutrition.data} />
        : <UniteNonDesignee onDesigner={onDesigner} />)}
    </section>
  );
}

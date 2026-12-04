import { useTranslation } from "react-i18next";
import { ChampFormulaire } from "../../../commun/ui/composant/ChampFormulaire";
import { NUTRIMENTS, UNITE_NUTRIMENT, type Denree } from "../../domaine/modele/Denree";
import { ErreurDeGroupe } from "./ErreurDeGroupe";

/** Préfixe des champs de quantité : `nutriment:<code>`. */
export const PREFIXE_NUTRIMENT = "nutriment:";

interface Proprietes {
  readonly denree: Denree;
  readonly erreur: unknown;
}

/** Quantité déclarée d'un nutriment, en texte saisissable ; vide s'il n'est pas déclaré. */
function quantiteDeclaree(denree: Denree, nutriment: string): string {
  const valeur = denree.valeursNutritives?.nutriments.find((declaree) => declaree.nutriment === nutriment);
  return valeur === undefined ? "" : String(valeur.quantite);
}

/** Une quantité par nutriment du tableau de la valeur nutritive, dans son ordre et avec son unité. */
export function ChampsNutriments({ denree, erreur }: Proprietes) {
  const { t } = useTranslation();
  return (
    <fieldset>
      <legend>{t("catalogue.nutrition.nutriments")}</legend>
      <ErreurDeGroupe erreur={erreur} champ="nutriments" />
      {NUTRIMENTS.map((nutriment) => (
        <ChampFormulaire key={nutriment} nom={`${PREFIXE_NUTRIMENT}${nutriment}`} type="number" valeurInitiale={quantiteDeclaree(denree, nutriment)}
          libelle={t("catalogue.nutrition.libelleNutriment", { nutriment: t(`catalogue.nutriment.${nutriment}`),
            unite: t(`catalogue.uniteNutriment.${UNITE_NUTRIMENT[nutriment]}`) })} erreur={erreur} />
      ))}
    </fieldset>
  );
}

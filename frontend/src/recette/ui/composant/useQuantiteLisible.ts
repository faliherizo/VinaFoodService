import { useTranslation } from "react-i18next";
import type { Reference } from "../../domaine/modele/Recette";
import { formaterQuantite } from "../../domaine/regle/formatage";
import { libelleReference } from "../../domaine/regle/references";

/** Quantité et unité lisibles dans la langue de l'interface (« 7 400 ml », « 22,2 kg »). */
export function useQuantiteLisible(unites: readonly Reference[]): (valeur: number, uniteId: string) => string {
  const { t, i18n } = useTranslation();
  return (valeur, uniteId) => t("recette.ingredients.quantite", { quantite: formaterQuantite(valeur, i18n.language),
    unite: libelleReference(unites, uniteId, i18n.language) });
}

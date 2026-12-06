import { useTranslation } from "react-i18next";
import type { Reference } from "../../domaine/modele/Inventaire";
import { formaterQuantite } from "../../domaine/regle/quantites";
import { libelleReference } from "../../domaine/regle/references";

/** Quantité suivie du libellé de son unité dans la langue (« 12,5 kg ») ; `signee` : signe écrit (un écart, un mouvement). */
export function useQuantiteAvecUnite(unites: readonly Reference[]): (quantite: number, uniteId: string, signee?: boolean) => string {
  const { i18n } = useTranslation();
  return (quantite, uniteId, signee = false) =>
    `${formaterQuantite(quantite, i18n.language, signee)} ${libelleReference(unites, uniteId, i18n.language)}`;
}

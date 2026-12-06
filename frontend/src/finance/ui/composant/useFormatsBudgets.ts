import { useTranslation } from "react-i18next";
import type { StatutBudget } from "../../domaine/modele/Budgets";
import { sensEcart } from "../../domaine/regle/budgets";

/** Pourcentage écrit selon la langue, une décimale au plus (la valeur est déjà en pourcentage). */
export function useFormatPourcentage(): (valeur: number) => string {
  const { i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { style: "percent", maximumFractionDigits: 1 });
  return (valeur: number) => format.format(valeur / 100);
}

/** Pastille d'écart : l'écart signé et le statut écrits, jamais par la seule couleur (1.4.1). */
export function usePastilleEcart(): (ecart: number | null, statut: StatutBudget) => string {
  const { t } = useTranslation();
  const pourcentage = useFormatPourcentage();
  return (ecart: number | null, statut: StatutBudget) => {
    const statutEcrit = t(`budgets.statut.${statut}`);
    const sens = sensEcart(ecart);
    if (ecart === null || sens === "aucun") return statutEcrit;
    return t(`budgets.ecart.${sens}`, { valeur: pourcentage(Math.abs(ecart)), statut: statutEcrit });
  };
}

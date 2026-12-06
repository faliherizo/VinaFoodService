import { useTranslation } from "react-i18next";
import type { ValeurReference } from "../../domaine/modele/Finance";
import { libelleReference } from "../../domaine/regle/transferts";

/** Montant en dollars canadiens, écrit selon la langue. */
export function useFormatMontant(): (montant: number) => string {
  const { i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { style: "currency", currency: "CAD" });
  return (montant: number) => format.format(montant);
}

/** Quantité suivie de son unité ; un mets sans unité se compte en portions. */
export function useFormatQuantite(unites: readonly ValeurReference[]): (quantite: number, uniteId: string | null) => string {
  const { t, i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 3 });
  return (quantite: number, uniteId: string | null) => {
    const unite = uniteId === null ? t("finance.portions") : libelleReference(unites, uniteId, i18n.language);
    return `${format.format(quantite)} ${unite}`.trim();
  };
}

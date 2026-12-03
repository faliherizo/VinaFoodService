import { useTranslation } from "react-i18next";

/** Montant en dollars canadiens, écrit selon la langue de l'interface (MT-10 c). */
export function useFormatMontant(): (montant: number) => string {
  const { i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { style: "currency", currency: "CAD" });
  return (montant: number) => format.format(montant);
}

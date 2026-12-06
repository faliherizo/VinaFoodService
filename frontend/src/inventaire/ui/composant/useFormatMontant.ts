import { useTranslation } from "react-i18next";

/** Montant en dollars canadiens, écrit selon la langue ; `signe` : le signe est toujours écrit, sauf pour zéro (un écart, un mouvement). */
export function useFormatMontant(): (montant: number, signe?: boolean) => string {
  const { i18n } = useTranslation();
  const simple = new Intl.NumberFormat(i18n.language, { style: "currency", currency: "CAD" });
  const signee = new Intl.NumberFormat(i18n.language, { style: "currency", currency: "CAD", signDisplay: "exceptZero" });
  return (montant: number, signe = false) => (signe ? signee : simple).format(montant);
}

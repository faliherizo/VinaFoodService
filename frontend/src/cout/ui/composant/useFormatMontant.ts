import { useTranslation } from "react-i18next";
import { formaterMontant } from "../../../commun/domaine/regle/formatsLocaux";

/** Montant dans la devise donnée (code ISO 4217 ; la devise de tenue du tenant, VF-88), écrit selon la langue. */
export function useFormatMontant(devise: string): (montant: number) => string {
  const { i18n } = useTranslation();
  return (montant: number) => formaterMontant(montant, devise, i18n.language);
}

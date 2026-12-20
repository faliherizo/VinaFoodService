import { useTranslation } from "react-i18next";
import type { Conversion } from "../../domaine/modele/Budgets";
import { useFormatDevise, useFormatJour } from "./useFormatsControle";

/** Montant en devise de tenue et, pour une pièce en devise étrangère, son montant d'origine et le taux appliqué (VF-44, ADR 0172). */
export function MontantConverti({ montant, devise, conversion }: { readonly montant: number; readonly devise: string;
  readonly conversion: Conversion | null }) {
  const { t, i18n } = useTranslation();
  const format = useFormatDevise();
  const jour = useFormatJour();
  if (conversion === null) return <>{format(montant, devise)}</>;
  const taux = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 10 }).format(conversion.taux);
  return (
    <>
      <span className="valeur-principale">{format(montant, devise)}</span>
      <span className="precision">{t("budgets.devises.origine", { montant: format(conversion.montant, conversion.devise), taux,
        date: jour(conversion.dateEffet) })}</span>
    </>
  );
}

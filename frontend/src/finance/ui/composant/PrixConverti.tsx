import { useTranslation } from "react-i18next";
import type { LigneControlee } from "../../domaine/modele/ControlePrix";
import { useFormatDevise } from "./useFormatsControle";

/** Prix facturé dans la devise de tenue et, pour une facture étrangère, son prix d'origine et le taux appliqué (VF-44, ADR 0172). */
export function PrixConverti({ ligne }: { readonly ligne: Pick<LigneControlee, "prixFacture" | "devise" | "conversion" | "prixOrigine"> }) {
  const { t, i18n } = useTranslation();
  const devise = useFormatDevise();
  const { conversion, prixOrigine } = ligne;
  if (conversion === null || prixOrigine === null) return <>{devise(ligne.prixFacture, ligne.devise)}</>;
  const taux = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 10 }).format(conversion.taux);
  return (
    <>
      <span className="valeur-principale">{devise(ligne.prixFacture, ligne.devise)}</span>
      <span className="precision">{t("controlePrix.prixOrigine", { prix: devise(prixOrigine, conversion.devise), taux })}</span>
    </>
  );
}

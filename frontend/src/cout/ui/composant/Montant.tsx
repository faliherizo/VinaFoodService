import { useTranslation } from "react-i18next";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly valeur: number;
  /** Devise de tenue du tenant, portée par le coût (VF-44, VF-88). */
  readonly devise: string;
  /** Coût partiel : le montant est un minimum, écrit « ≥ » à l'écran et « au moins » dans le nom accessible (maquette 07). */
  readonly estMinimum?: boolean;
}

/** Montant dans la devise de tenue selon la langue ; un minimum ne se lit jamais comme un coût complet. */
export function Montant({ valeur, devise, estMinimum = false }: Proprietes) {
  const { t } = useTranslation();
  const formater = useFormatMontant(devise);
  if (!estMinimum) return <>{formater(valeur)}</>;
  return (
    <>
      <span aria-hidden="true">{t("cout.auMoinsSymbole")} </span>
      <span className="visuellement-masque">{t("cout.auMoins")} </span>
      {formater(valeur)}
    </>
  );
}

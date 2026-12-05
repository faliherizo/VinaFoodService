import { useTranslation } from "react-i18next";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly valeur: number;
  /** Coût partiel : le montant est un minimum, écrit « ≥ » à l'écran et « au moins » dans le nom accessible (maquette 07). */
  readonly estMinimum?: boolean;
}

/** Montant en dollars canadiens selon la langue ; un minimum ne se lit jamais comme un coût complet. */
export function Montant({ valeur, estMinimum = false }: Proprietes) {
  const { t } = useTranslation();
  const formater = useFormatMontant();
  if (!estMinimum) return <>{formater(valeur)}</>;
  return (
    <>
      <span aria-hidden="true">≥ </span>
      <span className="visuellement-masque">{t("cout.auMoins")} </span>
      {formater(valeur)}
    </>
  );
}

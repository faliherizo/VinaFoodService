import { useTranslation } from "react-i18next";
import { formaterMontant } from "../../../commun/domaine/regle/formatsLocaux";

interface Proprietes {
  readonly valeur: number;
  /** Devise de tenue du tenant (VF-44). */
  readonly devise: string;
  /** Coût partiel : le montant est un minimum, écrit « ≥ » à l'écran et « au moins » dans le nom accessible. */
  readonly estMinimum: boolean;
}

/** Montant dans la devise de tenue, selon la langue ; un minimum ne se lit jamais comme un coût complet. */
export function MontantCout({ valeur, devise, estMinimum }: Proprietes) {
  const { t, i18n } = useTranslation();
  const montant = formaterMontant(valeur, devise, i18n.language);
  if (!estMinimum) return <>{montant}</>;
  return (
    <>
      <span aria-hidden="true">{t("recette.cout.auMoinsSymbole")} </span>
      <span className="visuellement-masque">{t("recette.cout.auMoins")} </span>
      {montant}
    </>
  );
}

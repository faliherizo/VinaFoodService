import { useTranslation } from "react-i18next";

interface Proprietes {
  readonly effetDu: string;
  readonly effetAu: string | null;
}

/** Période d'effet lisible : « Depuis le … » ou « Du … jusqu'au … (exclu) ». */
export function PeriodeEffet({ effetDu, effetAu }: Proprietes) {
  const { t } = useTranslation();
  return <>{effetAu === null ? t("referentiel.periode.depuis", { debut: effetDu })
    : t("referentiel.periode.bornee", { debut: effetDu, fin: effetAu })}</>;
}

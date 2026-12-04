import { useTranslation } from "react-i18next";
import { useRelevesLicences } from "../../application/cas-utilisation/useRelevesLicences";
import { TOUS_LES_JOURS } from "../../domaine/modele/Licences";
import { DernierReleve } from "../composant/DernierReleve";
import { SectionRelevesLicences } from "../composant/SectionRelevesLicences";
import { useConsultationReleves } from "../composant/useConsultationReleves";

/**
 * Licences et utilisation (VF-32, ENF-16, ADR 0114) : dernier relevé quotidien du tenant, puis son historique. Lecture seule, sous
 * `licences.lire` (fonction administrative).
 */
export function PageLicences() {
  const { t } = useTranslation();
  const recents = useRelevesLicences(TOUS_LES_JOURS, 1);
  const consultation = useConsultationReleves();
  const releves = useRelevesLicences(consultation.criteres, consultation.page);
  return (
    <main>
      <h1>{t("licences.titre")}</h1>
      <p>{t("licences.objet")}</p>
      <DernierReleve releve={recents.data?.elements[0]} />
      <SectionRelevesLicences consultation={consultation} releves={releves} />
    </main>
  );
}

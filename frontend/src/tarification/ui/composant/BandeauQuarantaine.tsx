import { useTranslation } from "react-i18next";
import type { ResumeQuarantaine } from "../../domaine/modele/Tarification";

interface Proprietes {
  readonly resume: ResumeQuarantaine;
  readonly onExaminer: () => void;
}

/**
 * Bandeau « Attention » (maquette 05) quand des lignes attendent un examen ou que des listes ont été rejetées : un prix suspect
 * n'entre dans aucun coût avant d'être examiné. Rien n'est affiché sinon.
 */
export function BandeauQuarantaine({ resume, onExaminer }: Proprietes) {
  const { t } = useTranslation();
  if (resume.lignesEnQuarantaine === 0 && resume.listesRejetees === 0) return null;
  return (
    <div className="avertissement actions bandeau-quarantaine">
      <p>
        <strong>{t("tarification.bandeau.titre", { count: resume.lignesEnQuarantaine })}</strong>{" "}
        {t("tarification.bandeau.detail", { examen: resume.listesEnExamen, rejetees: resume.listesRejetees })}
      </p>
      <button type="button" onClick={onExaminer}>{t("tarification.bandeau.examiner")}</button>
    </div>
  );
}

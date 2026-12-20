import { useTranslation } from "react-i18next";
import type { Consultation } from "../../domaine/modele/Preuves";

/** Consultations sensibles, de la plus récente à la plus ancienne : moment, acteur, nature, motif, personne (identifiant interne). */
export function TableauConsultations({ consultations }: { readonly consultations: readonly Consultation[] }) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  return (
    <table>
      <caption>{t("audit.consultations.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("audit.journal.moment")}</th>
          <th scope="col">{t("audit.journal.acteur")}</th>
          <th scope="col">{t("audit.consultations.nature")}</th>
          <th scope="col">{t("audit.consultations.motif")}</th>
          <th scope="col">{t("audit.consultations.personne")}</th>
        </tr>
      </thead>
      <tbody>
        {consultations.map((consultation) => (
          <tr key={consultation.id}>
            <td>{moment.format(new Date(consultation.horodatage))}</td>
            <td>{consultation.acteur}</td>
            <td>{t(`audit.consultations.natures.${consultation.nature}`, { defaultValue: consultation.nature })}</td>
            <td>{consultation.motif ?? "—"}</td>
            <td><code>{consultation.personne}</code></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

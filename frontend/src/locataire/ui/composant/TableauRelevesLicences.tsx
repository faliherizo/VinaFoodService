import { useTranslation } from "react-i18next";
import type { ReleveLicences } from "../../domaine/modele/Licences";

/** Relevés quotidiens, du plus récent au plus ancien : alternative textuelle de la série (1.1.1, 1.4.1). */
export function TableauRelevesLicences({ releves }: { readonly releves: readonly ReleveLicences[] }) {
  const { t, i18n } = useTranslation();
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeZone: "UTC" });
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  const nombre = new Intl.NumberFormat(i18n.language);
  return (
    <table>
      <caption>{t("licences.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("licences.colonne.jour")}</th>
          <th scope="col">{t("licences.colonne.utilisateurs")}</th>
          <th scope="col">{t("licences.colonne.sites")}</th>
          <th scope="col">{t("licences.colonne.releveLe")}</th>
        </tr>
      </thead>
      <tbody>
        {releves.map((releve) => (
          <tr key={releve.jour}>
            <th scope="row">{jour.format(new Date(`${releve.jour}T00:00:00Z`))}</th>
            <td>{nombre.format(releve.utilisateursActifs)}</td>
            <td>{nombre.format(releve.sitesActifs)}</td>
            <td>{moment.format(new Date(releve.releveLe))}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

import { useTranslation } from "react-i18next";
import type { ExportConsigne } from "../../domaine/modele/Export";

/** Exports complets consignés, du plus récent au plus ancien : moment, acteur, motif. */
export function RegistreExports({ exports }: { readonly exports: readonly ExportConsigne[] }) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  return (
    <table>
      <caption>{t("portabilite.registre.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("portabilite.registre.demandeeLe")}</th>
          <th scope="col">{t("portabilite.registre.acteur")}</th>
          <th scope="col">{t("portabilite.registre.motif")}</th>
        </tr>
      </thead>
      <tbody>
        {exports.map((consigne) => (
          <tr key={consigne.id}>
            <td>{moment.format(new Date(consigne.demandeeLe))}</td>
            <td>{consigne.acteur}</td>
            <td>{consigne.motif}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

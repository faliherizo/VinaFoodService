import { useTranslation } from "react-i18next";
import type { EntreeJournal } from "../../domaine/modele/Journal";

interface Proprietes {
  readonly entrees: readonly EntreeJournal[];
  readonly onVersions: (entree: EntreeJournal) => void;
}

/** Entrées du journal, de la plus récente à la plus ancienne : rang, moment, acteur, domaine, objet et version. */
export function TableauJournal({ entrees, onVersions }: Proprietes) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  return (
    <table>
      <caption>{t("audit.journal.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("audit.journal.rang")}</th>
          <th scope="col">{t("audit.journal.moment")}</th>
          <th scope="col">{t("audit.journal.acteur")}</th>
          <th scope="col">{t("audit.journal.domaine")}</th>
          <th scope="col">{t("audit.journal.objetVersion")}</th>
          <th scope="col">{t("audit.journal.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {entrees.map((entree) => (
          <tr key={entree.rang}>
            <th scope="row">{entree.rang}</th>
            <td>{moment.format(new Date(entree.horodatage))}</td>
            <td>{entree.acteur}</td>
            <td>{entree.domaine}</td>
            <td>{t("audit.journal.versionDe", { objet: entree.objet, version: entree.version })}</td>
            <td>
              <button type="button" onClick={() => { onVersions(entree); }}>{t("audit.journal.voirVersions", { rang: entree.rang })}</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

import type { Anomalie } from "../../domaine/modele/Anomalie";
import type { FormatsAnomalies } from "./useFormatsAnomalies";

interface Proprietes {
  readonly anomalies: readonly Anomalie[];
  readonly formats: FormatsAnomalies;
  readonly onExaminer: (anomalie: Anomalie) => void;
}

/**
 * Anomalies de la page (gravité et type, donnée, site, jour concerné, état) ; type et état écrits dans des pastilles (1.4.1), jour
 * complet dans le texte ; sous 36 rem, chaque ligne devient une carte libellée (1.4.10).
 */
export function TableauAnomalies({ anomalies, formats, onExaminer }: Proprietes) {
  const { t } = formats;
  return (
    <table className="tableau-empile tableau-anomalies">
      <caption>{t("pilotage.anomalies.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("pilotage.anomalies.colonne.type")}</th>
          <th scope="col">{t("pilotage.anomalies.colonne.objet")}</th>
          <th scope="col">{t("pilotage.anomalies.colonne.site")}</th>
          <th scope="col">{t("pilotage.anomalies.colonne.jour")}</th>
          <th scope="col">{t("pilotage.anomalies.colonne.etat")}</th>
          <th scope="col">{t("pilotage.anomalies.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {anomalies.map((anomalie) => (
          <tr key={anomalie.cle}>
            <th scope="row">
              <span className="pastille">{t(`pilotage.alertes.gravite.${anomalie.gravite}`)} · {t(`pilotage.anomalies.type.${anomalie.type}`)}</span>
            </th>
            <td data-libelle={t("pilotage.anomalies.colonne.objet")}>{anomalie.nomObjet}</td>
            <td data-libelle={t("pilotage.anomalies.colonne.site")}>{anomalie.nomSite}</td>
            <td data-libelle={t("pilotage.anomalies.colonne.jour")}>{formats.date(anomalie.jour)}</td>
            <td data-libelle={t("pilotage.anomalies.colonne.etat")}><span className="pastille">{t(`pilotage.anomalies.etat.${anomalie.etat}`)}</span></td>
            <td data-libelle={t("pilotage.anomalies.colonne.actions")}>
              <div className="actions">
                <button type="button" onClick={() => { onExaminer(anomalie); }}>
                  {t(anomalie.etat === "A_EXAMINER" ? "pilotage.anomalies.examiner" : "pilotage.anomalies.consulter")}{" "}
                  <span className="visuellement-masque">{formats.phrase(anomalie)}</span>
                </button>
              </div>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

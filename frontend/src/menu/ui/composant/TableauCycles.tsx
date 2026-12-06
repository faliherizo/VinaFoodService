import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { nomDuSite, type CycleResume, type Site } from "../../domaine/modele/Cycle";

interface Proprietes {
  readonly cycles: readonly CycleResume[];
  readonly sites: readonly Site[];
  readonly onExceptions: (cycle: CycleResume) => void;
  readonly onCalendrier: (cycle: CycleResume) => void;
}

/** Cycles de la page ; chaque action nomme le cycle visé (noms accessibles distincts). */
export function TableauCycles({ cycles, sites, onExceptions, onCalendrier }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("menu.colonne.cycle")}</th>
          <th scope="col">{t("menu.colonne.site")}</th>
          <th scope="col">{t("menu.colonne.duree")}</th>
          <th scope="col">{t("menu.colonne.debut")}</th>
          <th scope="col">{t("menu.colonne.etat")}</th>
          <th scope="col">{t("menu.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {cycles.map((cycle) => (
          <tr key={cycle.id}>
            <td><Link to={`/planification/cycles/${encodeURIComponent(cycle.id)}`}>{cycle.nom}</Link></td>
            <td>{nomDuSite(sites, cycle.siteId)}</td>
            <td>{t("menu.duree", { count: cycle.dureeJours })}</td>
            <td>{formaterDateCivile(cycle.debut, i18n.language)}</td>
            <td>{t(`menu.etat.${cycle.etat}`)}</td>
            <td>
              <div className="actions">
                <button type="button" onClick={() => onExceptions(cycle)}>{t("menu.action.exceptions", { nom: cycle.nom })}</button>
                <button type="button" onClick={() => onCalendrier(cycle)}>{t("menu.action.calendrier", { nom: cycle.nom })}</button>
              </div>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

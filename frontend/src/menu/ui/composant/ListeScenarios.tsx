import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useScenarios } from "../../application/cas-utilisation/useSimulations";
import type { ScenarioResume } from "../../domaine/modele/Simulation";
import { COMPARAISON_MAXIMUM, basculerSelection, estComparable } from "../../domaine/regle/simulation";

interface ProprietesLigne {
  readonly scenario: ScenarioResume;
  readonly colonnes: Readonly<Record<"periode" | "variations" | "par" | "actions", string>>;
  readonly selection: readonly string[];
  readonly onBasculer: () => void;
  readonly onRelire: () => void;
}

/** Un scénario : case « Comparer », période, nombre de variations, auteur et instant, « Relire ». */
function LigneScenario({ scenario, colonnes, selection, onBasculer, onRelire }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const coche = selection.includes(scenario.id);
  return (
    <tr>
      <th scope="row">
        <label className="case">
          <input type="checkbox" checked={coche} disabled={!coche && selection.length >= COMPARAISON_MAXIMUM} onChange={onBasculer} />
          {t("menu.simulation.scenarios.comparer", { nom: scenario.nom })}
        </label>
      </th>
      <td data-libelle={colonnes.periode}>{t("menu.simulation.scenarios.periode", { du: formaterDateCivile(scenario.du, i18n.language),
        count: scenario.jours })}</td>
      <td data-libelle={colonnes.variations}>{scenario.variations}</td>
      <td data-libelle={colonnes.par}>{t("menu.simulation.scenarios.par", { auteur: scenario.creePar,
        le: new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeStyle: "short" }).format(new Date(scenario.creeLe)) })}</td>
      <td data-libelle={colonnes.actions}>
        <button type="button" onClick={onRelire}>{t("menu.simulation.scenarios.relire", { nom: scenario.nom })}</button>
      </td>
    </tr>
  );
}

interface Proprietes {
  readonly cycleId: string;
  readonly onRelire: (scenario: string) => void;
  readonly onComparer: (scenarios: readonly string[]) => void;
}

/**
 * Scénarios enregistrés du cycle, du plus récent au plus ancien (paginés) : « Relire » recalcule un scénario sur les données du
 * moment ; deux ou trois cochés se comparent côte à côte.
 */
export function ListeScenarios({ cycleId, onRelire, onComparer }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [selection, setSelection] = useState<readonly string[]>([]);
  const scenarios = useScenarios(cycleId, page);
  if (scenarios.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (scenarios.isError) return <AlerteErreur erreur={scenarios.error} />;
  if (scenarios.data.elements.length === 0) return <p>{t("menu.simulation.scenarios.aucun")}</p>;
  const colonnes = { periode: t("menu.simulation.scenarios.colonne.periode"), variations: t("menu.simulation.scenarios.colonne.variations"),
    par: t("menu.simulation.scenarios.colonne.par"), actions: t("menu.simulation.scenarios.colonne.actions") };
  return (
    <>
      <table className="tableau-registre tableau-simulation">
        <caption>{t("menu.simulation.scenarios.titre")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("menu.simulation.scenarios.colonne.nom")}</th>
            {Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
          </tr>
        </thead>
        <tbody>
          {scenarios.data.elements.map((scenario) => (
            <LigneScenario key={scenario.id} scenario={scenario} colonnes={colonnes} selection={selection}
              onBasculer={() => setSelection(basculerSelection(selection, scenario.id))} onRelire={() => onRelire(scenario.id)} />
          ))}
        </tbody>
      </table>
      <Pagination page={scenarios.data.page} totalPages={scenarios.data.totalPages} onChanger={setPage} />
      <div className="actions">
        <button type="button" disabled={!estComparable(selection)} onClick={() => onComparer(selection)}>
          {t("menu.simulation.scenarios.comparerSelection", { count: selection.length })}
        </button>
      </div>
    </>
  );
}

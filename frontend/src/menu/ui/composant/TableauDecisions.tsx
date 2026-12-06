import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCycle } from "../../application/cas-utilisation/useCycles";
import { useDecisionsRecommandation } from "../../application/cas-utilisation/useRecommandations";
import type { ReferenceMenu } from "../../domaine/modele/Composition";
import type { DecisionEnregistree, Recommandations } from "../../domaine/modele/Recommandation";
import { libelleDe } from "../../domaine/regle/composition";
import { natureDecision, nomsConnus } from "../../domaine/regle/recommandation";

interface Proprietes {
  readonly cycleId: string;
  readonly recommandations: Recommandations | undefined;
  readonly typesRepas: readonly ReferenceMenu[];
}

const COLONNES = ["le", "repas", "changement", "strategie", "decision", "par"] as const;

/** Instant lisible dans la langue de l'interface. */
function instant(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
}

function Ligne({ decision, noms, typesRepas }: { readonly decision: DecisionEnregistree; readonly noms: ReadonlyMap<string, string>;
  readonly typesRepas: readonly ReferenceMenu[] }) {
  const { t, i18n } = useTranslation();
  const nom = (id: string | null, publie: string | null) => publie
    ?? (id === null ? "" : noms.get(id) ?? t("menu.recommandation.decisions.metsInconnu"));
  const colonne = (cle: string) => t(`menu.recommandation.decisions.colonne.${cle}`);
  return (
    <tr>
      <th scope="row">{instant(decision.decideLe, i18n.language)}</th>
      <td data-libelle={colonne("repas")}>{t("menu.recommandation.decisions.repas", { jour: decision.jour,
        repas: libelleDe(typesRepas, decision.typeRepasId, i18n.language), date: formaterDateCivile(decision.date, i18n.language) })}</td>
      <td data-libelle={colonne("changement")}>{t(`menu.recommandation.decisions.changement.${natureDecision(decision)}`,
        { propose: nom(decision.proposeId, decision.proposeNom), remplace: nom(decision.remplaceId, decision.remplaceNom) })}</td>
      <td data-libelle={colonne("strategie")}>{t(`menu.recommandation.strategie.${decision.strategie}`, { defaultValue: decision.strategie })}</td>
      <td data-libelle={colonne("decision")}>
        {t(`menu.recommandation.decision.${decision.decision}`)}
        {decision.motif !== null && <> — {t("menu.recommandation.decisions.motif", { motif: decision.motif })}</>}
      </td>
      <td data-libelle={colonne("par")}>{decision.decidePar}</td>
    </tr>
  );
}

/** Décisions enregistrées sur les recommandations du cycle (EF-27, ADR 0104), de la plus récente à la plus ancienne, par page. */
export function TableauDecisions({ cycleId, recommandations, typesRepas }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const decisions = useDecisionsRecommandation(cycleId, page);
  const noms = nomsConnus(useCycle(cycleId).data, recommandations);
  if (decisions.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (decisions.isError) return <AlerteErreur erreur={decisions.error} />;
  if (decisions.data.elements.length === 0) return <p>{t("menu.recommandation.decisions.aucune")}</p>;
  return (
    <>
      <table className="tableau-registre">
        <caption>{t("menu.recommandation.decisions.titre")}</caption>
        <thead>
          <tr>
            {COLONNES.map((cle) => <th key={cle} scope="col">{t(`menu.recommandation.decisions.colonne.${cle}`)}</th>)}
          </tr>
        </thead>
        <tbody>
          {decisions.data.elements.map((decision) => <Ligne key={decision.id} decision={decision} noms={noms} typesRepas={typesRepas} />)}
        </tbody>
      </table>
      <Pagination page={decisions.data.page} totalPages={decisions.data.totalPages} onChanger={setPage} />
    </>
  );
}

import { useId } from "react";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEvolutionCouts } from "../../application/cas-utilisation/usePilotage";
import type { EvolutionCouts, ParametresRapport } from "../../domaine/modele/Rapport";
import { colonnesSimples, largeurBarre } from "../../domaine/regle/rapports";
import { MontantRapport } from "./MontantRapport";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly parametres: ParametresRapport;
  readonly formats: FormatsRapport;
}

/** En-têtes de l'évolution : la quantité et le coût unitaire ne paraissent que si le rapport en mesure (VF-51). */
function entetesEvolution(evolution: EvolutionCouts): readonly string[] {
  const [, ...mesures] = colonnesSimples(evolution.rapport).slice(0, 3);
  return ["evolution.periode", "tableau.montant", ...mesures.map((cle) => `tableau.${cle}`)];
}

function TableauEvolution({ evolution, formats }: { readonly evolution: EvolutionCouts; readonly formats: FormatsRapport }) {
  const { t } = formats;
  const maximum = Math.max(0, ...evolution.points.map((point) => point.montant));
  const [, quantite, coutUnitaire] = colonnesSimples(evolution.rapport);
  return (
    <table className="tableau-pilotage tableau-evolution">
      <caption>{t(`pilotage.evolution.legende.${evolution.rapport}`, { nombre: evolution.points.length })}</caption>
      <thead>
        <tr>
          {entetesEvolution(evolution).map((cle) => <th key={cle} scope="col">{t(`pilotage.${cle}`)}</th>)}
        </tr>
      </thead>
      <tbody>
        {evolution.points.map((point) => (
          <tr key={point.debut}>
            <th scope="row">{formats.periode(evolution.periodicite, point)}</th>
            <td data-libelle={t("pilotage.tableau.montant")}>
              <span className="montant-barre">
                <svg className="barre" aria-hidden="true" focusable="false" viewBox="0 0 100 12" preserveAspectRatio="none">
                  <rect x="0" y="0" width={largeurBarre(point.montant, maximum)} height="12" />
                </svg>
                <span><MontantRapport valeur={point.montant} formats={formats} estMinimum={point.partiel} /></span>
              </span>
            </td>
            {quantite !== undefined && coutUnitaire !== undefined && (
              <>
                <td data-libelle={t(`pilotage.tableau.${quantite}`)}>{formats.nombre(point.quantite)}</td>
                <td data-libelle={t(`pilotage.tableau.${coutUnitaire}`)}>
                  <MontantRapport valeur={point.coutUnitaire} formats={formats} estMinimum={point.partiel} />
                </td>
              </>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Évolution dans le temps (EF-16) : les dernières périodes jusqu'à la période comparée ; chaque barre est doublée de sa valeur. */
export function SectionEvolution({ parametres, formats }: Proprietes) {
  const { t } = formats;
  const id = useId();
  const evolution = useEvolutionCouts(parametres);
  const contenu = () => {
    if (evolution.isPending) return <p role="status">{t("commun.chargement")}</p>;
    if (evolution.isError) return <AlerteErreur erreur={evolution.error} />;
    if (evolution.data.points.length === 0) return <p>{t("pilotage.evolution.vide")}</p>;
    return <TableauEvolution evolution={evolution.data} formats={formats} />;
  };
  return (
    <section aria-labelledby={id} className="section-rapport">
      <h2 id={id}>{t("pilotage.evolution.titre")}</h2>
      {contenu()}
    </section>
  );
}

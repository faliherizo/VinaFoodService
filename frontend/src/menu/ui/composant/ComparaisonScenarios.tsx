import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useComparaison } from "../../application/cas-utilisation/useSimulations";
import { formaterEcart, formaterIndicateur, indicateurDe, nomDuScenario } from "../../domaine/regle/simulation";

interface Proprietes {
  readonly cycleId: string;
  readonly scenarios: readonly string[];
}

/** Refus de la comparaison : l'alerte, puis ce qu'il faut corriger dans la sélection (champ `ids` de l'API). */
function RefusComparaison({ erreur }: { readonly erreur: Error }) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("ids") : undefined;
  return (
    <>
      <AlerteErreur erreur={erreur} />
      {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </>
  );
}

/** Deux ou trois scénarios de la même période recalculés côte à côte : la référence, puis la valeur et l'écart de chacun. */
export function ComparaisonScenarios({ cycleId, scenarios }: Proprietes) {
  const { t, i18n } = useTranslation();
  const comparaison = useComparaison(cycleId, scenarios);
  if (comparaison.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (comparaison.isError) return <RefusComparaison erreur={comparaison.error} />;
  const simulations = comparaison.data.simulations;
  const noms = simulations.map(nomDuScenario);
  const actuel = t("menu.simulation.colonne.actuel");
  return (
    <table className="tableau-registre tableau-simulation">
      <caption>{t("menu.simulation.comparaison.titre", { noms: noms.join(", ") })}</caption>
      <thead>
        <tr>
          <th scope="col">{t("menu.simulation.colonne.indicateur")}</th>
          <th scope="col">{actuel}</th>
          {noms.map((nom) => <th key={nom} scope="col">{nom}</th>)}
        </tr>
      </thead>
      <tbody>
        {simulations.slice(0, 1).flatMap((premiere) => premiere.indicateurs).map((indicateur) => (
          <tr key={indicateur.code}>
            <th scope="row">{t(`menu.simulation.indicateur.${indicateur.code}`, { defaultValue: indicateur.code })}</th>
            <td data-libelle={actuel} className="nombre">{formaterIndicateur(indicateur.code, indicateur.reference, i18n.language)}</td>
            {simulations.map((simulation, rang) => {
              const lu = indicateurDe(simulation, indicateur.code);
              return (
                <td key={noms[rang]} data-libelle={noms[rang]} className="nombre">
                  {t("menu.simulation.comparaison.valeur", { valeur: formaterIndicateur(lu.code, lu.scenario, i18n.language),
                    ecart: formaterEcart(lu.code, lu.ecart, i18n.language) })}
                </td>
              );
            })}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

import { useId } from "react";
import type { ProfilTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";
import { largeurBarre } from "../../domaine/regle/rapports";
import { ventilation } from "../../domaine/regle/tableauDeBord";
import type { FormatsTableau } from "./useFormatsTableau";

interface Proprietes {
  readonly tableau: TableauDeBordPilotage;
  readonly profil: ProfilTableau;
  readonly formats: FormatsTableau;
}

const ID_TABLEAU = "ventilation-sites";

/**
 * Coût par portion, par site (maquette 01) : barres décoratives doublées de la valeur écrite et du nom du site, et lien vers le
 * tableau équivalent. Absent si le coût servi n'est pas affiché ou ne compte aucun site.
 */
function GraphiqueCouts({ tableau, profil, formats }: Proprietes) {
  const { t } = formats.rapport;
  const id = useId();
  const couts = tableau.indicateurs.find((indicateur) => indicateur.code === "COUTS_SERVIS" && indicateur.disponible);
  if (couts === undefined || couts.parSite.length === 0) return null;
  const maximum = Math.max(0, ...couts.parSite.map((site) => site.valeur));
  return (
    <figure className="graphique-comparaison" aria-labelledby={id}>
      <figcaption id={id}>
        <span className="titre-graphique">{t("pilotage.tableauDeBord.graphique", { periode: formats.horizon(couts, profil) })}</span>
      </figcaption>
      <ul className="barres">
        {couts.parSite.map((site) => (
          <li key={site.siteId}>
            <span className="barre-libelle">{site.nom}</span>
            <svg className="barre" aria-hidden="true" focusable="false" viewBox="0 0 100 12" preserveAspectRatio="none">
              <rect x="0" y="0" width={largeurBarre(site.valeur, maximum)} height="12" />
            </svg>
            <span className="barre-valeur">{formats.valeur(couts, site.valeur)}</span>
          </li>
        ))}
      </ul>
      <p><a href={`#${ID_TABLEAU}`}>{t("pilotage.tableauDeBord.voirTableau")}</a></p>
    </figure>
  );
}

/** Valeur de chaque indicateur ventilé, site par site (maquette 01 : « Sites ») ; « — » : l'indicateur ne compte pas ce site. */
export function VentilationSites({ tableau, profil, formats }: Proprietes) {
  const { t } = formats.rapport;
  const { colonnes, lignes } = ventilation(tableau);
  if (lignes.length === 0) return null;
  return (
    <section aria-labelledby="titre-ventilation" className="ventilation-sites">
      <h2 id="titre-ventilation">{t("pilotage.tableauDeBord.parSite")}</h2>
      <GraphiqueCouts tableau={tableau} profil={profil} formats={formats} />
        <table id={ID_TABLEAU} className="tableau-pilotage tableau-ventilation" tabIndex={-1}>
          <caption>{t("pilotage.tableauDeBord.legendeTableau")}</caption>
          <thead>
            <tr>
              <th scope="col">{t("pilotage.tableauDeBord.site")}</th>
              {colonnes.map((colonne) => <th key={colonne.code} scope="col">{t(`pilotage.tableauDeBord.indicateur.${colonne.code}.titre`)}</th>)}
            </tr>
          </thead>
          <tbody>
            {lignes.map((ligne) => (
              <tr key={ligne.siteId}>
                <th scope="row">{ligne.nom}</th>
                {ligne.cellules.map(({ indicateur, valeur }) => (
                  <td key={indicateur.code} data-libelle={t(`pilotage.tableauDeBord.indicateur.${indicateur.code}.titre`)}>
                    {valeur === null ? (
                      <><span aria-hidden="true">—</span><span className="visuellement-masque">{t("pilotage.tableauDeBord.nonCompte")}</span></>
                    ) : formats.valeur(indicateur, valeur)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
    </section>
  );
}

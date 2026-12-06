import { useId } from "react";
import type { RapportCouts } from "../../domaine/modele/Rapport";
import { largeurBarre, valeurComparee } from "../../domaine/regle/rapports";
import { MontantRapport } from "./MontantRapport";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly rapport: RapportCouts;
  readonly formats: FormatsRapport;
}

/**
 * Comparaison des lignes de la page (EF-15) : chaque barre est doublée de sa valeur écrite et de son libellé, la barre elle-même
 * est décorative (masquée aux technologies d'assistance) ; rien ne dépend de la couleur. Barres en SVG : aucun style en ligne
 * (politique de sécurité du contenu).
 */
export function GraphiqueComparaison({ rapport, formats }: Proprietes) {
  const { t } = formats;
  const id = useId();
  const periode = formats.periode(rapport.periodicite, rapport.periodeB ?? rapport.periodeA);
  const barres = rapport.lignes.elements.map((ligne) => ({ ligne, valeur: valeurComparee(rapport.rapport, ligne) }));
  const maximum = Math.max(0, ...barres.map(({ valeur }) => valeur ?? 0));
  const partiel = rapport.periodeB === null ? rapport.total.partielA : rapport.total.partielB;
  return (
    <figure className="graphique-comparaison" aria-labelledby={id}>
      <figcaption id={id}>
        <span className="titre-graphique">{t(`pilotage.graphique.titre.${rapport.rapport}`, { periode })}</span>
        <span className="sous-titre-graphique">
          {t(`pilotage.graphique.reference.${rapport.rapport}`)}{" "}
          <MontantRapport valeur={valeurComparee(rapport.rapport, rapport.total)} formats={formats} estMinimum={partiel} />
        </span>
      </figcaption>
      <ul className="barres">
        {barres.map(({ ligne, valeur }, rang) => {
          return (
            <li key={ligne.cle ?? `ligne-${String(rang)}`}>
              <span className="barre-libelle">{formats.libelleLigne(rapport.axe, ligne)}</span>
              <svg className="barre" aria-hidden="true" focusable="false" viewBox="0 0 100 12" preserveAspectRatio="none">
                <rect x="0" y="0" width={largeurBarre(valeur, maximum)} height="12" />
              </svg>
              <span className="barre-valeur">
                <MontantRapport valeur={valeur} formats={formats}
                  estMinimum={rapport.periodeB === null ? ligne.partielA : ligne.partielB} />
              </span>
            </li>
          );
        })}
      </ul>
    </figure>
  );
}

import { useTranslation } from "react-i18next";
import type { Previsionnel, SemainePrevisionnel } from "../../domaine/modele/Budgets";
import { maximum } from "../../domaine/regle/budgets";
import { useFormatDevise } from "./useFormatsControle";

interface Proprietes {
  readonly previsionnel: Previsionnel;
  readonly devise: string;
  readonly enTableau: boolean;
  readonly onBasculer: () => void;
}

/** Montant court (« 64 k$ ») écrit au-dessus d'une barre. */
function useMontantCourt(): (montant: number, devise: string) => string {
  const { i18n } = useTranslation();
  return (montant: number, devise: string) => new Intl.NumberFormat(i18n.language, { style: "currency", currency: devise, notation: "compact",
    maximumFractionDigits: 1 }).format(montant);
}

function numeroSemaine(semaine: string): string {
  return semaine.slice(semaine.indexOf("W") + 1);
}

/** Barre décorative (SVG) : sa valeur est écrite au-dessus, en texte ; pleine pour le prévisionnel, en contour pour le réel. */
function Barre({ valeur, echelle, forme, texte, libelle }: { readonly valeur: number; readonly echelle: number;
  readonly forme: "plein" | "contour"; readonly texte: string; readonly libelle: string }) {
  const hauteur = Math.max(1, (valeur / echelle) * 100);
  return (
    <span className="barre-previsionnel">
      <span className="valeur-barre"><span className="visuellement-masque">{libelle}</span>{texte}</span>
      <svg viewBox="0 0 20 100" preserveAspectRatio="none" aria-hidden="true" focusable="false">
        <rect className={forme} x="1" y={100 - hauteur} width="18" height={hauteur} />
      </svg>
    </span>
  );
}

function Colonnes({ semaines, devise }: { readonly semaines: readonly SemainePrevisionnel[]; readonly devise: string }) {
  const { t } = useTranslation();
  const court = useMontantCourt();
  const echelle = maximum(semaines.flatMap((semaine) => [semaine.previsionnel, semaine.realise]));
  return (
    <ol className="colonnes-previsionnel">
      {semaines.map((semaine) => (
        <li key={semaine.semaine}>
          <span className="paire-barres">
            <Barre valeur={semaine.previsionnel} echelle={echelle} forme="plein" texte={court(semaine.previsionnel, devise)}
              libelle={t("budgets.graphique.previsionnelDe")} />
            <Barre valeur={semaine.realise} echelle={echelle} forme="contour" texte={court(semaine.realise, devise)}
              libelle={t("budgets.graphique.realiseDe")} />
          </span>
          <span className="etiquette-semaine">{t("budgets.graphique.semaineCourte", { numero: numeroSemaine(semaine.semaine) })}</span>
        </li>
      ))}
    </ol>
  );
}

/** Tableau équivalent du graphique : chaque semaine, son prévisionnel (et sa source), son réel et ses facteurs (ADR 0104). */
function TableauPrevisionnel({ semaines, devise }: { readonly semaines: readonly SemainePrevisionnel[]; readonly devise: string }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  const colonnes = { semaine: t("budgets.graphique.colonne.semaine"), previsionnel: t("budgets.graphique.colonne.previsionnel"),
    source: t("budgets.graphique.colonne.source"), realise: t("budgets.graphique.colonne.realise"), facteurs: t("budgets.graphique.colonne.facteurs") };
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.graphique.titre")}</caption>
      <thead><tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr></thead>
      <tbody>
        {semaines.map((semaine) => (
          <tr key={semaine.semaine}>
            <th scope="row" data-libelle={colonnes.semaine}>{semaine.semaine}</th>
            <td data-libelle={colonnes.previsionnel} className="montant">{montant(semaine.previsionnel, devise)}</td>
            <td data-libelle={colonnes.source}>{t(`budgets.graphique.source.${semaine.source}`, { calcule: montant(semaine.calcule, devise) })}</td>
            <td data-libelle={colonnes.realise} className="montant">{montant(semaine.realise, devise)}</td>
            <td data-libelle={colonnes.facteurs}>{t("budgets.graphique.facteurs", { ...semaine.facteurs })}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** « Prévisionnel hebdomadaire et réel » (maquette 18) : barres appariées, légende écrite, et son tableau équivalent. */
export function GraphiquePrevisionnel({ previsionnel, devise, enTableau, onBasculer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <figure className="graphique-previsionnel">
      <figcaption>{t(previsionnel.siteId === null ? "budgets.graphique.titreTous" : "budgets.graphique.titre")}</figcaption>
      {enTableau ? <TableauPrevisionnel semaines={previsionnel.semaines} devise={devise} /> : (
        <>
          <Colonnes semaines={previsionnel.semaines} devise={devise} />
          <ul className="legende-previsionnel">
            <li><span className="echantillon plein" aria-hidden="true" />{t("budgets.graphique.legendePrevisionnel")}</li>
            <li><span className="echantillon contour" aria-hidden="true" />{t("budgets.graphique.legendeRealise")}</li>
          </ul>
        </>
      )}
      <button type="button" aria-pressed={enTableau} onClick={onBasculer}>{t("budgets.graphique.afficherTableau")}</button>
    </figure>
  );
}

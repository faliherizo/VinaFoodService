import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";

interface ProprietesIndicateur {
  readonly libelle: string;
  /** Valeur affichée ; `undefined` : en chargement ; `null` : non disponible (erreur ou permission manquante). */
  readonly valeur: number | null | undefined;
  readonly precision: string;
}

/** Carte d'indicateur des maquettes (UI-01 à UI-16) : libellé, valeur, précision ; aucune information par la seule couleur. */
export function Indicateur({ libelle, valeur, precision }: ProprietesIndicateur) {
  const { t } = useTranslation();
  const texte = valeur === undefined ? t("commun.indicateur.chargement") : valeur === null ? t("commun.indicateur.indisponible")
    : new Intl.NumberFormat().format(valeur);
  return (
    <li className="indicateur">
      <span className="indicateur-libelle">{libelle}</span>
      <strong className="indicateur-valeur">{texte}</strong>
      <span className="indicateur-precision">{precision}</span>
    </li>
  );
}

/** Rangée de cartes d'indicateurs, nommée pour les technologies d'assistance. */
export function RangeeIndicateurs({ libelle, children }: { readonly libelle: string; readonly children: ReactNode }) {
  return <ul className="indicateurs" aria-label={libelle}>{children}</ul>;
}

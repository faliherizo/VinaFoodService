import { NavLink } from "react-router";

/** Onglet de navigation : une route et son libellé (déjà traduit). */
export interface OngletNavigation {
  readonly chemin: string;
  readonly libelle: string;
}

interface Proprietes {
  readonly libelle: string;
  readonly onglets: readonly OngletNavigation[];
  readonly className?: string;
}

/**
 * Onglets de navigation entre des écrans voisins : des liens (et non le motif ARIA « tabs », réservé aux panneaux d'une même page),
 * l'écran courant marqué `aria-current="page"` ; un seul onglet n'en fait pas une navigation, rien n'est alors rendu.
 */
export function OngletsNavigation({ libelle, onglets, className = "" }: Proprietes) {
  if (onglets.length < 2) return null;
  return (
    <nav aria-label={libelle} className={`onglets-navigation ${className}`.trim()}>
      <ul>
        {onglets.map((onglet) => (
          <li key={onglet.chemin}><NavLink to={onglet.chemin} end className="bouton">{onglet.libelle}</NavLink></li>
        ))}
      </ul>
    </nav>
  );
}

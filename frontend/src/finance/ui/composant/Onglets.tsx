import { useId, useRef, useState, type KeyboardEvent, type ReactNode } from "react";

export interface Onglet {
  readonly cle: string;
  readonly libelle: string;
  readonly contenu: ReactNode;
}

interface Proprietes {
  readonly libelle: string;
  readonly onglets: readonly Onglet[];
}

/** Touche → rang de l'onglet suivant (flèches circulaires, Début, Fin) ; `null` : touche sans effet. */
function rangSuivant(touche: string, courant: number, nombre: number): number | null {
  const deplacements: Readonly<Record<string, number>> = { ArrowRight: (courant + 1) % nombre, ArrowLeft: (courant - 1 + nombre) % nombre,
    Home: 0, End: nombre - 1 };
  return deplacements[touche] ?? null;
}

/**
 * Onglets ARIA (motif « tabs » de l'APG, activation automatique) : un seul onglet dans l'ordre de tabulation, les flèches, Début
 * et Fin déplacent le focus et la sélection ; la liste défile dans sa région sur un écran étroit.
 */
export function Onglets({ libelle, onglets }: Proprietes) {
  const prefixe = useId();
  const [actif, setActif] = useState(0);
  const boutons = useRef<(HTMLButtonElement | null)[]>([]);
  const clavier = (evenement: KeyboardEvent<HTMLButtonElement>) => {
    const suivant = rangSuivant(evenement.key, actif, onglets.length);
    if (suivant === null) return;
    evenement.preventDefault();
    setActif(suivant);
    boutons.current[suivant]?.focus();
  };
  return (
    <div className="onglets">
      <div role="tablist" aria-label={libelle} className="liste-onglets">
        {onglets.map((onglet, rang) => (
          <button key={onglet.cle} type="button" role="tab" id={`${prefixe}-${onglet.cle}`} aria-selected={rang === actif}
            aria-controls={`${prefixe}-panneau-${onglet.cle}`} tabIndex={rang === actif ? 0 : -1} onClick={() => setActif(rang)}
            onKeyDown={clavier} ref={(element) => { boutons.current[rang] = element; }}>
            {onglet.libelle}
          </button>
        ))}
      </div>
      {onglets.map((onglet, rang) => (
        <div key={onglet.cle} role="tabpanel" id={`${prefixe}-panneau-${onglet.cle}`} aria-labelledby={`${prefixe}-${onglet.cle}`}
          hidden={rang !== actif} className="panneau-onglet">
          {rang === actif && onglet.contenu}
        </div>
      ))}
    </div>
  );
}

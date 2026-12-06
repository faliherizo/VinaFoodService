import { useId, useRef, type KeyboardEvent, type ReactNode } from "react";

export interface OngletControle {
  readonly cle: string;
  readonly libelle: string;
  /** Onglet affiché mais indisponible (`aria-disabled`) : il ne se sélectionne pas. */
  readonly indisponible?: boolean;
}

interface Proprietes {
  readonly libelle: string;
  readonly onglets: readonly OngletControle[];
  readonly actif: string;
  readonly onChoisir: (cle: string) => void;
  /** Contenu du seul panneau actif. */
  readonly children: ReactNode;
}

interface Disponible {
  readonly rang: number;
  readonly cle: string;
}

/** Onglet visé par la touche, parmi les seuls disponibles (circulaire) ; aucun pour une autre touche ou sans onglet disponible. */
function cibleDuClavier(touche: string, disponibles: readonly Disponible[], courant: number): Disponible | undefined {
  const cibles: Readonly<Record<string, Disponible | undefined>> = {
    ArrowRight: disponibles.find((onglet) => onglet.rang > courant) ?? disponibles[0],
    ArrowLeft: disponibles.findLast((onglet) => onglet.rang < courant) ?? disponibles.at(-1),
    Home: disponibles[0],
    End: disponibles.at(-1),
  };
  return cibles[touche];
}

/**
 * Onglets ARIA pilotés par le parent (motif « tabs » de l'APG, activation automatique) : l'onglet actif peut venir de l'adresse ;
 * un onglet indisponible reste annoncé (`aria-disabled`) mais les flèches le sautent.
 */
export function OngletsControles({ libelle, onglets, actif, onChoisir, children }: Proprietes) {
  const prefixe = useId();
  const boutons = useRef<(HTMLButtonElement | null)[]>([]);
  const courant = Math.max(0, onglets.findIndex((onglet) => onglet.cle === actif));
  const disponibles = onglets.flatMap((onglet, rang) => (onglet.indisponible === true ? [] : [{ rang, cle: onglet.cle }]));
  const clavier = (evenement: KeyboardEvent<HTMLButtonElement>) => {
    const cible = cibleDuClavier(evenement.key, disponibles, courant);
    if (cible === undefined) return;
    evenement.preventDefault();
    onChoisir(cible.cle);
    boutons.current[cible.rang]?.focus();
  };
  return (
    <div className="onglets">
      <div role="tablist" aria-label={libelle} className="liste-onglets">
        {onglets.map((onglet, rang) => (
          <button key={onglet.cle} type="button" role="tab" id={`${prefixe}-${String(rang)}`} aria-selected={rang === courant}
            aria-controls={`${prefixe}-panneau`} aria-disabled={onglet.indisponible === true ? true : undefined}
            tabIndex={rang === courant ? 0 : -1} onKeyDown={clavier} ref={(element) => { boutons.current[rang] = element; }}
            onClick={() => { if (onglet.indisponible !== true) onChoisir(onglet.cle); }}>
            {onglet.libelle}
          </button>
        ))}
      </div>
      <div role="tabpanel" id={`${prefixe}-panneau`} aria-labelledby={`${prefixe}-${String(courant)}`} className="panneau-onglet">
        {children}
      </div>
    </div>
  );
}

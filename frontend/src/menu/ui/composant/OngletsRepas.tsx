import { useId, useRef, type KeyboardEvent, type ReactNode } from "react";

export interface OngletRepas {
  readonly cle: string;
  readonly libelle: string;
}

interface Proprietes {
  readonly libelle: string;
  readonly onglets: readonly OngletRepas[];
  readonly actif: string;
  readonly onChoisir: (cle: string) => void;
  /** Contenu du seul panneau actif. */
  readonly children: ReactNode;
}

/** Rang visé par la touche (circulaire) ; aucun pour une autre touche. */
function rangDuClavier(touche: string, courant: number, nombre: number): number | undefined {
  const cibles: Readonly<Record<string, number>> = { ArrowRight: (courant + 1) % nombre, ArrowLeft: (courant - 1 + nombre) % nombre,
    Home: 0, End: nombre - 1 };
  return cibles[touche];
}

/** Onglets ARIA des types de repas du menu du jour, pilotés par l'adresse (motif « tabs » de l'APG, activation automatique). */
export function OngletsRepas({ libelle, onglets, actif, onChoisir, children }: Proprietes) {
  const prefixe = useId();
  const boutons = useRef<(HTMLButtonElement | null)[]>([]);
  const courant = Math.max(0, onglets.findIndex((onglet) => onglet.cle === actif));
  const clavier = (evenement: KeyboardEvent<HTMLButtonElement>) => {
    const rang = rangDuClavier(evenement.key, courant, onglets.length);
    if (rang === undefined) return;
    evenement.preventDefault();
    onglets.slice(rang, rang + 1).forEach((onglet) => { onChoisir(onglet.cle); });
    boutons.current[rang]?.focus();
  };
  return (
    <div className="onglets">
      <div role="tablist" aria-label={libelle} className="liste-onglets">
        {onglets.map((onglet, rang) => (
          <button key={onglet.cle} type="button" role="tab" id={`${prefixe}-${String(rang)}`} aria-selected={rang === courant}
            aria-controls={`${prefixe}-panneau`} tabIndex={rang === courant ? 0 : -1} onKeyDown={clavier}
            ref={(element) => { boutons.current[rang] = element; }} onClick={() => { onChoisir(onglet.cle); }}>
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

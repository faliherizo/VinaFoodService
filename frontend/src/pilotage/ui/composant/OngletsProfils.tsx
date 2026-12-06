import { useRef, type KeyboardEvent, type ReactNode } from "react";
import type { ProfilTableau } from "../../domaine/modele/TableauDeBord";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly profils: readonly ProfilTableau[];
  readonly actif: ProfilTableau;
  readonly formats: FormatsRapport;
  readonly onChoisir: (profil: ProfilTableau) => void;
  readonly children: ReactNode;
}

/** Touche → rang de l'onglet suivant (flèches circulaires, Début, Fin) ; `null` : touche sans effet. */
function rangSuivant(touche: string, courant: number, nombre: number): number | null {
  const deplacements: Readonly<Record<string, number>> = { ArrowRight: (courant + 1) % nombre, ArrowLeft: (courant - 1 + nombre) % nombre,
    Home: 0, End: nombre - 1 };
  return deplacements[touche] ?? null;
}

/**
 * Profils du tableau de bord (EF-60) en onglets ARIA (motif « tabs » de l'APG, activation automatique) : seuls les profils offerts
 * par la portée apparaissent ; le profil choisi vit dans l'adresse. Un seul panneau, celui du profil affiché.
 */
export function OngletsProfils({ profils, actif, formats, onChoisir, children }: Proprietes) {
  const { t } = formats;
  const boutons = useRef<(HTMLButtonElement | null)[]>([]);
  const courant = Math.max(0, profils.indexOf(actif));
  const clavier = (evenement: KeyboardEvent<HTMLButtonElement>) => {
    const suivant = rangSuivant(evenement.key, courant, profils.length);
    const profil = suivant === null ? undefined : profils[suivant];
    if (suivant === null || profil === undefined) return;
    evenement.preventDefault();
    onChoisir(profil);
    boutons.current[suivant]?.focus();
  };
  return (
    <div className="onglets onglets-profils">
      <div role="tablist" aria-label={t("pilotage.tableauDeBord.profils")} className="liste-onglets">
        {profils.map((profil, rang) => (
          <button key={profil} type="button" role="tab" id={`onglet-profil-${profil}`} aria-selected={profil === actif}
            aria-controls="panneau-profil" tabIndex={profil === actif ? 0 : -1} onClick={() => { onChoisir(profil); }}
            onKeyDown={clavier} ref={(element) => { boutons.current[rang] = element; }}>
            {t(`pilotage.tableauDeBord.profil.${profil}`)}
          </button>
        ))}
      </div>
      <div role="tabpanel" id="panneau-profil" aria-labelledby={`onglet-profil-${actif}`} className="panneau-onglet">
        {children}
      </div>
    </div>
  );
}

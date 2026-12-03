import { useCallback, useState } from "react";

const LARGEUR_BUREAU = "(min-width: 1024px)";

/** Le menu est déplié d'office sur un grand écran (ou sans `matchMedia`), replié sur un téléphone ou une tablette. */
function estGrandEcran(): boolean {
  return typeof window.matchMedia !== "function" || window.matchMedia(LARGEUR_BUREAU).matches;
}

export interface MenuPrincipal {
  readonly estOuvert: boolean;
  readonly basculer: () => void;
  /** Après une navigation : le menu se referme sur un petit écran pour laisser voir la vue choisie. */
  readonly apresNavigation: () => void;
}

export function useMenuPrincipal(): MenuPrincipal {
  const [estOuvert, setOuvert] = useState(estGrandEcran);
  const basculer = useCallback(() => { setOuvert((ouvert) => !ouvert); }, []);
  const apresNavigation = useCallback(() => { if (!estGrandEcran()) setOuvert(false); }, []);
  return { estOuvert, basculer, apresNavigation };
}

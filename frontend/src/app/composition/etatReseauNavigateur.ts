import type { EtatReseau } from "../../commun/application/port/EtatReseau";

/** Réseau tel que le navigateur le voit (`navigator.onLine`, événements `online` et `offline`). */
export function etatReseauNavigateur(fenetre: Window = window): EtatReseau {
  return {
    estEnLigne: () => fenetre.navigator.onLine,
    abonner: (ecouteur) => {
      fenetre.addEventListener("online", ecouteur);
      fenetre.addEventListener("offline", ecouteur);
      return () => {
        fenetre.removeEventListener("online", ecouteur);
        fenetre.removeEventListener("offline", ecouteur);
      };
    },
  };
}

import { useState } from "react";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useRechargerReprise } from "../../application/cas-utilisation/useReprise";

interface Proprietes {
  readonly erreur: unknown;
  /** Après rechargement : l'erreur s'efface, la version lue est celle relue. */
  readonly onRechargee: () => void;
}

/**
 * Refus d'une application : un lot appliqué entre-temps par une autre personne (ADR 0040) nomme l'auteur et propose de relire ;
 * tout autre refus est annoncé par son code.
 */
export function AlerteEcritureReprise({ erreur, onRechargee }: Proprietes) {
  const recharger = useRechargerReprise();
  const [enRechargement, setEnRechargement] = useState(false);
  if (!(erreur instanceof ErreurApi) || erreur.conflit === null) return <AlerteErreur erreur={erreur} />;
  const relire = () => {
    setEnRechargement(true);
    void recharger().then(() => {
      setEnRechargement(false);
      onRechargee();
    });
  };
  return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={relire} />;
}

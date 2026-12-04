import { useState } from "react";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useRechargerTarification } from "../../application/cas-utilisation/useTarification";

interface Proprietes {
  readonly erreur: unknown;
  /** Après rechargement : la saisie est conservée, l'erreur s'efface (la version lue est celle relue). */
  readonly onRechargee: () => void;
}

/**
 * Refus d'une écriture : une édition concurrente (ADR 0040) nomme l'auteur et propose de relire sans effacer la saisie ; tout autre
 * refus est annoncé par son code.
 */
export function AlerteEcriture({ erreur, onRechargee }: Proprietes) {
  const recharger = useRechargerTarification();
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

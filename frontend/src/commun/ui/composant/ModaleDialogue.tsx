import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";

interface Proprietes {
  readonly titre: string;
  readonly onFermer: () => void;
  readonly children: ReactNode;
}

/** Ouvre le `<dialog>` natif en modale dès son montage (focus piégé par le navigateur, Échap ferme). */
function ouvrir(element: HTMLDialogElement | null): void {
  if (element !== null && !element.open) element.showModal();
}

/** Modale native : le parent la monte pour l'ouvrir et la démonte pour la fermer ; titre annoncé par `aria-labelledby`. */
export function ModaleDialogue({ titre, onFermer, children }: Proprietes) {
  const { t } = useTranslation();
  return (
    <dialog ref={ouvrir} aria-labelledby="titre-modale" onClose={onFermer} className="modale">
      <h2 id="titre-modale">{titre}</h2>
      {children}
      <button type="button" onClick={onFermer}>
        {t("commun.fermer")}
      </button>
    </dialog>
  );
}

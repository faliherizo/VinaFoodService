import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";

interface Proprietes {
  readonly titre: string;
  readonly message: string;
  readonly action: string;
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onConfirmer: () => void;
  readonly onFermer: () => void;
}

/** Confirmation d'un retrait en modale native (correspondance, plage, second facteur d'un utilisateur) : l'action nomme sa cible. */
export function ModaleConfirmationRetrait({ titre, message, action, erreur, enCours, onConfirmer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      <p>{message}</p>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <div className="actions">
        <button type="button" className="principal" disabled={enCours} onClick={onConfirmer}>{action}</button>
        <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
      </div>
    </ModaleDialogue>
  );
}

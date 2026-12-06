import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";

/** Erreur d'une lecture : un refus d'un paramètre (période illisible ou trop longue) dit quoi corriger ; sinon l'alerte commune. */
export function ErreurLecture({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  if (erreur instanceof ErreurApi && erreur.erreurs.length > 0) {
    return (
      <div role="alert" className="alerte-erreur">
        {erreur.erreurs.map((champ) => <p key={`${champ.champ}-${champ.code}`}>{t(`commun.erreur.${champ.code}`)}</p>)}
      </div>
    );
  }
  return <AlerteErreur erreur={erreur} />;
}

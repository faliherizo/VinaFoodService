import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../domaine/erreur/ErreursApi";

interface Proprietes {
  readonly erreur: unknown;
}

/** Erreur attendue, annoncée aux technologies d'assistance ; le message vient du code, jamais du texte du serveur. */
export function AlerteErreur({ erreur }: Proprietes) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.code : "commun.erreur-interne";
  return (
    <div role="alert" className="alerte-erreur">
      <p>
        <strong>{t("commun.erreur.titre")}</strong>
      </p>
      <p>{t(`commun.erreur.${code}`, { defaultValue: t("commun.erreur.commun.erreur-interne") })}</p>
    </div>
  );
}

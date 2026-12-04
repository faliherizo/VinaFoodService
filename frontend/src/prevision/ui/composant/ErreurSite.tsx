import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

/** Erreur portée par le site, fixé par le filtre de la page et donc absent du formulaire : annoncée, jamais muette. */
export function ErreurSite({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("siteId") : undefined;
  if (code === undefined) return null;
  return <p role="alert" className="erreur-champ">{t(`commun.erreur.${code}`)}</p>;
}

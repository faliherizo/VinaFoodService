import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

/** Code d'erreur renvoyé par le serveur pour ce champ, s'il y en a un. */
export function codeDuChamp(erreur: unknown, champ: string): string | undefined {
  return erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
}

/** Message d'un champ refusé, relié au champ par `aria-describedby` (identifiant `id`). */
export function ErreurDeChamp({ id, code }: { readonly id: string; readonly code: string | undefined }) {
  const { t } = useTranslation();
  if (code === undefined) return null;
  return <p id={id} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>;
}

/** Les erreurs de champ que l'écran ne relie à aucun champ visible, et l'erreur générale. */
export function ErreursRestantes({ erreur, champs }: { readonly erreur: Error | null; readonly champs: (champ: string) => boolean }) {
  const { t } = useTranslation();
  if (erreur === null) return null;
  const restantes = erreur instanceof ErreurApi ? erreur.erreurs.filter((champ) => !champs(champ.champ)) : [];
  if (erreur instanceof ErreurApi && erreur.erreurs.length > 0 && restantes.length === 0) return null;
  return (
    <div role="alert" className="alerte-erreur">
      <p><strong>{t("commun.erreur.titre")}</strong></p>
      {restantes.length === 0
        ? <p>{t(`commun.erreur.${erreur instanceof ErreurApi ? erreur.code : "commun.erreur-interne"}`,
          { defaultValue: t("commun.erreur.commun.erreur-interne") })}</p>
        : restantes.map((champ) => <p key={`${champ.champ}-${champ.code}`}>{t(`commun.erreur.${champ.code}`)}</p>)}
    </div>
  );
}

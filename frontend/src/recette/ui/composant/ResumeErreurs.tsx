import { useTranslation } from "react-i18next";
import { champDeBase, erreursDeChamp } from "../../domaine/regle/erreursSaisie";

interface Proprietes {
  readonly erreur: unknown;
}

/**
 * Résumé des erreurs de saisie en tête du formulaire (3.3.1, 3.3.3), annoncé dès son apparition : chaque erreur nomme son champ et
 * dit quoi corriger ; le détail est aussi affiché près du champ.
 */
export function ResumeErreurs({ erreur }: Proprietes) {
  const { t } = useTranslation();
  const erreurs = erreursDeChamp(erreur);
  const messages = [...new Set(erreurs.map((candidate) => t("recette.brouillon.erreurChamp", {
    champ: t(`recette.brouillon.champ.${champDeBase(candidate.champ)}`, { defaultValue: candidate.champ }),
    message: t(`commun.erreur.${candidate.code}`, { defaultValue: t("commun.erreur.commun.validation.invalide") }) })))];
  return (
    <div role="alert" className="alerte-erreur">
      <p><strong>{t("recette.brouillon.resume")}</strong></p>
      <ul>{messages.map((message) => <li key={message}>{message}</li>)}</ul>
    </div>
  );
}

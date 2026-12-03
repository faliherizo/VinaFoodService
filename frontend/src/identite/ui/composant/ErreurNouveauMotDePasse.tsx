import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { cheminAvecOrganisation, CHEMIN_MOT_DE_PASSE_OUBLIE } from "../../domaine/regle/cheminConnexionLocale";
import { CODE_LIEN_INVALIDE } from "../../domaine/regle/motDePasse";

interface Proprietes {
  readonly erreur: Error;
  readonly organisation: string;
  readonly longueurMinimale: number;
}

/** Le lien lui-même est refusé : message général (aucun champ à corriger) et demande d'un nouveau lien. */
function LienRefuse({ message, organisation }: { readonly message: string; readonly organisation: string }) {
  const { t } = useTranslation();
  return (
    <div role="alert" className="alerte-erreur">
      <p><strong>{message}</strong></p>
      <p><Link to={cheminAvecOrganisation(CHEMIN_MOT_DE_PASSE_OUBLIE, organisation)}>{t("connexion.reinitialisation.nouveauLien")}</Link></p>
    </div>
  );
}

/**
 * Refus de la définition du mot de passe (VM-02) : lien expiré ou déjà utilisé (CA-6), ou mal formé (champ `jeton`), avec la demande
 * d'un nouveau lien ; ou chaque règle non respectée, nommée (CA-4) et répétée sous le champ ; toute autre erreur par son code.
 */
export function ErreurNouveauMotDePasse({ erreur, organisation, longueurMinimale }: Proprietes) {
  const { t } = useTranslation();
  if (!(erreur instanceof ErreurApi)) return <AlerteErreur erreur={erreur} />;
  if (erreur.code === CODE_LIEN_INVALIDE) return <LienRefuse message={t("connexion.reinitialisation.lienInvalide")} organisation={organisation} />;
  const jeton = erreur.erreurDuChamp("jeton");
  if (jeton !== undefined) return <LienRefuse message={t(`commun.erreur.${jeton}`)} organisation={organisation} />;
  if (erreur.erreurs.length === 0) return <AlerteErreur erreur={erreur} />;
  return (
    <div role="alert" className="alerte-erreur">
      <p><strong>{t("connexion.reinitialisation.nonConforme")}</strong></p>
      <ul>
        {erreur.erreurs.map(({ code }) => (
          <li key={code}>{t(`commun.erreur.${code}`, { longueur: longueurMinimale, defaultValue: t("commun.erreur.commun.validation.invalide") })}</li>
        ))}
      </ul>
    </div>
  );
}

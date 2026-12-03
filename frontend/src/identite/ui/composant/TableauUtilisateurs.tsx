import { useTranslation } from "react-i18next";
import type { Utilisateur } from "../../domaine/modele/Acces";

interface Proprietes {
  readonly utilisateurs: readonly Utilisateur[];
  readonly onAcces: (utilisateur: Utilisateur) => void;
  readonly onIdentites: (utilisateur: Utilisateur) => void;
  readonly onChangerEtat: (utilisateur: Utilisateur) => void;
  /** Réinitialisation du second facteur (VM-06) : la personne s'enrôlera de nouveau depuis le réseau de l'établissement. */
  readonly onReinitialiserSecondFacteur: (utilisateur: Utilisateur) => void;
}

/** Utilisateurs du tenant ; chaque action nomme l'utilisateur visé. */
export function TableauUtilisateurs({ utilisateurs, onAcces, onIdentites, onChangerEtat, onReinitialiserSecondFacteur }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("identite.utilisateurs.colonne.utilisateur")}</th>
          <th scope="col">{t("identite.utilisateurs.colonne.etat")}</th>
          <th scope="col">{t("identite.utilisateurs.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {utilisateurs.map((utilisateur) => (
          <tr key={utilisateur.id}>
            <td>{`${utilisateur.nomAffiche} (${utilisateur.sujet})`}</td>
            <td>{t(utilisateur.estActif ? "identite.etat.actif" : "identite.etat.desactive")}</td>
            <td>
              <div className="actions">
                <button type="button" onClick={() => onAcces(utilisateur)}>
                  {t("identite.utilisateurs.action.acces", { nom: utilisateur.nomAffiche })}
                </button>
                <button type="button" onClick={() => onIdentites(utilisateur)}>
                  {t("identite.utilisateurs.action.identites", { nom: utilisateur.nomAffiche })}
                </button>
                <button type="button" onClick={() => onChangerEtat(utilisateur)}>
                  {t(utilisateur.estActif ? "identite.utilisateurs.action.desactiver" : "identite.utilisateurs.action.reactiver",
                    { nom: utilisateur.nomAffiche })}
                </button>
                <button type="button" onClick={() => onReinitialiserSecondFacteur(utilisateur)}>
                  {t("identite.utilisateurs.action.secondFacteur", { nom: utilisateur.nomAffiche })}
                </button>
              </div>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

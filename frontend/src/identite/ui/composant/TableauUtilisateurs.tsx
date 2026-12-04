import { useTranslation } from "react-i18next";
import type { Utilisateur } from "../../domaine/modele/Acces";

interface Actions {
  readonly onAcces: (utilisateur: Utilisateur) => void;
  readonly onIdentites: (utilisateur: Utilisateur) => void;
  /** Organisation partenaire pour laquelle travaille l'utilisateur (VF-01c) : sa portée en découle. */
  readonly onOrganisation: (utilisateur: Utilisateur) => void;
  readonly onChangerEtat: (utilisateur: Utilisateur) => void;
  /** Réinitialisation du second facteur (VM-06) : la personne s'enrôlera de nouveau depuis le réseau de l'établissement. */
  readonly onReinitialiserSecondFacteur: (utilisateur: Utilisateur) => void;
}

interface Proprietes extends Actions {
  readonly utilisateurs: readonly Utilisateur[];
}

/** Commandes d'une ligne, chacune nommée avec l'utilisateur visé. */
function ActionsUtilisateur({ utilisateur, actions }: { readonly utilisateur: Utilisateur; readonly actions: Actions }) {
  const { t } = useTranslation();
  const nom = { nom: utilisateur.nomAffiche };
  return (
    <div className="actions">
      <button type="button" onClick={() => actions.onAcces(utilisateur)}>{t("identite.utilisateurs.action.acces", nom)}</button>
      <button type="button" onClick={() => actions.onIdentites(utilisateur)}>{t("identite.utilisateurs.action.identites", nom)}</button>
      <button type="button" onClick={() => actions.onOrganisation(utilisateur)}>
        {t("identite.utilisateurs.action.organisation", nom)}
      </button>
      <button type="button" onClick={() => actions.onChangerEtat(utilisateur)}>
        {t(utilisateur.estActif ? "identite.utilisateurs.action.desactiver" : "identite.utilisateurs.action.reactiver", nom)}
      </button>
      <button type="button" onClick={() => actions.onReinitialiserSecondFacteur(utilisateur)}>
        {t("identite.utilisateurs.action.secondFacteur", nom)}
      </button>
    </div>
  );
}

/** Utilisateurs du tenant ; chaque action nomme l'utilisateur visé. */
export function TableauUtilisateurs({ utilisateurs, ...actions }: Proprietes) {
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
            <td><ActionsUtilisateur utilisateur={utilisateur} actions={actions} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

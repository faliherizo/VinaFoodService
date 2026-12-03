import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Navigate } from "react-router";
import { useSessionObservee } from "../../../commun/application/cas-utilisation/useSession";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { retourApresConnexion } from "../../../commun/domaine/regle/cheminConnexion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useVerifierSecondFacteur } from "../../application/cas-utilisation/useSecondFacteur";
import type { DefiSecondFacteur } from "../../domaine/modele/SecondFacteur";
import { codeSaisi } from "../../domaine/regle/codeVerification";
import { ChampCodeVerification } from "./ChampCodeVerification";
import { useErreursDuCode } from "./useErreursDuCode";

/** Défi absent, expiré ou épuisé (5 essais) : le code n'y peut plus rien, la personne reprend au mot de passe. */
const DEFI_INVALIDE = "identite.second-facteur.defi-invalide";

interface Proprietes {
  readonly organisation: string;
  readonly defi: DefiSecondFacteur;
  readonly retour: string;
  /** Retour au formulaire du mot de passe ; `estDefiInvalide` : le défi ne vaut plus, ce que le formulaire annonce. */
  readonly onRecommencer: (estDefiInvalide: boolean) => void;
}

/**
 * Étape du second facteur (VM-06, CA-7 à CA-9) : hors des plages internes de l'organisme, le mot de passe juste ne suffit pas. Un
 * code faux est dit sous le champ et le défi reste utilisable ; un défi qui ne vaut plus ramène au mot de passe.
 */
export function EtapeSecondFacteur({ organisation, defi, retour, onRecommencer }: Proprietes) {
  const { t } = useTranslation();
  const session = useSessionObservee();
  const verification = useVerifierSecondFacteur();
  const erreurs = useErreursDuCode(verification.error);
  if (verification.isSuccess && session.estOuverte()) return <Navigate to={retourApresConnexion(retour)} replace />;
  const verifier = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const code = codeSaisi(valeurDuChamp(new FormData(evenement.currentTarget), "code"));
    verification.mutate({ organisation, defi: defi.defi, code }, {
      onError: (erreur) => { if (erreur instanceof ErreurApi && erreur.code === DEFI_INVALIDE) onRecommencer(true); },
    });
  };
  return (
    <>
      <h3>{t("connexion.secondFacteur.titre")}</h3>
      <p>{t("connexion.secondFacteur.explication")}</p>
      <form onSubmit={verifier} noValidate>
        {erreurs.estAutre && <AlerteErreur erreur={verification.error} />}
        <ChampCodeVerification erreurs={erreurs.messages} erreur={verification.error} estFocusInitial estCodeDeSecoursAdmis />
        <div className="actions">
          <button type="submit" className="principal" disabled={verification.isPending}>{t("connexion.secondFacteur.verifier")}</button>
          <button type="button" onClick={() => { onRecommencer(false); }}>{t("connexion.secondFacteur.recommencer")}</button>
        </div>
      </form>
    </>
  );
}

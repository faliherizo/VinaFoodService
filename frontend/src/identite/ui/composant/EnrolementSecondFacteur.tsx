import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useConfirmerEnrolement } from "../../application/cas-utilisation/useSecondFacteur";
import type { EnrolementSecondFacteur as Enrolement } from "../../domaine/modele/SecondFacteur";
import { codeSaisi } from "../../domaine/regle/codeVerification";
import { ChampCodeVerification } from "./ChampCodeVerification";
import { CodeQr } from "./CodeQr";
import { CodesSecours } from "./CodesSecours";
import { useErreursDuCode } from "./useErreursDuCode";

interface Proprietes {
  readonly enrolement: Enrolement;
  /** Mot de passe ressaisi au démarrage, renvoyé avec le premier code (ASVS V3.7.1) ; il ne quitte pas l'état de l'écran. */
  readonly motDePasse: string;
}

/**
 * Enrôlement démarré (VM-06, CA-10) : le code QR **et** la clé lisible, jamais le QR seul (WCAG 1.1.1, saisie manuelle), puis le
 * premier code de l'application, qui confirme l'enrôlement et rend les codes de secours.
 */
export function EnrolementSecondFacteur({ enrolement, motDePasse }: Proprietes) {
  const { t } = useTranslation();
  const confirmation = useConfirmerEnrolement();
  const erreurs = useErreursDuCode(confirmation.error);
  if (confirmation.data !== undefined) return <CodesSecours codes={confirmation.data} />;
  const confirmer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    confirmation.mutate({ code: codeSaisi(valeurDuChamp(new FormData(evenement.currentTarget), "code")), motDePasse });
  };
  return (
    <section aria-labelledby="titre-enrolement">
      <h2 id="titre-enrolement">{t("compte.secondFacteur.enrolement.titre")}</h2>
      <ol className="etapes-enrolement">
        <li>
          <p>{t("compte.secondFacteur.enrolement.balayer")}</p>
          <CodeQr matrice={enrolement.qr} />
        </li>
        <li>
          <p>{t("compte.secondFacteur.enrolement.saisirCle")}</p>
          <p className="cle-second-facteur"><code>{enrolement.cle}</code></p>
        </li>
        <li>
          <form onSubmit={confirmer} noValidate>
            <p>{t("compte.secondFacteur.enrolement.confirmer")}</p>
            {erreurs.estAutre && <AlerteErreur erreur={confirmation.error} />}
            <ChampCodeVerification erreurs={erreurs.messages} erreur={confirmation.error} estFocusInitial={false}
              estCodeDeSecoursAdmis={false} />
            <button type="submit" disabled={confirmation.isPending}>{t("compte.secondFacteur.enrolement.bouton")}</button>
          </form>
        </li>
      </ol>
    </section>
  );
}

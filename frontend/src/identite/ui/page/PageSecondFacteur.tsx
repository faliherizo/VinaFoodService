import type { UseMutationResult } from "@tanstack/react-query";
import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSessionObservee } from "../../../commun/application/cas-utilisation/useSession";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { estSessionLocale } from "../../domaine/regle/sessionLocale";
import { useDemarrerEnrolement, useEtatSecondFacteur } from "../../application/cas-utilisation/useSecondFacteur";
import type { EnrolementSecondFacteur as EnrolementSecondFacteurModele, EtatSecondFacteur } from "../../domaine/modele/SecondFacteur";
import { ChampConnexion } from "../composant/ChampConnexion";
import { EnrolementSecondFacteur } from "../composant/EnrolementSecondFacteur";

const REAUTHENTIFICATION_REFUSEE = "identite.second-facteur.reauthentification-refusee";

/** Refus qui tient au mot de passe ressaisi (faux, ou absent) : dit sous son champ ; tout autre refus passe par l'alerte commune. */
function erreursDuMotDePasse(erreur: unknown): readonly string[] {
  if (!(erreur instanceof ErreurApi)) return [];
  return [...erreur.erreursDuChamp("motDePasse"), ...(erreur.code === REAUTHENTIFICATION_REFUSEE ? [REAUTHENTIFICATION_REFUSEE] : [])];
}

/**
 * Activation proposée : le mot de passe du compte est ressaisi (ASVS V3.7.1), puis gardé dans l'état de l'écran pour la confirmation
 * — jamais en cache, dans l'URL ni dans le stockage.
 */
function ActivationProposee({ demarrage, onMotDePasse }: {
  readonly demarrage: UseMutationResult<EnrolementSecondFacteurModele, Error, string>;
  readonly onMotDePasse: (motDePasse: string) => void;
}) {
  const { t } = useTranslation();
  const codes = erreursDuMotDePasse(demarrage.error);
  const activer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisi = valeurDuChamp(new FormData(evenement.currentTarget), "motDePasse");
    onMotDePasse(saisi);
    demarrage.mutate(saisi);
  };
  return (
    <section aria-labelledby="titre-etat-second-facteur">
      <h2 id="titre-etat-second-facteur">{t("compte.secondFacteur.inactif.titre")}</h2>
      <p>{t("compte.secondFacteur.inactif.explication")}</p>
      <form onSubmit={activer} noValidate>
        <p id="aide-reauthentification">{t("compte.secondFacteur.inactif.reauthentification")}</p>
        {demarrage.isError && codes.length === 0 && <AlerteErreur erreur={demarrage.error} />}
        <ChampConnexion libelle={t("compte.secondFacteur.inactif.motDePasse")} nom="motDePasse" autocomplete="current-password"
          decritPar="aide-reauthentification" erreurs={codes.map((code) => t(`commun.erreur.${code}`))} />
        <button type="submit" className="principal" disabled={demarrage.isPending}>{t("compte.secondFacteur.inactif.activer")}</button>
      </form>
    </section>
  );
}

/** État courant : enrôlement en cours (jusqu'aux codes de secours), actif (codes de secours restants), ou l'activation proposée. */
function SectionEtat({ etat }: { readonly etat: EtatSecondFacteur }) {
  const { t } = useTranslation();
  const demarrage = useDemarrerEnrolement();
  const [motDePasse, setMotDePasse] = useState("");
  if (demarrage.data !== undefined) return <EnrolementSecondFacteur enrolement={demarrage.data} motDePasse={motDePasse} />;
  if (!etat.estActif) return <ActivationProposee demarrage={demarrage} onMotDePasse={setMotDePasse} />;
  return (
    <section aria-labelledby="titre-etat-second-facteur">
      <h2 id="titre-etat-second-facteur">{t("compte.secondFacteur.actif.titre")}</h2>
      <p>{t("compte.secondFacteur.actif.restants", { count: etat.codesSecoursRestants })}</p>
      <p>{t("compte.secondFacteur.actif.reinitialisation")}</p>
    </section>
  );
}

/**
 * Second facteur du compte (VM-06, CA-10, UI) : enrôlement depuis une session ouverte seulement, jamais par le seul mot de passe
 * depuis Internet. Hors des plages internes de l'organisme, le code de l'application est ensuite demandé à chaque connexion. Une
 * session d'un fournisseur d'identité fédéré porte son propre second facteur (ADR 0036) : l'écran le dit, sans rien demander à l'API.
 */
export function PageSecondFacteur() {
  const { t } = useTranslation();
  const session = useSessionObservee();
  const etat = useEtatSecondFacteur();
  return (
    <main>
      <h1>{t("compte.secondFacteur.titre")}</h1>
      <p>{t("compte.secondFacteur.objet")}</p>
      {!estSessionLocale(session.jeton()) && <p role="status">{t("compte.secondFacteur.fournisseur")}</p>}
      {etat.isLoading && <p role="status">{t("commun.chargement")}</p>}
      {etat.isError && <AlerteErreur erreur={etat.error} />}
      {etat.data !== undefined && <SectionEtat etat={etat.data} />}
    </main>
  );
}

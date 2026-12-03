import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link, Navigate } from "react-router";
import { useSessionObservee } from "../../../commun/application/cas-utilisation/useSession";
import { retourApresConnexion } from "../../../commun/domaine/regle/cheminConnexion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useModesConnexion, useOuvrirSessionAnnuaire } from "../../application/cas-utilisation/useConnexionAnnuaire";
import { useOuvrirSessionLocale } from "../../application/cas-utilisation/useConnexionLocale";
import type { IdentifiantsLocaux } from "../../domaine/modele/ConnexionLocale";
import type { DefiSecondFacteur, ModeConnexion } from "../../domaine/modele/SecondFacteur";
import { cheminAvecOrganisation, CHEMIN_MOT_DE_PASSE_OUBLIE } from "../../domaine/regle/cheminConnexionLocale";
import { estChoixPropose, modeRetenu, MODES_PAR_DEFAUT } from "../../domaine/regle/modeConnexion";
import { ChampConnexion } from "./ChampConnexion";
import { ChoixModeConnexion } from "./ChoixModeConnexion";
import { useErreursDeChamp } from "./useErreursDeChamp";

interface Proprietes {
  readonly organisation: string | null;
  readonly retour: string;
  /** Le défi précédent ne vaut plus (expiré ou épuisé) : la personne recommence au mot de passe. */
  readonly estDefiExpire: boolean;
  readonly choix: ModeConnexion | null;
  readonly onChoisir: (mode: ModeConnexion) => void;
  readonly onDefi: (organisation: string, defi: DefiSecondFacteur) => void;
}

/** Modes de l'organisation saisie, mode retenu et ouverture de session qui lui correspond. */
function useOuvertureSelonMode(code: string, choix: ModeConnexion | null) {
  const modes = useModesConnexion(code).data ?? MODES_PAR_DEFAUT;
  const mode = modeRetenu(modes, choix);
  const [locale, annuaire] = [useOuvrirSessionLocale(), useOuvrirSessionAnnuaire()];
  return { estChoix: estChoixPropose(modes), mode, ouverture: mode === "annuaire" ? annuaire : locale };
}

function identifiantsDu(formulaire: HTMLFormElement): IdentifiantsLocaux {
  const donnees = new FormData(formulaire);
  return { organisation: valeurDuChamp(donnees, "organisation").trim(), identifiant: valeurDuChamp(donnees, "identifiant").trim(),
    motDePasse: valeurDuChamp(donnees, "motDePasse") };
}

/**
 * Organisation, identifiant et mot de passe (VM-02 CA-1, VM-06 CA-1, CA-2) : les modes proposés sont relus quand le code
 * d'organisation change ; le choix du compte n'apparaît que si l'organisation offre les deux. Un refus reçoit un message unique, qui
 * ne dit jamais lequel des trois est en cause. Le mot de passe d'un compte de l'établissement se gère dans l'Active Directory :
 * « Mot de passe oublié ? » n'est proposé qu'au compte local.
 */
export function FormulaireMotDePasse({ organisation, retour, estDefiExpire, choix, onChoisir, onDefi }: Proprietes) {
  const { t } = useTranslation();
  const session = useSessionObservee();
  const [code, setCode] = useState(organisation ?? "");
  const { estChoix, mode, ouverture } = useOuvertureSelonMode(code, choix);
  const { formulaire, messages } = useErreursDeChamp(ouverture.error);
  if (ouverture.data?.nature === "ouverte" && session.estOuverte()) return <Navigate to={retourApresConnexion(retour)} replace />;
  const ouvrir = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const identifiants = identifiantsDu(evenement.currentTarget);
    ouverture.mutate(identifiants, { onSuccess: (issue) => { if (issue.nature === "defi") onDefi(identifiants.organisation, issue.defi); } });
  };
  const titre = estChoix ? "connexion.motDePasse" : `connexion.${mode}`;
  return (
    <>
      <h2 id="titre-connexion-locale">{t(`${titre}.titre`)}</h2>
      <p>{t(`${titre}.explication`)}</p>
      <form ref={formulaire} onSubmit={ouvrir} noValidate>
        {estDefiExpire && <p role="alert" className="alerte-erreur">{t("connexion.secondFacteur.defiExpire")}</p>}
        {ouverture.isError && <AlerteErreur erreur={ouverture.error} />}
        {estChoix && <ChoixModeConnexion mode={mode} onChoisir={onChoisir} />}
        <ChampConnexion libelle={t("connexion.locale.organisation")} nom="organisation" autocomplete="off" valeurInitiale={code}
          erreurs={messages("organisation")} onQuitter={(valeur) => { setCode(valeur.trim()); }} />
        <ChampConnexion libelle={t("connexion.locale.identifiant")} nom="identifiant" autocomplete="username" erreurs={messages("identifiant")} />
        <ChampConnexion libelle={t("connexion.locale.motDePasse")} nom="motDePasse" autocomplete="current-password"
          erreurs={messages("motDePasse")} />
        <button type="submit" className="principal" disabled={ouverture.isPending}>{t(`connexion.${mode}.bouton`)}</button>
      </form>
      {mode === "locale" && <p><Link to={cheminAvecOrganisation(CHEMIN_MOT_DE_PASSE_OUBLIE, code)}>{t("connexion.locale.oublie")}</Link></p>}
    </>
  );
}

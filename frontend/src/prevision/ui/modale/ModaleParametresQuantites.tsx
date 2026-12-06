import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRechargerParametresQuantites, useRemplacerParametresQuantites } from "../../application/cas-utilisation/useQuantites";
import type { ParametresQuantites } from "../../domaine/modele/Quantites";
import { STRATEGIES_QUANTITES } from "../../domaine/regle/quantites";

interface Proprietes {
  readonly parametres: ParametresQuantites;
  readonly onFermer: () => void;
}

/** Champs des paramètres, initialisés aux valeurs lues ; l'erreur renvoyée par l'API s'affiche sous son champ. */
function ChampsParametres({ parametres, erreur }: { readonly parametres: ParametresQuantites; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const strategies = STRATEGIES_QUANTITES.map((code) => ({ valeur: code, libelle: t(`quantites.strategie.${code}`) }));
  const deductions = [{ valeur: "non", libelle: t("quantites.parametres.deduireNon") }, { valeur: "oui", libelle: t("quantites.parametres.deduireOui") }];
  return (
    <>
      <ChampSelection libelle={t("quantites.parametres.strategie")} nom="strategie" options={strategies}
        valeurInitiale={parametres.strategie} aide={t("quantites.parametres.aideStrategie")} erreur={erreur} />
      <ChampFormulaire libelle={t("quantites.parametres.fenetreJours")} aide={t("quantites.parametres.aideFenetre")}
        nom="fenetreJours" type="number" valeurInitiale={String(parametres.fenetreJours)} erreur={erreur} />
      <ChampFormulaire libelle={t("quantites.parametres.minimumObservations")} aide={t("quantites.parametres.aideMinimum")}
        nom="minimumObservations" type="number" valeurInitiale={String(parametres.minimumObservations)} erreur={erreur} />
      <ChampSelection libelle={t("quantites.parametres.deduireSurplus")} nom="deduireSurplus" options={deductions}
        valeurInitiale={parametres.deduireSurplus ? "oui" : "non"} aide={t("quantites.parametres.aideDeduire")} erreur={erreur} />
    </>
  );
}

/**
 * Paramètres des quantités du tenant (VF-18) sur la version lue (ADR 0040) : si une autre personne a enregistré entre-temps,
 * l'alerte la nomme et propose de recharger la version courante ; la saisie n'est jamais effacée.
 */
export function ModaleParametresQuantites({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresQuantites();
  const rechargement = useRechargerParametresQuantites();
  const [version, setVersion] = useState(parametres.version);
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacement.mutate({ version, reglage: { strategie: valeurDuChamp(donnees, "strategie"),
      fenetreJours: valeurDuChamp(donnees, "fenetreJours"), minimumObservations: valeurDuChamp(donnees, "minimumObservations"),
      deduireSurplus: valeurDuChamp(donnees, "deduireSurplus") } }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); remplacement.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("quantites.parametres.titre")} onFermer={onFermer}>
      <p>{t("quantites.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      {rechargement.isSuccess && (
        <p role="status">{t("quantites.parametres.rappel", { strategie: t(`quantites.strategie.${rechargement.data.strategie}`),
          fenetre: rechargement.data.fenetreJours, minimum: rechargement.data.minimumObservations,
          deduction: t(rechargement.data.deduireSurplus ? "quantites.parametres.deduireOui" : "quantites.parametres.deduireNon") })}</p>
      )}
      <form onSubmit={soumettre} noValidate>
        <ChampsParametres parametres={parametres} erreur={remplacement.error} />
        <button type="submit" disabled={remplacement.isPending}>{t("quantites.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

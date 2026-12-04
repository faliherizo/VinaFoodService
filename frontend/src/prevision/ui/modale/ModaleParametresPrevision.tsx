import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRechargerParametres, useRemplacerParametres } from "../../application/cas-utilisation/usePrevisionPresences";
import type { ParametresPrevision } from "../../domaine/modele/Prevision";
import { STRATEGIES } from "../../domaine/regle/prevision";

interface Proprietes {
  readonly parametres: ParametresPrevision;
  readonly onFermer: () => void;
}

/**
 * Paramètres de prévision du tenant (VF-16, CA-10) sur la version lue (ADR 0040) : si une autre personne a enregistré entre-temps,
 * l'alerte la nomme et propose de recharger la version courante ; la saisie n'est jamais effacée.
 */
export function ModaleParametresPrevision({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametres();
  const rechargement = useRechargerParametres();
  const [version, setVersion] = useState(parametres.version);
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacement.mutate({ version, reglage: { strategie: valeurDuChamp(donnees, "strategie"),
      fenetreJours: valeurDuChamp(donnees, "fenetreJours"), minimumObservations: valeurDuChamp(donnees, "minimumObservations") } },
    { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); remplacement.reset(); } });
  };
  const options = STRATEGIES.map((code) => ({ valeur: code, libelle: t(`previsions.strategie.${code}`) }));
  return (
    <ModaleDialogue titre={t("previsions.parametres.titre")} onFermer={onFermer}>
      <p>{t("previsions.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      {rechargement.isSuccess && (
        <p role="status">{t("previsions.parametres.rappel", { strategie: t(`previsions.strategie.${rechargement.data.strategie}`),
          fenetre: rechargement.data.fenetreJours, minimum: rechargement.data.minimumObservations })}</p>
      )}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("previsions.parametres.strategie")} nom="strategie" options={options}
          valeurInitiale={parametres.strategie} aide={t("previsions.parametres.aideStrategie")} erreur={remplacement.error} />
        <ChampFormulaire libelle={t("previsions.parametres.fenetreJours")} aide={t("previsions.parametres.aideFenetre")}
          nom="fenetreJours" type="number" valeurInitiale={String(parametres.fenetreJours)} erreur={remplacement.error} />
        <ChampFormulaire libelle={t("previsions.parametres.minimumObservations")} aide={t("previsions.parametres.aideMinimum")}
          nom="minimumObservations" type="number" valeurInitiale={String(parametres.minimumObservations)} erreur={remplacement.error} />
        <button type="submit" disabled={remplacement.isPending}>{t("previsions.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import {
  useRechargerParametresPopularite, useRemplacerParametresPopularite,
} from "../../application/cas-utilisation/usePopularite";
import type { ParametresPopularite } from "../../domaine/modele/Popularite";
import { STRATEGIES_POPULARITE } from "../../domaine/regle/popularite";

interface Proprietes {
  readonly parametres: ParametresPopularite;
  readonly onFermer: () => void;
}

/** Champs des paramètres, initialisés aux valeurs lues ; l'erreur renvoyée par l'API s'affiche sous son champ. */
function ChampsParametres({ parametres, erreur }: { readonly parametres: ParametresPopularite; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const options = STRATEGIES_POPULARITE.map((code) => ({ valeur: code, libelle: t(`popularite.strategie.${code}`) }));
  return (
    <>
      <ChampSelection libelle={t("recommandations.parametres.strategie")} nom="strategie" options={options}
        valeurInitiale={parametres.strategie} aide={t("recommandations.parametres.aideStrategie")} erreur={erreur} />
      <ChampFormulaire libelle={t("recommandations.parametres.fenetreJours")} aide={t("recommandations.parametres.aideFenetre")}
        nom="fenetreJours" type="number" valeurInitiale={String(parametres.fenetreJours)} erreur={erreur} />
      <ChampFormulaire libelle={t("recommandations.parametres.ecartSaisonJours")} aide={t("recommandations.parametres.aideEcartSaison")}
        nom="ecartSaisonJours" type="number" valeurInitiale={String(parametres.ecartSaisonJours)} erreur={erreur} />
      <ChampFormulaire libelle={t("recommandations.parametres.minimumObservations")} aide={t("recommandations.parametres.aideMinimum")}
        nom="minimumObservations" type="number" valeurInitiale={String(parametres.minimumObservations)} erreur={erreur} />
    </>
  );
}

/**
 * Paramètres de la popularité du tenant (VF-17) sur la version lue (ADR 0040) : si une autre personne a enregistré entre-temps,
 * l'alerte la nomme et propose de recharger la version courante ; la saisie n'est jamais effacée.
 */
export function ModaleParametresPopularite({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresPopularite();
  const rechargement = useRechargerParametresPopularite();
  const [version, setVersion] = useState(parametres.version);
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacement.mutate({ version, reglage: { strategie: valeurDuChamp(donnees, "strategie"),
      fenetreJours: valeurDuChamp(donnees, "fenetreJours"), ecartSaisonJours: valeurDuChamp(donnees, "ecartSaisonJours"),
      minimumObservations: valeurDuChamp(donnees, "minimumObservations") } }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); remplacement.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("recommandations.parametres.titre")} onFermer={onFermer}>
      <p>{t("recommandations.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      {rechargement.isSuccess && (
        <p role="status">{t("recommandations.parametres.rappel", { strategie: t(`popularite.strategie.${rechargement.data.strategie}`),
          fenetre: rechargement.data.fenetreJours, ecart: rechargement.data.ecartSaisonJours, minimum: rechargement.data.minimumObservations })}</p>
      )}
      <form onSubmit={soumettre} noValidate>
        <ChampsParametres parametres={parametres} erreur={remplacement.error} />
        <button type="submit" disabled={remplacement.isPending}>{t("recommandations.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

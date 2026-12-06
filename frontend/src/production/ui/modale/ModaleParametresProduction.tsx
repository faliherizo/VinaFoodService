import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import {
  useParametresProduction, useRechargerParametresProduction, useRemplacerParametresProduction,
} from "../../application/cas-utilisation/useProduction";
import type { ParametresProduction } from "../../domaine/modele/Production";

interface ProprietesFormulaire {
  readonly parametres: ParametresProduction;
  readonly onFermer: () => void;
}

/** Remplacement sur la version lue (ADR 0040) : un conflit nomme l'auteur et propose de recharger, sans effacer la saisie. */
function FormulaireParametres({ parametres, onFermer }: ProprietesFormulaire) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresProduction();
  const rechargement = useRechargerParametresProduction();
  const [version, setVersion] = useState(parametres.version);
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacement.mutate({ version, reglage: { seuilEcartPourcentage: valeurDuChamp(donnees, "seuilEcartPourcentage"),
      dureeConservationSurplusJours: valeurDuChamp(donnees, "dureeConservationSurplusJours") } }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); remplacement.reset(); } });
  };
  return (
    <>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      {rechargement.isSuccess && (
        <p role="status">{t("production.parametres.rappel", { seuil: rechargement.data.seuilEcartPourcentage,
          duree: rechargement.data.dureeConservationSurplusJours })}</p>
      )}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("production.parametres.seuil")} aide={t("production.parametres.aideSeuil")} nom="seuilEcartPourcentage"
          type="number" valeurInitiale={String(parametres.seuilEcartPourcentage)} erreur={remplacement.error} />
        <ChampFormulaire libelle={t("production.parametres.duree")} aide={t("production.parametres.aideDuree")}
          nom="dureeConservationSurplusJours" type="number" valeurInitiale={String(parametres.dureeConservationSurplusJours)}
          erreur={remplacement.error} />
        <button type="submit" disabled={remplacement.isPending}>{t("production.parametres.enregistrer")}</button>
      </form>
    </>
  );
}

/** Paramètres de production du tenant : seuil d'écart planifié / produit et durée de conservation des surplus. */
export function ModaleParametresProduction({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresProduction();
  return (
    <ModaleDialogue titre={t("production.parametres.titre")} onFermer={onFermer}>
      <p>{t("production.parametres.explication")}</p>
      {parametres.isSuccess && <FormulaireParametres parametres={parametres.data} onFermer={onFermer} />}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
    </ModaleDialogue>
  );
}

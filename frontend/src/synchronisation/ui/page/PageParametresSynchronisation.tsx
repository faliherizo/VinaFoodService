import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import {
  useParametresSynchronisation, useRechargerParametresSynchronisation, useRemplacerParametresSynchronisation,
} from "../../application/cas-utilisation/useParametresSynchronisation";
import type { ParametresSynchronisation } from "../../domaine/modele/ParametresSynchronisation";

const CHAMP = "dureeHorsLigneHeures";

/** Remplacement sur la version lue (ADR 0040) : un conflit nomme l'auteur et propose de recharger, sans effacer la saisie. */
function Formulaire({ parametres }: { readonly parametres: ParametresSynchronisation }) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresSynchronisation();
  const rechargement = useRechargerParametresSynchronisation();
  const [version, setVersion] = useState(parametres.version);
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate({ duree: valeurDuChamp(new FormData(evenement.currentTarget), CHAMP), version });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); remplacement.reset(); } });
  };
  return (
    <form onSubmit={soumettre} noValidate>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && remplacement.error instanceof ErreurApi
        && remplacement.error.erreurDuChamp(CHAMP) === undefined && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      {rechargement.isSuccess && <p role="status">{t("synchronisation.parametres.rappel",
        { count: rechargement.data.dureeHorsLigneHeures })}</p>}
      <div className="champs-ligne">
        <ChampFormulaire libelle={t("synchronisation.parametres.duree")} nom={CHAMP} type="number"
          aide={t("synchronisation.parametres.bornes", { minimum: parametres.dureeMinimumHeures, maximum: parametres.dureeMaximumHeures })}
          valeurInitiale={String(parametres.dureeHorsLigneHeures)} erreur={remplacement.error} />
      </div>
      {remplacement.isSuccess && <p role="status">{t("synchronisation.parametres.enregistres")}</p>}
      <div className="actions">
        <button type="submit" className="principal" disabled={remplacement.isPending}>{t("synchronisation.parametres.enregistrer")}</button>
      </div>
    </form>
  );
}

/**
 * Durée de vie hors ligne des données d'un site (VF-40 ; EF-58, ENF-15 ; ADR 0168) : paramètre du tenant, borné, versionné
 * (If-Match) et inscrit au journal de configuration. Elle borne aussi la conservation du journal des clés d'idempotence.
 */
export function PageParametresSynchronisation() {
  const { t } = useTranslation();
  const parametres = useParametresSynchronisation();
  return (
    <main aria-busy={parametres.isPending}>
      <h1>{t("synchronisation.parametres.titre")}</h1>
      <p>{t("synchronisation.parametres.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && <Formulaire parametres={parametres.data} />}
    </main>
  );
}

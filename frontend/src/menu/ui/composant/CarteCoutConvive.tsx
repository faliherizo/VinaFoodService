import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useParametresCout, useRemplacerParametresCout } from "../../application/cas-utilisation/useComposition";
import type { ParametresCout } from "../../domaine/modele/Composition";

interface Proprietes {
  /** `menu.configurer` sur tout le tenant : la stratégie se change ; sans elle, la carte est en lecture. */
  readonly peutConfigurer: boolean;
}

interface ProprietesFormulaire {
  readonly parametres: ParametresCout;
  readonly peutConfigurer: boolean;
  readonly enRechargement: boolean;
  readonly onRecharger: () => void;
}

/** Stratégie retenue : une liste des stratégies offertes, sa description, et « Enregistrer la stratégie » sur la version lue. */
function FormulaireCoutConvive({ parametres, peutConfigurer, enRechargement, onRecharger }: ProprietesFormulaire) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresCout();
  const [strategie, setStrategie] = useState(parametres.strategie);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate({ strategie, version: parametres.version });
  };
  const erreur = remplacement.error;
  return (
    <form onSubmit={enregistrer} noValidate>
      <p className="champ">
        <label htmlFor="strategie-cout-convive">{t("menu.coutConvive.strategie")}</label>
        <select id="strategie-cout-convive" value={strategie} disabled={!peutConfigurer}
          onChange={(evenement) => { setStrategie(evenement.currentTarget.value); remplacement.reset(); }}>
          {parametres.strategies.map((code) => (
            <option key={code} value={code}>{t(`menu.coutConvive.nom.${code}`, { defaultValue: code })}</option>
          ))}
        </select>
      </p>
      <p>{t(`menu.cout.regle.${strategie}`, { defaultValue: strategie })}</p>
      {!peutConfigurer && <p>{t("menu.coutConvive.lectureSeule")}</p>}
      {erreur !== null && (erreur instanceof ErreurApi && erreur.conflit !== null
        ? <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={() => { onRecharger(); remplacement.reset(); }} />
        : <AlerteErreur erreur={erreur} />)}
      {remplacement.isSuccess && <p role="status">{t("menu.coutConvive.enregistree")}</p>}
      {peutConfigurer && (
        <div className="actions">
          <button type="submit" disabled={remplacement.isPending || strategie === parametres.strategie}>{t("menu.coutConvive.enregistrer")}</button>
        </div>
      )}
    </form>
  );
}

/**
 * Carte « Coût par convive » (VF-89, EF-11, ADR 0005, 0204) : la stratégie par laquelle le coût prévisionnel d'un repas partage le
 * coût de ses choix, choisie par le tenant parmi celles que le logiciel offre.
 */
export function CarteCoutConvive({ peutConfigurer }: Proprietes) {
  const { t } = useTranslation();
  const parametres = useParametresCout();
  return (
    <section aria-labelledby="titre-cout-convive">
      <h2 id="titre-cout-convive">{t("menu.coutConvive.titre")}</h2>
      <p>{t("menu.coutConvive.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && (
        <FormulaireCoutConvive parametres={parametres.data} peutConfigurer={peutConfigurer} enRechargement={parametres.isFetching} onRecharger={() => { void parametres.refetch(); }} />
      )}
    </section>
  );
}

import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useParametresInventaire } from "../../application/cas-utilisation/useInventaire";
import { useRemplacerParametres } from "../../application/cas-utilisation/useEcrituresInventaire";
import type { ParametresInventaire } from "../../domaine/modele/Inventaire";

/** Erreur hors des champs : conflit de version (recharger), refus d'accès, panne ; une erreur du seuil s'affiche sous le champ. */
function ErreurGenerale({ erreur, onRecharger, enRechargement }: { readonly erreur: Error; readonly onRecharger: () => void;
  readonly enRechargement: boolean }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  if (erreur instanceof ErreurApi && erreur.erreurDuChamp("seuilEcart") !== undefined) return null;
  return <AlerteErreur erreur={erreur} />;
}

function Formulaire({ parametres, onFermer }: { readonly parametres: ParametresInventaire; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const lecture = useParametresInventaire();
  const remplacement = useRemplacerParametres();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    remplacement.mutate({ version: parametres.version, saisie: { seuilEcart: valeurDuChamp(formulaire, "seuilEcart"),
      comptageAveugle: formulaire.get("comptageAveugle") === "oui" } }, { onSuccess: onFermer });
  };
  return (
    <form onSubmit={enregistrer} noValidate>
      <ChampFormulaire libelle={t("inventaire.parametres.seuil")} nom="seuilEcart" aide={t("inventaire.parametres.aideSeuil")}
        erreur={remplacement.error} valeurInitiale={String(parametres.seuilEcart)} />
      <div className="case">
        <input id={`${id}-aveugle`} type="checkbox" name="comptageAveugle" value="oui" defaultChecked={parametres.comptageAveugle} />
        <label htmlFor={`${id}-aveugle`}>{t("inventaire.parametres.aveugle")}</label>
      </div>
      {remplacement.error !== null && (
        <ErreurGenerale erreur={remplacement.error} enRechargement={lecture.isFetching}
          onRecharger={() => { void lecture.refetch(); remplacement.reset(); }} />
      )}
      <div className="actions">
        <button type="submit" disabled={remplacement.isPending}>{t("inventaire.parametres.enregistrer")}</button>
      </div>
    </form>
  );
}

/** Paramètres de l'inventaire du tenant (`inventaire.configurer`, tous les sites) : seuil d'écart et comptage à l'aveugle. */
export function ModaleParametres({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresInventaire();
  return (
    <ModaleDialogue titre={t("inventaire.parametres.titre")} onFermer={onFermer}>
      <p>{t("inventaire.parametres.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && (
        <Formulaire key={parametres.data.version} parametres={parametres.data} onFermer={onFermer} />
      )}
    </ModaleDialogue>
  );
}

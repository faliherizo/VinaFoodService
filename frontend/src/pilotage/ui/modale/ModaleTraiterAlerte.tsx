import { useId, type SyntheticEvent } from "react";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAccuserAlerte } from "../../application/cas-utilisation/useAlertes";
import type { Alerte } from "../../domaine/modele/Alerte";
import type { FormatsAlertes } from "../composant/useFormatsAlertes";

/** Longueur maximale du motif (borne du serveur). */
const MOTIF_MAX = 500;

interface Proprietes {
  readonly alerte: Alerte;
  readonly formats: FormatsAlertes;
  readonly onFermer: () => void;
}

/** Marque une alerte traitée (mise en sourdine motivée) : le motif est exigé, écrit au journal des accusés. */
export function ModaleTraiterAlerte({ alerte, formats, onFermer }: Proprietes) {
  const { t } = formats;
  const id = useId();
  const accuse = useAccuserAlerte();
  const code = accuse.error instanceof ErreurApi ? accuse.error.erreurDuChamp("motif") : undefined;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = valeurDuChamp(new FormData(evenement.currentTarget), "motif");
    accuse.mutate({ cle: alerte.cle, siteId: alerte.siteId, etat: "TRAITEE", motif }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("pilotage.alertes.traiterTitre")} onFermer={onFermer}>
      <p>{formats.phrase(alerte)}</p>
      <form onSubmit={envoyer} noValidate>
        <div className="champ">
          <label htmlFor={id}>{t("pilotage.alertes.motif")}</label>
          <p id={`${id}-aide`}>{t("pilotage.alertes.aideMotif", { maximum: MOTIF_MAX })}</p>
          <textarea id={id} name="motif" rows={3} maxLength={MOTIF_MAX} aria-invalid={code !== undefined}
            aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
          {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        </div>
        {accuse.error !== null && code === undefined && <AlerteErreur erreur={accuse.error} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={accuse.isPending}>{t("pilotage.alertes.confirmerTraitement")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}

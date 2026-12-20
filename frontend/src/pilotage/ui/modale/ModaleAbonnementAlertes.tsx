import { useState, type SyntheticEvent } from "react";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useMesAbonnements, useRemplacerMesAbonnements } from "../../application/cas-utilisation/useAbonnementsAlertes";
import type { CibleAbonnement, MesAbonnements } from "../../domaine/modele/Alerte";
import { typesDeTousLesSites } from "../../domaine/regle/abonnements";
import { GrilleCibles } from "../composant/GrilleCibles";
import type { FormatsAlertes } from "../composant/useFormatsAlertes";

interface ProprietesFormulaire {
  readonly abonnement: MesAbonnements;
  readonly formats: FormatsAlertes;
  readonly onFermer: () => void;
}

function Formulaire({ abonnement, formats, onFermer }: ProprietesFormulaire) {
  const { t } = formats;
  const remplacement = useRemplacerMesAbonnements();
  const [cibles, setCibles] = useState<readonly CibleAbonnement[]>(abonnement.cibles);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate(cibles, { onSuccess: onFermer });
  };
  if (abonnement.sites.length === 0) return <p>{t("pilotage.alertes.abonnement.aucunSite")}</p>;
  return (
    <form onSubmit={enregistrer} noValidate>
      <GrilleCibles sites={abonnement.sites} tousTypes={typesDeTousLesSites(abonnement.sites)}
        legendeTous={t("pilotage.alertes.abonnement.tousMesSites")} cibles={cibles} formats={formats}
        onChanger={setCibles} />
      {remplacement.error !== null && <AlerteErreur erreur={remplacement.error} />}
      <div className="actions">
        <button type="submit" className="principal" disabled={remplacement.isPending}>{t("pilotage.alertes.abonnement.enregistrer")}</button>
      </div>
    </form>
  );
}

interface Proprietes {
  readonly formats: FormatsAlertes;
  readonly onFermer: () => void;
}

/** Types d'alertes suivis sur tous mes sites ou site par site ; aucune case cochée, je me désabonne. */
function Dialogue({ formats, onFermer }: Proprietes) {
  const { t } = formats;
  const lecture = useMesAbonnements();
  return (
    <ModaleDialogue titre={t("pilotage.alertes.abonnement.titre")} onFermer={onFermer}>
      <p>{t("pilotage.alertes.abonnement.explication")}</p>
      {lecture.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {lecture.data !== undefined && <Formulaire abonnement={lecture.data} formats={formats} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}

/** « M'abonner » (VF-50) : la commande et la modale qu'elle ouvre. */
export function ModaleAbonnementAlertes({ formats }: { readonly formats: FormatsAlertes }) {
  const [ouverte, setOuverte] = useState(false);
  return (
    <>
      <div className="actions">
        <button type="button" onClick={() => { setOuverte(true); }}>{formats.t("pilotage.alertes.abonnement.ouvrir")}</button>
      </div>
      {ouverte && <Dialogue formats={formats} onFermer={() => { setOuverte(false); }} />}
    </>
  );
}

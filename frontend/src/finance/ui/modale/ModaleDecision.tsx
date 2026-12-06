import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDeciderTransfert, useTransfert } from "../../application/cas-utilisation/useFinance";
import type { DetailTransfert, ReferencesFinance } from "../../domaine/modele/Finance";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { ResumeTransfert } from "../composant/LignesDetail";

interface Proprietes {
  readonly transfertId: string;
  readonly references: ReferencesFinance;
  readonly onFermer: () => void;
}

function Decision({ detail, references, onFermer }: { readonly detail: DetailTransfert; readonly references: ReferencesFinance;
  readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const decision = useDeciderTransfert();
  const [motif, setMotif] = useState("");
  const code = codeDuChamp(decision.error, "motif");
  const decider = (motifRefus?: string) => decision.mutate({ id: detail.transfert.id, version: detail.version,
    ...(motifRefus === undefined ? {} : { motifRefus }) }, { onSuccess: onFermer });
  return (
    <>
      <ResumeTransfert detail={detail} references={references} />
      <p>{t("finance.decision.separation")}</p>
      <div className="champ">
        <label htmlFor={id}>{t("finance.decision.motif")}</label>
        <textarea id={id} rows={3} maxLength={500} value={motif} onChange={(evenement) => setMotif(evenement.currentTarget.value)}
          aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-erreur`} />
        <p id={`${id}-aide`} className="aide">{t("finance.decision.aideMotif")}</p>
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
      <ErreursRestantes erreur={decision.error} champs={(champ) => champ === "motif"} />
      <div className="actions">
        <button type="button" disabled={decision.isPending} onClick={() => decider()}>{t("finance.decision.approuver")}</button>
        <button type="button" className="bouton-danger" disabled={decision.isPending} onClick={() => decider(motif)}>
          {t("finance.decision.refuser")}
        </button>
      </div>
    </>
  );
}

/** Approbation ou refus motivé d'un transfert au-delà du seuil, par une autre personne que l'expéditeur, sur la version lue. */
export function ModaleDecision({ transfertId, references, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const detail = useTransfert(transfertId);
  return (
    <ModaleDialogue titre={t("finance.decision.titre", { numero: detail.data?.transfert.numero ?? "" })} onFermer={onFermer}>
      {detail.isPending && <p role="status">{t("commun.chargement")}</p>}
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.data !== undefined && <Decision detail={detail.data} references={references} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}

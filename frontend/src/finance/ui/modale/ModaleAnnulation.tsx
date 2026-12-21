import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAnnulerTransfert, useTransfert } from "../../application/cas-utilisation/useFinance";
import type { DetailTransfert, ReferencesFinance } from "../../domaine/modele/Finance";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { ResumeTransfert } from "../composant/LignesDetail";

interface Proprietes {
  readonly transfertId: string;
  readonly references: ReferencesFinance;
  readonly onAnnule: (numero: string) => void;
  readonly onFermer: () => void;
}

function Annulation({ detail, references, onAnnule, onFermer }: { readonly detail: DetailTransfert; readonly references: ReferencesFinance;
  readonly onAnnule: (numero: string) => void; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const annulation = useAnnulerTransfert();
  const [motif, setMotif] = useState("");
  const code = codeDuChamp(annulation.error, "motif");
  const annuler = () => annulation.mutate({ id: detail.transfert.id, version: detail.version, motif },
    { onSuccess: () => onAnnule(detail.transfert.numero) });
  return (
    <>
      <ResumeTransfert detail={detail} references={references} />
      <p>{t("finance.annulation.explication")}</p>
      <div className="champ">
        <label htmlFor={id}>{t("finance.annulation.motif")}</label>
        <textarea id={id} rows={3} maxLength={500} required value={motif} onChange={(evenement) => setMotif(evenement.currentTarget.value)}
          aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-erreur`} />
        <p id={`${id}-aide`} className="aide">{t("finance.annulation.aideMotif")}</p>
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
      <ErreursRestantes erreur={annulation.error} champs={(champ) => champ === "motif"} />
      <div className="actions">
        <button type="button" className="bouton-danger" disabled={annulation.isPending} onClick={annuler}>
          {t("finance.annulation.confirmer")}
        </button>
        <button type="button" onClick={onFermer}>{t("finance.annulation.fermer")}</button>
      </div>
    </>
  );
}

/** Annulation motivée d'un transfert en transit (VF-58) : par le site émetteur, ou refus à l'arrivée par le site bénéficiaire. */
export function ModaleAnnulation({ transfertId, references, onAnnule, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const detail = useTransfert(transfertId);
  return (
    <ModaleDialogue titre={t("finance.annulation.titre", { numero: detail.data?.transfert.numero ?? "" })} onFermer={onFermer}>
      {detail.isPending && <p role="status">{t("commun.chargement")}</p>}
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.data !== undefined && <Annulation detail={detail.data} references={references} onAnnule={onAnnule} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}

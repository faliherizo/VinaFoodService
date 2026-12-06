import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRecevoirTransfert, useTransfert } from "../../application/cas-utilisation/useFinance";
import type { DetailTransfert, LigneTransfert, ReferencesFinance } from "../../domaine/modele/Finance";
import { aUnEcart } from "../../domaine/regle/transferts";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { ResumeTransfert } from "../composant/LignesDetail";
import { useFormatQuantite } from "../composant/useFormats";

interface Proprietes {
  readonly transfertId: string;
  readonly references: ReferencesFinance;
  readonly onFermer: () => void;
}

function QuantiteRecue({ ligne, rang, valeur, envoyee, erreur, onChanger }: { readonly ligne: LigneTransfert; readonly rang: number;
  readonly valeur: string; readonly envoyee: string; readonly erreur: unknown; readonly onChanger: (valeur: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  const code = codeDuChamp(erreur, `lignes[${String(rang)}].quantiteRecue`);
  return (
    <div className="champ">
      <label htmlFor={id}>{t("finance.reception.quantiteRecue", { nom: ligne.objetNom })}</label>
      <input id={id} inputMode="decimal" value={valeur} onChange={(evenement) => onChanger(evenement.currentTarget.value)}
        aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-erreur`} />
      <p id={`${id}-aide`} className="aide">{t("finance.reception.envoyee", { quantite: envoyee })}</p>
      <ErreurDeChamp id={`${id}-erreur`} code={code} />
    </div>
  );
}

function Reception({ detail, references, onFermer }: { readonly detail: DetailTransfert; readonly references: ReferencesFinance;
  readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const reception = useRecevoirTransfert();
  const quantite = useFormatQuantite(references.unites);
  const [recues, setRecues] = useState(detail.lignes.map((ligne) => ({ ligne, valeur: String(ligne.quantite) })));
  const [motif, setMotif] = useState("");
  const saisie = { quantitesRecues: recues.map((recue) => recue.valeur), motif };
  const ecart = aUnEcart(detail, saisie);
  const code = codeDuChamp(reception.error, "motif");
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    reception.mutate({ id: detail.transfert.id, version: detail.version, saisie }, { onSuccess: onFermer });
  };
  return (
    <form onSubmit={enregistrer} noValidate>
      <ResumeTransfert detail={detail} references={references} />
      {recues.map(({ ligne, valeur }, rang) => (
        <QuantiteRecue key={ligne.rang} ligne={ligne} rang={rang} valeur={valeur} envoyee={quantite(ligne.quantite, ligne.uniteId)}
          erreur={reception.error} onChanger={(saisie) => setRecues(recues.map((autre, position) => (position === rang ? { ...autre, valeur: saisie } : autre)))} />
      ))}
      <div className="champ">
        <label htmlFor={id}>{t(ecart ? "finance.reception.motifRequis" : "finance.reception.motif")}</label>
        <textarea id={id} rows={3} maxLength={500} value={motif} onChange={(evenement) => setMotif(evenement.currentTarget.value)}
          aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-erreur`} />
        <p id={`${id}-aide`} className="aide">{t("finance.reception.aideMotif")}</p>
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
      <ErreursRestantes erreur={reception.error} champs={(champ) => champ === "motif" || /^lignes\[\d+]\.quantiteRecue$/.test(champ)} />
      <div className="actions">
        <button type="submit" disabled={reception.isPending}>{t("finance.reception.confirmer")}</button>
      </div>
    </form>
  );
}

/** Réception par le site bénéficiaire : quantités reçues, motif d'un écart ; la charge interne suit la valeur reçue. */
export function ModaleReception({ transfertId, references, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const detail = useTransfert(transfertId);
  return (
    <ModaleDialogue titre={t("finance.reception.titre", { numero: detail.data?.transfert.numero ?? "" })} onFermer={onFermer}>
      <p>{t("finance.reception.explication")}</p>
      {detail.isPending && <p role="status">{t("commun.chargement")}</p>}
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.data !== undefined && <Reception detail={detail.data} references={references} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}

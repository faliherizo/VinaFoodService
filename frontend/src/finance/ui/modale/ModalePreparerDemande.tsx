import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { usePreparerDemande } from "../../application/cas-utilisation/useControlePrix";
import type { DemandeCreee, LigneControlee, NatureDemande } from "../../domaine/modele/ControlePrix";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { FacteursLigne } from "../composant/FacteursLigne";
import { useFormatDevise } from "../composant/useFormatsControle";

interface Proprietes {
  readonly ligne: LigneControlee;
  readonly nature: NatureDemande;
  readonly onPreparee: (cree: DemandeCreee) => void;
  readonly onFermer: () => void;
}

/** Demande de crédit ou de charge pour une ligne en écart : montant proposé calculé par le serveur, motif exigé ; préparée en brouillon. */
export function ModalePreparerDemande({ ligne, nature, onPreparee, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const devise = useFormatDevise();
  const preparation = usePreparerDemande();
  const [motif, setMotif] = useState("");
  const code = codeDuChamp(preparation.error, "motif");
  const preparer = () => preparation.mutate({ factureId: ligne.factureId, denreeIds: [ligne.denreeId], motif }, { onSuccess: onPreparee });
  return (
    <ModaleDialogue titre={t(`controlePrix.preparer.titre.${nature}`, { facture: ligne.factureNumero, article: ligne.designation })}
      onFermer={onFermer}>
      <p>{t("controlePrix.preparer.montant", { montant: devise(Math.abs(ligne.ecart), ligne.devise) })}</p>
      <FacteursLigne facteurs={ligne} devise={ligne.devise} />
      <div className="champ">
        <label htmlFor={id}>{t("controlePrix.preparer.motif")}</label>
        <textarea id={id} rows={3} maxLength={500} value={motif} onChange={(evenement) => setMotif(evenement.currentTarget.value)}
          aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
        <p id={`${id}-aide`} className="aide">{t("controlePrix.preparer.aideMotif")}</p>
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
      <ErreursRestantes erreur={preparation.error} champs={(champ) => champ === "motif"} />
      <div className="actions">
        <button type="button" disabled={preparation.isPending} onClick={preparer}>{t("controlePrix.preparer.confirmer")}</button>
      </div>
    </ModaleDialogue>
  );
}

import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAnnulerDemande } from "../../application/cas-utilisation/useTraiteur";

interface Proprietes {
  readonly demandeId: string;
  /** Objet de la demande (« Pause-café · 18 pers. »), rappelé dans la confirmation. */
  readonly objet: string;
  readonly onAnnulee: () => void;
  readonly onFermer: () => void;
}

/** Confirmation d'une annulation : destructrice, jamais déclenchée sans ce second geste. */
export function ModaleAnnulerDemande({ demandeId, objet, onAnnulee, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const annulation = useAnnulerDemande();
  return (
    <ModaleDialogue titre={t("traiteur.annulation.titre")} onFermer={onFermer}>
      <p>{t("traiteur.annulation.explication", { objet })}</p>
      {annulation.isError && <AlerteErreur erreur={annulation.error} />}
      <div className="actions">
        <button type="button" className="destructeur" disabled={annulation.isPending}
          onClick={() => { annulation.mutate(demandeId, { onSuccess: onAnnulee }); }}>
          {t("traiteur.annulation.confirmer")}
        </button>
      </div>
    </ModaleDialogue>
  );
}

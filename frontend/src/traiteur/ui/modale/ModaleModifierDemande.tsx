import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierDemande } from "../../application/cas-utilisation/useTraiteur";
import type { MaDemande, ReferencesTraiteur } from "../../domaine/modele/Traiteur";
import { FormulaireDemande } from "../composant/FormulaireDemande";

interface Proprietes {
  readonly demande: MaDemande;
  readonly references: ReferencesTraiteur;
  readonly onFermer: () => void;
}

/** Modifie une demande soumise ou dont une précision est demandée : elle repasse en examen (le site ne change pas). */
export function ModaleModifierDemande({ demande, references, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useModifierDemande();
  return (
    <ModaleDialogue titre={t("traiteur.modification.titre")} onFermer={onFermer}>
      <p>{t("traiteur.modification.explication")}</p>
      {modification.isError && <AlerteErreur erreur={modification.error} />}
      <FormulaireDemande references={references} demande={demande} erreur={modification.error} libelle={t("traiteur.modification.titre")}
        libelleEnvoi={t("traiteur.modification.enregistrer")} enCours={modification.isPending}
        onSoumettre={(saisie) => { modification.mutate({ demandeId: demande.id, saisie }, { onSuccess: onFermer }); }} />
    </ModaleDialogue>
  );
}

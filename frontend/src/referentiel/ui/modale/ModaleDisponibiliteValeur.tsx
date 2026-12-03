import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useChangerDisponibilite } from "../../application/cas-utilisation/useChangerDisponibilite";
import type { Catalogue, ChangementDisponibilite, ValeurCatalogue } from "../../domaine/modele/Catalogue";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly valeur: ValeurCatalogue;
  readonly changement: ChangementDisponibilite;
  readonly onFermer: () => void;
}

/**
 * Confirmation de la suspension ou de la réactivation d'une valeur (MT-04 bis, CA-3, CA-5, CA-6) : l'effet sur les listes de
 * choix et sur les données existantes est expliqué avant l'action ; un refus du serveur est annoncé dans la modale.
 */
export function ModaleDisponibiliteValeur({ catalogue, valeur, changement, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const disponibilite = useChangerDisponibilite(catalogue.id, valeur.id);
  return (
    <ModaleDialogue titre={t(`referentiel.disponibilite.${changement}.titre`, { code: valeur.code })} onFermer={onFermer}>
      <p>{t(`referentiel.disponibilite.${changement}.explication`)}</p>
      {disponibilite.isError && <AlerteErreur erreur={disponibilite.error} />}
      <button type="button" disabled={disponibilite.isPending}
        onClick={() => disponibilite.mutate(changement, { onSuccess: onFermer })}>
        {t(`referentiel.disponibilite.${changement}.confirmer`, { code: valeur.code })}
      </button>
    </ModaleDialogue>
  );
}

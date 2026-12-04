import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useActiverBrouillon } from "../../application/cas-utilisation/useRecette";
import type { Recette } from "../../domaine/modele/Recette";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly recette: Recette;
  /** Numéro du brouillon à activer. */
  readonly brouillon: number;
  /** Après activation : la fiche affiche la version devenue active. */
  readonly onActivee: () => void;
  readonly onFermer: () => void;
}

/**
 * Activation du brouillon (CA-6) : il devient la seule version active et la précédente est remplacée. Les refus (brouillon absent,
 * incomplet, denrée retirée, unité devenue inconvertible, version dépassée) s'affichent dans la modale.
 */
export function ModaleActivation({ recette, brouillon, onActivee, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const activation = useActiverBrouillon(recette.id);
  const confirmer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    activation.mutate(recette.version, { onSuccess: onActivee });
  };
  return (
    <ModaleDialogue titre={t("recette.activation.titre", { numero: brouillon })} onFermer={onFermer}>
      {activation.isError && <AlerteEcriture erreur={activation.error} onRechargee={activation.reset} />}
      <p>{t("recette.activation.explication", { numero: brouillon, nom: recette.nom })}</p>
      <p>{recette.versionActive === null ? t("recette.activation.premiere")
        : t("recette.activation.remplacement", { active: recette.versionActive })}</p>
      <form onSubmit={confirmer}>
        <button type="submit" disabled={activation.isPending}>{t("recette.activation.confirmer", { numero: brouillon })}</button>
      </form>
    </ModaleDialogue>
  );
}

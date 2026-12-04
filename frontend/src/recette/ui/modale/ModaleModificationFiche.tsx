import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierFiche } from "../../application/cas-utilisation/useRecette";
import type { Recette, References } from "../../domaine/modele/Recette";
import { optionsReferences } from "../../domaine/regle/references";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly recette: Recette;
  readonly references: References;
  readonly onFermer: () => void;
}

/** Fiche de la recette (CA-3) : nom du mets et type de plat, sur la version lue ; un type retiré déjà porté reste proposé. */
export function ModaleModificationFiche({ recette, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const modification = useModifierFiche(recette.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    modification.mutate({ version: recette.version, saisie: { nom: valeurDuChamp(donnees, "nom"),
      typePlatId: valeurDuChamp(donnees, "typePlatId") } }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("recette.modification.titre", { nom: recette.nom })} onFermer={onFermer}>
      {modification.isError && <AlerteEcriture erreur={modification.error} onRechargee={modification.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("recette.creation.nom")} aide={t("recette.creation.aideNom")} nom="nom" erreur={modification.error}
          valeurInitiale={recette.nom} />
        <ChampSelection libelle={t("recette.creation.typePlat")} nom="typePlatId" valeurInitiale={recette.typePlatId}
          options={optionsReferences(references.typesPlat, i18n.language, [recette.typePlatId])} erreur={modification.error} />
        <button type="submit" disabled={modification.isPending}>{t("recette.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

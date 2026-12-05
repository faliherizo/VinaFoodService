import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDesignerUniteMasse, useParametresNutrition } from "../../application/cas-utilisation/useNutrition";
import type { ParametresNutrition } from "../../domaine/modele/Nutrition";
import type { References } from "../../domaine/modele/Recette";
import { optionsReferences } from "../../domaine/regle/references";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly references: References;
  readonly onFermer: () => void;
}

function Formulaire({ parametres, references, onFermer }: Proprietes & { readonly parametres: ParametresNutrition }) {
  const { t, i18n } = useTranslation();
  const designation = useDesignerUniteMasse();
  const options = optionsReferences(references.unites, i18n.language);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    designation.mutate({ uniteMasseId: valeurDuChamp(new FormData(evenement.currentTarget), "uniteMasseId"), version: parametres.version },
      { onSuccess: onFermer });
  };
  return (
    <>
      {designation.isError && <AlerteEcriture erreur={designation.error} onRechargee={designation.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("recette.nutrition.uniteMasse")} aide={t("recette.nutrition.aideUniteMasse")} nom="uniteMasseId"
          options={options} erreur={designation.error}
          {...(parametres.uniteMasseId === null ? {} : { valeurInitiale: parametres.uniteMasseId })} />
        <button type="submit" className="principal" disabled={designation.isPending}>{t("recette.nutrition.enregistrer")}</button>
      </form>
    </>
  );
}

/**
 * Unité « gramme » du tenant (VF-05b, CA-1) : une valeur en vigueur du catalogue des unités, désignée sur la version lue ; elle vaut
 * pour toutes les recettes. Une modification concurrente est annoncée (ADR 0040).
 */
export function ModaleUniteMasse({ references, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const parametres = useParametresNutrition();
  return (
    <ModaleDialogue titre={t("recette.nutrition.titreModale")} onFermer={onFermer}>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.isSuccess && <Formulaire parametres={parametres.data} references={references} onFermer={onFermer} />}
    </ModaleDialogue>
  );
}

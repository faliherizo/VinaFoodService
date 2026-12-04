import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierDenree } from "../../application/cas-utilisation/useCatalogue";
import type { Denree, References } from "../../domaine/modele/Denree";
import { optionsReferences } from "../../domaine/regle/references";
import { AlerteEcriture } from "../composant/AlerteEcriture";
import { ChoixAllergenes, allergenesSaisis } from "../composant/ChoixAllergenes";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
  readonly onFermer: () => void;
}

/**
 * Modification d'une denrée (VF-02, EF-29) : code, nom, catégorie et allergènes, sur la version lue (ADR 0040). L'unité principale
 * ne change pas : les conversions et les articles s'y rapportent.
 */
export function ModaleModificationDenree({ denree, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const modification = useModifierDenree(denree.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    modification.mutate({ version: denree.version, saisie: { code: valeurDuChamp(donnees, "code"), nom: valeurDuChamp(donnees, "nom"),
      categorieId: valeurDuChamp(donnees, "categorieId"), allergenes: allergenesSaisis(donnees) } }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("catalogue.modification.titre", { nom: denree.nom })} onFermer={onFermer}>
      {modification.isError && <AlerteEcriture erreur={modification.error} denreeId={denree.id} onRechargee={modification.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("catalogue.champ.code")} nom="code" valeurInitiale={denree.code} erreur={modification.error} />
        <ChampFormulaire libelle={t("catalogue.champ.nom")} nom="nom" valeurInitiale={denree.nom} erreur={modification.error} />
        <ChampSelection libelle={t("catalogue.champ.categorie")} nom="categorieId" valeurInitiale={denree.categorieId}
          options={optionsReferences(references.categories, i18n.language, [denree.categorieId])} erreur={modification.error} />
        <ChoixAllergenes references={references.allergenes} allergenes={denree.allergenes} erreur={modification.error} />
        <button type="submit" disabled={modification.isPending}>{t("catalogue.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

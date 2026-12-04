import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerDenree } from "../../application/cas-utilisation/useCatalogue";
import type { References } from "../../domaine/modele/Denree";
import { optionsReferences } from "../../domaine/regle/references";

interface Proprietes {
  readonly references: References;
  readonly onFermer: () => void;
}

/** Nouvelle denrée (VF-02, EF-29) : code, nom, catégorie et unité principale ; une fois enregistrée, sa fiche s'ouvre. */
export function ModaleNouvelleDenree({ references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const creation = useCreerDenree();
  const naviguer = useNavigate();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({ code: valeurDuChamp(donnees, "code"), nom: valeurDuChamp(donnees, "nom"), categorieId: valeurDuChamp(donnees, "categorieId"),
      unitePrincipaleId: valeurDuChamp(donnees, "unitePrincipaleId") },
    { onSuccess: (id) => { void naviguer(`/approvisionnement/catalogue/${encodeURIComponent(id)}`); } });
  };
  return (
    <ModaleDialogue titre={t("catalogue.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("catalogue.champ.code")} aide={t("catalogue.champ.aideCode")} nom="code" erreur={creation.error} />
        <ChampFormulaire libelle={t("catalogue.champ.nom")} nom="nom" erreur={creation.error} />
        <ChampSelection libelle={t("catalogue.champ.categorie")} nom="categorieId" options={optionsReferences(references.categories, i18n.language)}
          optionVide={t("catalogue.champ.choisir")} erreur={creation.error} />
        <ChampSelection libelle={t("catalogue.champ.unitePrincipale")} aide={t("catalogue.champ.aideUnitePrincipale")} nom="unitePrincipaleId"
          options={optionsReferences(references.unites, i18n.language)} optionVide={t("catalogue.champ.choisir")} erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("catalogue.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

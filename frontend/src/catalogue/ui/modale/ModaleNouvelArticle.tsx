import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjouterArticle } from "../../application/cas-utilisation/useCatalogue";
import type { Denree, References } from "../../domaine/modele/Denree";
import { libelleReference, optionsReferences } from "../../domaine/regle/references";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
  readonly onFermer: () => void;
}

/**
 * Article d'un fournisseur pour cette denrée (VF-02, EF-29) : code produit, format, unité de commande et nombre d'unités principales
 * qu'elle contient. Les prix viennent avec VF-03.
 */
export function ModaleNouvelArticle({ denree, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const ajout = useAjouterArticle(denree.id);
  const principale = libelleReference(references.unites, denree.unitePrincipaleId, i18n.language);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    ajout.mutate({ version: denree.version, saisie: { fournisseurId: valeurDuChamp(donnees, "fournisseurId"),
      codeProduit: valeurDuChamp(donnees, "codeProduit"), format: valeurDuChamp(donnees, "format"),
      uniteCommandeId: valeurDuChamp(donnees, "uniteCommandeId"), facteur: valeurDuChamp(donnees, "facteur") } }, { onSuccess: onFermer });
  };
  const fournisseurs = references.fournisseurs.map((fournisseur) => ({ valeur: fournisseur.id, libelle: `${fournisseur.code} — ${fournisseur.nom}` }));
  return (
    <ModaleDialogue titre={t("catalogue.article.titre", { nom: denree.nom })} onFermer={onFermer}>
      {ajout.isError && <AlerteEcriture erreur={ajout.error} denreeId={denree.id} onRechargee={ajout.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("catalogue.article.fournisseur")} nom="fournisseurId" options={fournisseurs}
          optionVide={t("catalogue.champ.choisir")} erreur={ajout.error} />
        <ChampFormulaire libelle={t("catalogue.article.codeProduit")} nom="codeProduit" erreur={ajout.error} />
        <ChampFormulaire libelle={t("catalogue.article.format")} aide={t("catalogue.article.aideFormat")} nom="format" erreur={ajout.error} />
        <ChampSelection libelle={t("catalogue.article.uniteCommande")} nom="uniteCommandeId" optionVide={t("catalogue.champ.choisir")}
          options={optionsReferences(references.unites, i18n.language)} erreur={ajout.error} />
        <ChampFormulaire libelle={t("catalogue.article.facteur", { principale })} nom="facteur" type="number" erreur={ajout.error} />
        <button type="submit" disabled={ajout.isPending}>{t("catalogue.article.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

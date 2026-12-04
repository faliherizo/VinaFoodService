import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirValeursNutritives } from "../../application/cas-utilisation/useCatalogue";
import { NUTRIMENTS, type Denree, type References } from "../../domaine/modele/Denree";
import { optionsReferences } from "../../domaine/regle/references";
import { saisieNutritiveInitiale } from "../../domaine/regle/saisieNutritive";
import { AlerteEcriture } from "../composant/AlerteEcriture";
import { ChampsNutriments, PREFIXE_NUTRIMENT } from "../composant/ChampsNutriments";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
  readonly onFermer: () => void;
}

/**
 * Valeurs nutritives d'une denrée (VF-02, EF-30) : base de 100 g ou d'une portion, source des valeurs et une quantité par nutriment
 * du tableau de la valeur nutritive ; un nutriment laissé vide n'est pas déclaré. Le serveur calcule le % de la valeur quotidienne.
 */
export function ModaleValeursNutritives({ denree, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const definition = useDefinirValeursNutritives(denree.id);
  const initiale = saisieNutritiveInitiale(denree.valeursNutritives);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    definition.mutate({ version: denree.version, saisie: { base: valeurDuChamp(donnees, "base"), portionValeur: valeurDuChamp(donnees, "portion"),
      portionUniteId: valeurDuChamp(donnees, "portionUniteId"), source: valeurDuChamp(donnees, "source"),
      nutriments: NUTRIMENTS.map((nutriment) => ({ nutriment, quantite: valeurDuChamp(donnees, `${PREFIXE_NUTRIMENT}${nutriment}`) })) } },
    { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("catalogue.nutrition.definir", { nom: denree.nom })} onFermer={onFermer}>
      {definition.isError && <AlerteEcriture erreur={definition.error} denreeId={denree.id} onRechargee={definition.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("catalogue.nutrition.base")} nom="base" valeurInitiale={initiale.base} erreur={definition.error}
          options={[{ valeur: "CENT_GRAMMES", libelle: t("catalogue.nutrition.baseValeur.CENT_GRAMMES") },
            { valeur: "PORTION", libelle: t("catalogue.nutrition.baseValeur.PORTION") }]} />
        <ChampFormulaire libelle={t("catalogue.nutrition.portion")} aide={t("catalogue.nutrition.aidePortion")} nom="portion" type="number"
          valeurInitiale={initiale.portion} erreur={definition.error} />
        <ChampSelection libelle={t("catalogue.nutrition.unitePortion")} nom="portionUniteId" optionVide={t("catalogue.champ.choisir")}
          valeurInitiale={initiale.portionUniteId} options={optionsReferences(references.unites, i18n.language)} erreur={definition.error} />
        <ChampFormulaire libelle={t("catalogue.nutrition.source")} aide={t("catalogue.nutrition.aideSource")} nom="source"
          valeurInitiale={initiale.source} erreur={definition.error} />
        <ChampsNutriments denree={denree} erreur={definition.error} />
        <button type="submit" disabled={definition.isPending}>{t("catalogue.nutrition.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}

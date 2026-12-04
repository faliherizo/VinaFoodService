import type { ReactElement } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { References } from "../../domaine/modele/Recette";
import type { ChampsSimples } from "../../domaine/regle/lignesBrouillon";
import { optionsReferences } from "../../domaine/regle/references";
import { ChampTexteLong } from "./ChampTexteLong";

interface Proprietes {
  readonly initiaux: ChampsSimples;
  readonly references: References;
  readonly erreur: unknown;
}

type Nom = keyof ChampsSimples;

/** Champ texte du brouillon : libellé `recette.brouillon.champ.<nom>`, valeur reprise de la version lue, erreur du serveur. */
function useChamp({ initiaux, erreur }: Proprietes): (nom: Nom, aide: string) => ReactElement {
  const { t } = useTranslation();
  return (nom, aide) => <ChampFormulaire libelle={t(`recette.brouillon.champ.${nom}`)} nom={nom} aide={aide} erreur={erreur}
    valeurInitiale={initiaux[nom]} />;
}

/** Portions de base, portion servie et pertes (CA-7, EF-04, EF-06). */
export function ChampsPortions(proprietes: Proprietes) {
  const { t, i18n } = useTranslation();
  const { initiaux, references, erreur } = proprietes;
  const champ = useChamp(proprietes);
  return (
    <section aria-labelledby="titre-portions">
      <h2 id="titre-portions">{t("recette.brouillon.section.portions")}</h2>
      <div className="champs-ligne">
        {champ("portionsBase", t("recette.brouillon.aide.portionsBase"))}
        {champ("portion", t("recette.brouillon.aide.portion"))}
        <ChampSelection libelle={t("recette.brouillon.champ.portionUniteId")} nom="portionUniteId" erreur={erreur}
          optionVide={t("recette.brouillon.aucunChoix")} valeurInitiale={initiaux.portionUniteId}
          options={optionsReferences(references.unites, i18n.language, [initiaux.portionUniteId])} />
        {champ("pertePreparation", t("recette.brouillon.aide.perte"))}
        {champ("perteCuisson", t("recette.brouillon.aide.perte"))}
      </div>
    </section>
  );
}

/** Cuisson (CA-7, EF-03) : mode, temps de préparation et de cuisson, température. */
export function ChampsCuisson(proprietes: Proprietes) {
  const { t, i18n } = useTranslation();
  const { initiaux, references, erreur } = proprietes;
  const champ = useChamp(proprietes);
  return (
    <section aria-labelledby="titre-cuisson">
      <h2 id="titre-cuisson">{t("recette.brouillon.section.cuisson")}</h2>
      <div className="champs-ligne">
        <ChampSelection libelle={t("recette.brouillon.champ.modeCuissonId")} nom="modeCuissonId" erreur={erreur}
          optionVide={t("recette.brouillon.aucunChoix")} valeurInitiale={initiaux.modeCuissonId}
          options={optionsReferences(references.modesCuisson, i18n.language, [initiaux.modeCuissonId])} />
        {champ("tempsPreparation", t("recette.brouillon.aide.duree"))}
        {champ("tempsCuisson", t("recette.brouillon.aide.duree"))}
        {champ("temperatureCuisson", t("recette.brouillon.aide.temperature"))}
      </div>
    </section>
  );
}

/** Maintien de la qualité (CA-7, EF-03) : consigne, température et durée maximale. */
export function ChampsMaintien(proprietes: Proprietes) {
  const { t } = useTranslation();
  const champ = useChamp(proprietes);
  return (
    <section aria-labelledby="titre-maintien">
      <h2 id="titre-maintien">{t("recette.brouillon.section.maintien")}</h2>
      <ChampTexteLong libelle={t("recette.brouillon.champ.consigneMaintien")} nom="consigneMaintien" erreur={proprietes.erreur}
        aide={t("recette.brouillon.aide.consigne")} valeurInitiale={proprietes.initiaux.consigneMaintien} />
      <div className="champs-ligne">
        {champ("temperatureMaintien", t("recette.brouillon.aide.temperature"))}
        {champ("dureeMaintien", t("recette.brouillon.aide.duree"))}
      </div>
    </section>
  );
}

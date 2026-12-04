import { useTranslation } from "react-i18next";
import { ChampFormulaire } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { Reference } from "../../domaine/modele/Denree";
import { optionsReferences } from "../../domaine/regle/references";

interface Proprietes {
  /** Rang affiché (à partir de 1) ; `cle` nomme les champs de la ligne. */
  readonly rang: number;
  readonly cle: number;
  readonly saisie: { readonly uniteId: string; readonly facteur: string };
  readonly unites: readonly Reference[];
  readonly principale: string;
  readonly onRetirer: () => void;
}

/** Une conversion saisie : unité et facteur vers l'unité principale ; se retire avant l'enregistrement. */
export function LigneConversion({ rang, cle, saisie, unites, principale, onRetirer }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <fieldset>
      <legend>{t("catalogue.conversions.ligne", { rang })}</legend>
      <ChampSelection libelle={t("catalogue.conversions.unite")} nom={`uniteId:${String(cle)}`} valeurInitiale={saisie.uniteId}
        optionVide={t("catalogue.champ.choisir")} options={optionsReferences(unites, i18n.language, [saisie.uniteId])} erreur={null} />
      <ChampFormulaire libelle={t("catalogue.conversions.facteur", { principale })} nom={`facteur:${String(cle)}`} type="number"
        valeurInitiale={saisie.facteur} erreur={null} />
      <div className="actions">
        <button type="button" onClick={onRetirer}>{t("catalogue.conversions.retirer", { rang })}</button>
      </div>
    </fieldset>
  );
}

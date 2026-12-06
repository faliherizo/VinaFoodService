import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { ReferenceMenu } from "../../domaine/modele/Composition";
import { libelleDe } from "../../domaine/regle/composition";

interface Proprietes {
  readonly typesPlat: readonly ReferenceMenu[];
  /** Vide : tous les types de plat. */
  readonly valeur: string;
  readonly onChanger: (typePlatId: string) => void;
}

/** Filtre des mets du bottin par type de plat (liste native libellée). */
export function FiltreTypePlat({ typesPlat, valeur, onChanger }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  return (
    <div className="champ filtre-statut">
      <label htmlFor={id}>{t("menu.choix.typePlat")}</label>
      <select id={id} value={valeur} onChange={(evenement) => onChanger(evenement.currentTarget.value)}>
        <option value="">{t("menu.choix.tousTypes")}</option>
        {typesPlat.map((type) => <option key={type.id} value={type.id}>{libelleDe(typesPlat, type.id, i18n.language)}</option>)}
      </select>
    </div>
  );
}

import { useTranslation } from "react-i18next";
import type { ParametresTarification } from "../../domaine/modele/Tarification";
import { formaterPourcentage } from "../../domaine/regle/formatage";

interface Proprietes {
  readonly parametres: ParametresTarification;
  /** Absent : l'utilisateur n'a pas `tarification.ecrire`, la modification n'est pas proposée. */
  readonly onModifier?: (() => void) | undefined;
}

/** Seuil de variation du tenant, rappelé près du chargement : il décide de la quarantaine d'une ligne. */
export function CarteSeuil({ parametres, onModifier }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <div className="actions seuil-variation">
      <p>{t("tarification.seuil.valeur", { seuil: formaterPourcentage(parametres.seuilVariation, i18n.language) })}</p>
      {onModifier !== undefined && <button type="button" onClick={onModifier}>{t("tarification.seuil.modifier")}</button>}
    </div>
  );
}

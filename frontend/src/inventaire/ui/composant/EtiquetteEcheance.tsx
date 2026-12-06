import { useTranslation } from "react-i18next";
import type { Echeance } from "../../domaine/modele/Inventaire";

/** Échéance écrite en toutes lettres (jamais la seule couleur, 1.4.1) ; rien quand la date limite est encore loin. */
export function EtiquetteEcheance({ echeance, cle }: { readonly echeance: Echeance | null; readonly cle: "lots" | "congelation" }) {
  const { t } = useTranslation();
  if (echeance === null) return null;
  return <strong className={`echeance echeance-${echeance.toLowerCase()}`}>{t(`inventaire.echeance.${cle}.${echeance}`)}</strong>;
}

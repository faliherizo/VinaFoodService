import { useTranslation } from "react-i18next";
import type { Canal } from "../../domaine/modele/Commande";

interface Proprietes {
  readonly fournisseur: string;
  /** Canal lu ; absent (illisible, hors portée) : le portail est annoncé. */
  readonly canal: Canal | undefined;
  /** Réglage du canal, avec `approvisionnement.configurer` ; absent, aucune commande n'est proposée. */
  readonly onRegler: (() => void) | undefined;
}

/**
 * Canal d'envoi du fournisseur (maquette 12) : courriel avisé de chaque bon, ou portail seulement ; un bon envoyé ne se modifie
 * plus.
 */
export function BandeauCanal({ fournisseur, canal, onRegler }: Proprietes) {
  const { t } = useTranslation();
  const courriel = canal?.courriel ?? "";
  return (
    <div className="bandeau-version">
      <p>{t("approvisionnement.canal.bandeau")}</p>
      <span>{courriel !== "" ? t("approvisionnement.canal.courrielEt", { courriel }) : t("approvisionnement.canal.portail")}</span>
      <span>{t("approvisionnement.canal.fige")}</span>
      {onRegler !== undefined && canal !== undefined && (
        <button type="button" onClick={onRegler}>{t("approvisionnement.canal.regler", { fournisseur })}</button>)}
    </div>
  );
}

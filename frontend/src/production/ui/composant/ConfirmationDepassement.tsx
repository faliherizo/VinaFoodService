import { useTranslation } from "react-i18next";

interface Proprietes {
  /** Portions produites enregistrées pour ce mets ; nul si aucune production n'est connue de l'écran. */
  readonly produite: number | null;
  readonly enCours: boolean;
  readonly onConfirmer: () => void;
  readonly onRevenir: () => void;
}

/** EF-63 : la perte dépasse la production enregistrée ; l'utilisateur confirme ou corrige sa quantité. */
export function ConfirmationDepassement({ produite, enCours, onConfirmer, onRevenir }: Proprietes) {
  const { t, i18n } = useTranslation();
  const message = produite === null ? t("production.perte.depassementSansProduction")
    : t("production.perte.depassement", { quantite: new Intl.NumberFormat(i18n.language).format(produite) });
  return (
    <div role="alert" className="avertissement">
      <p>{message}</p>
      <div className="actions">
        <button type="button" className="principal" disabled={enCours} onClick={onConfirmer}>{t("production.perte.confirmer")}</button>
        <button type="button" onClick={onRevenir}>{t("production.perte.revenir")}</button>
      </div>
    </div>
  );
}

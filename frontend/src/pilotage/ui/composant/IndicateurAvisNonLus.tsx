import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { useAvisNonLus } from "../../application/cas-utilisation/useAbonnementsAlertes";
import { useFluxAvisNonLus } from "../../application/cas-utilisation/useFluxAvisNonLus";

/** Ancre de la section « Mes avis » de l'écran des alertes. */
export const ANCRE_MES_AVIS = "mes-avis";

/**
 * Compteur de mes avis d'alertes non lus, dans l'en-tête de chaque écran (VF-56, ADR 0184) : un lien vers « Mes avis », dont le texte
 * dit le nombre (« 3 avis non lus ») et dont tout changement est annoncé poliment. Tant que le compte n'est pas lu, ou s'il échoue,
 * rien n'est affiché : l'en-tête ne porte jamais un chiffre faux, et la liste reste atteignable par l'écran des alertes. Région
 * « aria-live » sans rôle « status » : chaque écran garde son seul message d'état, que les essais et les lecteurs d'écran visent.
 * Le nombre est poussé par le serveur dès l'émission ou la lecture d'un avis (VF-77, ADR 0194) : un nombre inchangé ne touche
 * pas le texte, donc rien n'est annoncé ; une annonce ne suit qu'un vrai changement.
 */
export function IndicateurAvisNonLus() {
  const { t } = useTranslation();
  const compteur = useAvisNonLus();
  useFluxAvisNonLus();
  if (compteur.data === undefined) return null;
  return (
    <span className="avis-en-tete" aria-live="polite">
      <Link to={`/alertes#${ANCRE_MES_AVIS}`}>{t("pilotage.alertes.avis.nonLus", { count: compteur.data })}</Link>
    </span>
  );
}

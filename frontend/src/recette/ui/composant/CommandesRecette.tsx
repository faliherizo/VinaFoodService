import { useTranslation } from "react-i18next";
import { Link, useNavigate } from "react-router";
import { useOuvrirVersion } from "../../application/cas-utilisation/useRecette";
import type { Recette } from "../../domaine/modele/Recette";
import { commandesPermises, type Droits } from "../../domaine/regle/versions";
import { AlerteEcriture } from "./AlerteEcriture";

interface Proprietes {
  readonly recette: Recette;
  readonly droits: Droits;
  readonly onActiver: () => void;
  readonly onModifierFiche: () => void;
}

/**
 * Commandes de la fiche (CA-5, CA-6, CA-3) : « Nouvelle version » ouvre un brouillon puis sa page ; « Modifier le brouillon » y
 * mène ; « Activer le brouillon » et « Modifier la fiche » ouvrent leur modale (tenue par la page). « Imprimer » (VF-04b) imprime la
 * fiche avec sa photographie courante, sans la navigation ni les commandes.
 */
export function CommandesRecette({ recette, droits, onActiver, onModifierFiche }: Proprietes) {
  const { t } = useTranslation();
  const naviguer = useNavigate();
  const ouverture = useOuvrirVersion(recette.id);
  const commandes = commandesPermises(recette, droits);
  const brouillon = `/planification/recettes/${encodeURIComponent(recette.id)}/brouillon`;
  const ouvrir = () => { ouverture.mutate(recette.version, { onSuccess: () => { void naviguer(brouillon); } }); };
  return (
    <>
      {ouverture.isError && <AlerteEcriture erreur={ouverture.error} onRechargee={ouverture.reset} />}
      <div className="actions commandes-recette" role="group" aria-label={t("recette.fiche.commandes")}>
        {commandes.nouvelleVersion && <button type="button" className="principal" onClick={ouvrir}
          disabled={ouverture.isPending}>{t("recette.fiche.nouvelleVersion")}</button>}
        {commandes.modifierBrouillon && <Link className="bouton" to={brouillon}>{t("recette.fiche.modifierBrouillon")}</Link>}
        {commandes.activerBrouillon && <button type="button" className="principal" onClick={onActiver}>
          {t("recette.fiche.activerBrouillon")}</button>}
        {commandes.modifierFiche && <button type="button" onClick={onModifierFiche}>{t("recette.fiche.modifierFiche")}</button>}
        <button type="button" onClick={() => { window.print(); }}>{t("recette.fiche.imprimer")}</button>
      </div>
    </>
  );
}

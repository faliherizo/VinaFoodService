import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAlertes } from "../../application/cas-utilisation/useAlertes";
import { ALERTES_DE_LA_CARTE, cheminAlerte, sansFiltre } from "../../domaine/regle/alertes";
import { useFormatsAlertes } from "./useFormatsAlertes";

/**
 * Carte « Alertes » du tableau de bord (maquette 01) : les alertes actives les plus graves, chacune lue d'une traite avec son
 * lien « Voir », puis « Toutes les alertes (n) ». Sans site où une alerte est lisible, la carte n'apparaît pas.
 */
export function CarteAlertes() {
  const formats = useFormatsAlertes();
  const { t } = formats;
  const alertes = useAlertes(sansFiltre(), 1, ALERTES_DE_LA_CARTE);
  if (alertes.isSuccess && alertes.data.sites.length === 0) return null;
  return (
    <section className="carte carte-alertes" aria-labelledby="titre-carte-alertes" aria-busy={alertes.isPending}>
      <h2 id="titre-carte-alertes">{t("pilotage.alertes.carte")}</h2>
      {alertes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {alertes.isError && <AlerteErreur erreur={alertes.error} />}
      {alertes.isSuccess && alertes.data.alertes.length === 0 && <p>{t("pilotage.alertes.aucune")}</p>}
      {alertes.isSuccess && alertes.data.alertes.length > 0 && (
        <ul className="liste-alertes">
          {alertes.data.alertes.map((alerte) => (
            <li key={alerte.cle}>
              <span>{formats.phrase(alerte)}</span>
              <Link to={cheminAlerte(alerte)}>
                {t("pilotage.alertes.voir")}{" "}<span className="visuellement-masque">{t("pilotage.alertes.voirNom", { nom: alerte.nomObjet })}</span>
              </Link>
            </li>
          ))}
        </ul>
      )}
      {alertes.isSuccess && <Link to="/alertes">{t("pilotage.alertes.toutes", { count: alertes.data.total })}</Link>}
    </section>
  );
}

import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Avenant } from "../../domaine/modele/Commande";
import { instantLisible } from "../../domaine/regle/commandes";

/** Un avenant : numéro, auteur, moment, motif et lignes changées (avant, après). */
function FicheAvenant({ avenant }: { readonly avenant: Avenant }) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  return (
    <li>
      <h3>{t("approvisionnement.cycle.avenants.numero", { numero: avenant.numero })}</h3>
      <p>{t("approvisionnement.cycle.avenants.par", { auteur: avenant.par, le: instantLisible(avenant.le, i18n.language) })}</p>
      <p>{t("approvisionnement.cycle.avenants.motif", { motif: avenant.motif })}</p>
      <table className="tableau-empile">
        <caption>{t("approvisionnement.cycle.avenants.legende", { numero: avenant.numero })}</caption>
        <thead>
          <tr>
            <th scope="col">{t("approvisionnement.cycle.avenants.denree")}</th>
            <th scope="col" className="nombre">{t("approvisionnement.cycle.avenants.avant")}</th>
            <th scope="col" className="nombre">{t("approvisionnement.cycle.avenants.apres")}</th>
          </tr>
        </thead>
        <tbody>
          {avenant.lignes.map((ligne) => (
            <tr key={ligne.denreeId}>
              <th scope="row">{ligne.denree || t("approvisionnement.inconnu")}</th>
              <td className="nombre" data-libelle={t("approvisionnement.cycle.avenants.avant")}>{nombre(ligne.avant)}</td>
              <td className="nombre" data-libelle={t("approvisionnement.cycle.avenants.apres")}>{nombre(ligne.apres)}</td>
            </tr>))}
        </tbody>
      </table>
    </li>
  );
}

/** Historique des avenants d'une commande (VF-92, CA-10), du plus récent au plus ancien ; rien sans avenant. */
export function HistoriqueAvenants({ avenants }: { readonly avenants: readonly Avenant[] }) {
  const { t } = useTranslation();
  if (avenants.length === 0) return null;
  return (
    <section aria-labelledby="titre-avenants">
      <h2 id="titre-avenants">{t("approvisionnement.cycle.avenants.titre")}</h2>
      <ol>{avenants.map((avenant) => <FicheAvenant key={avenant.numero} avenant={avenant} />)}</ol>
    </section>
  );
}

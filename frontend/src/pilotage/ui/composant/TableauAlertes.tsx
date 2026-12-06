import { Link } from "react-router";
import type { Alerte } from "../../domaine/modele/Alerte";
import { cheminAlerte } from "../../domaine/regle/alertes";
import { FacteursAlerte } from "./FacteursAlerte";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface Proprietes {
  readonly alertes: readonly Alerte[];
  readonly formats: FormatsAlertes;
  readonly enCours: boolean;
  readonly onVue: (alerte: Alerte) => void;
  readonly onTraiter: (alerte: Alerte) => void;
}

function Actions({ alerte, formats, enCours, onVue, onTraiter }: Omit<Proprietes, "alertes"> & { readonly alerte: Alerte }) {
  const { t } = formats;
  return (
    <div className="actions">
      <Link to={cheminAlerte(alerte)} className="bouton">
        {t("pilotage.alertes.voir")}{" "}<span className="visuellement-masque">{t("pilotage.alertes.voirNom", { nom: alerte.nomObjet })}</span>
      </Link>
      {alerte.etat === "NOUVELLE" && (
        <button type="button" disabled={enCours} onClick={() => { onVue(alerte); }}>
          {t("pilotage.alertes.marquerVue")}{" "}<span className="visuellement-masque">{alerte.nomObjet}</span>
        </button>
      )}
      {alerte.etat !== "TRAITEE" && (
        <button type="button" disabled={enCours} onClick={() => { onTraiter(alerte); }}>
          {t("pilotage.alertes.traiter")}{" "}<span className="visuellement-masque">{alerte.nomObjet}</span>
        </button>
      )}
    </div>
  );
}

/** Alertes de la page (genre, objet, site, date, état) ; sous 36 rem, chaque ligne devient une carte libellée (1.4.10). */
export function TableauAlertes({ alertes, formats, enCours, onVue, onTraiter }: Proprietes) {
  const { t } = formats;
  return (
    <table className="tableau-empile tableau-alertes">
      <caption>{t("pilotage.alertes.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("pilotage.alertes.colonne.genre")}</th>
          <th scope="col">{t("pilotage.alertes.colonne.objet")}</th>
          <th scope="col">{t("pilotage.alertes.colonne.site")}</th>
          <th scope="col">{t("pilotage.alertes.colonne.date")}</th>
          <th scope="col">{t("pilotage.alertes.colonne.etat")}</th>
          <th scope="col">{t("pilotage.alertes.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {alertes.map((alerte) => (
          <tr key={alerte.cle}>
            <th scope="row">
              {t(`pilotage.alertes.gravite.${alerte.gravite}`)} · {t(`pilotage.alertes.type.${alerte.type}`)}
            </th>
            <td data-libelle={t("pilotage.alertes.colonne.objet")}>
              {alerte.nomObjet}
              <FacteursAlerte alerte={alerte} formats={formats} />
            </td>
            <td data-libelle={t("pilotage.alertes.colonne.site")}>{alerte.nomSite}</td>
            <td data-libelle={t("pilotage.alertes.colonne.date")}>{alerte.echeance === null ? t("pilotage.alertes.sansEcheance") : formats.date(alerte.echeance)}</td>
            <td data-libelle={t("pilotage.alertes.colonne.etat")}><span className="pastille">{t(`pilotage.alertes.etat.${alerte.etat}`)}</span></td>
            <td data-libelle={t("pilotage.alertes.colonne.actions")}>
              <Actions alerte={alerte} formats={formats} enCours={enCours} onVue={onVue} onTraiter={onTraiter} />
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

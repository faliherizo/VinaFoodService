import { useTranslation } from "react-i18next";
import type { Commande } from "../../domaine/modele/Commande";
import { instantLisible } from "../../domaine/regle/commandes";

interface Proprietes {
  readonly commande: Commande;
  readonly enCours: boolean;
  /** Renvoi, avec `approvisionnement.valider` ; absent, aucune commande n'est proposée. */
  readonly onRenvoyer: (() => void) | undefined;
}

/** « Envoi en échec » (VF-92, EF-37) : canaux dont l'envoi a échoué, depuis quand, et « Renvoyer » sur ces seuls canaux. */
export function BandeauEnvoiEchec({ commande, enCours, onRenvoyer }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <section className="bandeau-version" aria-labelledby="titre-envoi-echec">
      <h2 id="titre-envoi-echec">{t("approvisionnement.cycle.echec.titre")}</h2>
      <ul>
        {commande.echecsEnvoi.map((echec) => (
          <li key={echec.canal}>{t("approvisionnement.cycle.echec.canal", { canal: t(`approvisionnement.cycle.canal.${echec.canal}`),
            le: instantLisible(echec.le, i18n.language) })}</li>))}
      </ul>
      <p>{t("approvisionnement.cycle.echec.explication")}</p>
      {onRenvoyer !== undefined && (
        <button type="button" className="principal" disabled={enCours} onClick={onRenvoyer}>
          {t("approvisionnement.cycle.echec.renvoyer", { numero: commande.numero })}</button>)}
    </section>
  );
}

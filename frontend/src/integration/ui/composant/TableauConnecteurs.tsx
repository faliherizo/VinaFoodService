import { useTranslation } from "react-i18next";
import type { ConnecteurFournisseur } from "../../domaine/modele/Echanges";
import { etatConnecteur, instantDe } from "../../domaine/regle/echanges";

/** Actions offertes sur un connecteur ; absentes sans `integration.connecter`, sauf le journal. */
export interface ActionsConnecteur {
  readonly onJournal: (connecteur: ConnecteurFournisseur) => void;
  readonly onRegler?: ((connecteur: ConnecteurFournisseur) => void) | undefined;
  readonly onTirer?: ((connecteur: ConnecteurFournisseur) => void) | undefined;
  readonly onTester?: ((connecteur: ConnecteurFournisseur) => void) | undefined;
}

interface Proprietes extends ActionsConnecteur {
  readonly connecteurs: readonly ConnecteurFournisseur[];
  readonly maintenant: Date;
}

type Colonnes = Readonly<Record<"fournisseur" | "protocole" | "echanges" | "etat" | "succes" | "prochain" | "quarantaine" | "actions", string>>;

interface ProprietesRangee extends ActionsConnecteur {
  readonly connecteur: ConnecteurFournisseur;
  readonly colonnes: Colonnes;
  readonly maintenant: Date;
}

function Actions({ connecteur, onJournal, onRegler, onTirer, onTester }: ActionsConnecteur & { readonly connecteur: ConnecteurFournisseur }) {
  const { t } = useTranslation();
  const nom = connecteur.fournisseurNom;
  return (
    <div className="actions">
      {onRegler !== undefined && <button type="button" onClick={() => onRegler(connecteur)}
        aria-label={t("integration.echanges.connecteurs.reglerLe", { nom })}>{t("integration.echanges.connecteurs.regler")}</button>}
      {onTirer !== undefined && connecteur.reglage.capacites.includes("PRIX") && <button type="button" onClick={() => onTirer(connecteur)}
        aria-label={t("integration.echanges.connecteurs.tirerDe", { nom })}>{t("integration.echanges.connecteurs.tirer")}</button>}
      {onTester !== undefined && <button type="button" onClick={() => onTester(connecteur)}
        aria-label={t("integration.echanges.connecteurs.testerLe", { nom })}>{t("integration.echanges.connecteurs.tester")}</button>}
      <button type="button" onClick={() => onJournal(connecteur)}
        aria-label={t("integration.echanges.connecteurs.journalDe", { nom })}>{t("integration.echanges.connecteurs.journal")}</button>
    </div>
  );
}

function Rangee({ connecteur, colonnes, maintenant, ...actions }: ProprietesRangee) {
  const { t, i18n } = useTranslation();
  const { reglage, sante } = connecteur;
  return (
    <tr>
      <td data-libelle={colonnes.fournisseur}>{connecteur.fournisseurNom}</td>
      <td data-libelle={colonnes.protocole}>{t(`integration.echanges.protocoles.${reglage.protocole}`, { defaultValue: reglage.protocole })}</td>
      <td data-libelle={colonnes.echanges}>{reglage.capacites.map((capacite) => t(`integration.echanges.capacite.${capacite}`)).join(", ")}</td>
      <td data-libelle={colonnes.etat}>{t(`integration.echanges.etat.${etatConnecteur(connecteur, maintenant)}`)}
        {sante.dernierCode !== null && <> — {t(`commun.erreur.${sante.dernierCode}`, { defaultValue: sante.dernierCode })}</>}</td>
      <td data-libelle={colonnes.succes}>{instantDe(sante.dernierSucces, i18n.language)}</td>
      <td data-libelle={colonnes.prochain}>{reglage.frequenceHeures === 0 ? t("integration.echanges.connecteurs.aLaDemande")
        : instantDe(sante.prochainTirage, i18n.language)}</td>
      <td data-libelle={colonnes.quarantaine}>{sante.quarantaine}</td>
      <td data-libelle={colonnes.actions}><Actions connecteur={connecteur} {...actions} /></td>
    </tr>
  );
}

/** Tableau de bord des connecteurs : stratégie, échanges, état écrit, dernier succès, prochain tirage, lignes en quarantaine. */
export function TableauConnecteurs({ connecteurs, maintenant, ...actions }: Proprietes) {
  const { t } = useTranslation();
  const libelle = (cle: string) => t(`integration.echanges.connecteurs.colonne.${cle}`);
  const colonnes: Colonnes = { fournisseur: libelle("fournisseur"), protocole: libelle("protocole"), echanges: libelle("echanges"),
    etat: libelle("etat"), succes: libelle("succes"), prochain: libelle("prochain"), quarantaine: libelle("quarantaine"),
    actions: libelle("actions") };
  return (
    <table className="tableau-empile">
      <thead><tr>{Object.values(colonnes).map((texte) => <th key={texte} scope="col">{texte}</th>)}</tr></thead>
      <tbody>
        {connecteurs.map((connecteur) => (
          <Rangee key={connecteur.fournisseur} connecteur={connecteur} colonnes={colonnes} maintenant={maintenant} {...actions} />
        ))}
      </tbody>
    </table>
  );
}

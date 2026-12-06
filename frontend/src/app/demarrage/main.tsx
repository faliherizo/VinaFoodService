import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { createBrowserRouter, RouterProvider } from "react-router";
import { AuthentificationNavigateur } from "../../commun/infrastructure/authentification/AuthentificationNavigateur";
import { creerI18n } from "../../commun/i18n/configuration/creerI18n";
import { creerDependances } from "../composition/creerDependances";
import { routes } from "../routes/routes";
import { Application } from "./Application";
import "./styles.css";

const i18n = creerI18n(navigator.language === "en-CA" ? "en-CA" : "fr-CA");
const jetonDeveloppement: unknown = import.meta.env["VITE_JETON_DEVELOPPEMENT"];
/**
 * Session de l'onglet (MT-02 ter) : jeton ouvert par la page de connexion, sinon jeton initial de développement (Vite, conteneur
 * de démonstration, E2E). Une session fermée ou expirée renvoie à la connexion.
 */
const session = new AuthentificationNavigateur(sessionStorage, typeof jetonDeveloppement === "string" ? jetonDeveloppement : "");
const racine = document.getElementById("racine");
if (racine !== null) {
  createRoot(racine).render(
    <StrictMode>
      <Application dependances={creerDependances(session, () => i18n.language)} i18n={i18n}>
        <RouterProvider router={createBrowserRouter(routes)} />
      </Application>
    </StrictMode>,
  );
}

/**
 * Service worker (VF-15, ADR 0153) : coquille de l'application disponible hors ligne. Enregistré dans la version construite
 * seulement, pour que le serveur de développement de Vite serve toujours les sources fraîches.
 */
if (import.meta.env.PROD && "serviceWorker" in navigator) {
  window.addEventListener("load", () => { void navigator.serviceWorker.register("/service-worker.js"); });
}

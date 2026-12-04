'use strict';
// Sonde de disponibilité (VF-33, ENF-13). Elle s'exécute depuis la région de relève : une panne de la région principale reste
// donc visible. Elle lit la route de santé du site public et échoue sur tout statut autre que 200.
const synthetics = require('Synthetics');

const exigerStatut200 = async (reponse) => {
  if (reponse.statusCode !== 200) {
    throw new Error(`Statut ${reponse.statusCode} au lieu de 200`);
  }
};

exports.handler = async () => {
  const adresse = new URL(process.env.URL_SONDE);
  const requete = { hostname: adresse.hostname, method: 'GET', path: adresse.pathname, port: 443, protocol: 'https:' };
  await synthetics.executeHttpStep('sante', requete, exigerStatut200);
};

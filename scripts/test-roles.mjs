// Test d'intégration des rôles contre le back Spring Boot démarré.
//   cd scripts && node test-roles.mjs            (API=http://localhost:8080 par défaut)
// Utilise les comptes de démonstration (admin, rh, ahmed, mariem – mot de passe DevTec@2026).
// Les données créées pendant le test (évaluation, tâche) sont supprimées à la fin.
const BASE = process.env.API || 'http://localhost:8080'
const PWD = process.env.DEMO_PWD || 'DevTec@2026'
const res = []
const check = (nom, cond, info = '') => { res.push(cond); console.log(`${cond ? '✓' : '✗'} ${nom}${cond ? '' : '   → ' + info}`) }

async function call(method, path, token, body) {
  const r = await fetch(BASE + path, { method, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  let j = null; try { j = await r.json() } catch { /* corps vide */ }
  return { status: r.status, body: j }
}
const login = (l, espace) => call('POST', '/api/auth/login', null, { login: l, mdp: PWD, espace })

const T = {}
for (const [l, espace] of [['admin', 'ADMIN'], ['rh', 'RH'], ['ahmed', 'MENTOR'], ['mariem', 'MENTOR']]) {
  const r = await login(l, espace)
  check(`Connexion de ${l} dans l'espace ${espace}`, r.status === 200 && r.body?.role === espace, `${r.status} ${JSON.stringify(r.body)}`)
  T[l] = r.body?.token
}
if (!T.ahmed || !T.mariem || !T.rh || !T.admin) { console.log('\nConnexion impossible : back démarré ? données de démo présentes ?'); process.exit(2) }

console.log('\n— Connexion par espace')
for (const [l, mauvais] of [['ahmed', 'RH'], ['ahmed', 'ADMIN'], ['mariem', 'RH'], ['rh', 'MENTOR'], ['admin', 'MENTOR']]) {
  const r = await login(l, mauvais)
  check(`${l} refusé dans l'espace ${mauvais} (403)`, r.status === 403, r.status)
}
check('Connexion sans espace précisé toujours acceptée (compatibilité)', (await login('ahmed')).status === 200)
check('Mauvais mot de passe → 401', (await call('POST', '/api/auth/login', null, { login: 'ahmed', mdp: 'faux', espace: 'MENTOR' })).status === 401)

console.log('\n— Rôle MENTOR bien enregistré en base (via /api/me)')
for (const l of ['ahmed', 'mariem']) { const r = await call('GET', '/api/me', T[l]); check(`${l} a le rôle MENTOR`, r.body?.role === 'MENTOR', JSON.stringify(r.body)) }

console.log('\n— Matrice des accès  [anonyme, admin, rh, ahmed, mariem]')
const ordre = [null, T.admin, T.rh, T.ahmed, T.mariem]
const MATRICE = [
  ['/api/me', [401, 200, 200, 200, 200]],
  ['/api/dashboard', [401, 200, 200, 403, 403]],
  ['/api/projets', [401, 200, 200, 403, 403]],
  ['/api/candidatures', [401, 200, 200, 403, 403]],
  ['/api/conventions', [401, 200, 200, 403, 403]],
  ['/api/mentors', [401, 200, 200, 403, 403]],
  ['/api/comptes', [401, 200, 403, 403, 403]],
  ['/api/mentor/dashboard', [401, 403, 403, 200, 200]],
  ['/api/mentor/stagiaires', [401, 403, 403, 200, 200]],
  ['/api/mentor/projets', [401, 403, 403, 200, 200]],
  ['/api/mentor/evaluations', [401, 403, 403, 200, 200]],
]
for (const [path, attendu] of MATRICE) {
  const obtenu = []
  for (const t of ordre) obtenu.push((await call('GET', path, t)).status)
  check(`GET ${path}  attendu ${attendu.join('/')}`, attendu.every((a, i) => a === obtenu[i]), `obtenu ${obtenu.join('/')}`)
}

console.log('\n— Isolation entre mentors')
const sa = (await call('GET', '/api/mentor/stagiaires', T.ahmed)).body || []
const sm = (await call('GET', '/api/mentor/stagiaires', T.mariem)).body || []
check('ahmed et mariem ne partagent aucun stagiaire', !sa.some(a => sm.some(m => m.numeroConvention === a.numeroConvention)))
if (sa[0]) {
  const n = sa[0].numeroConvention
  check(`ahmed ouvre son stagiaire ${n}`, (await call('GET', `/api/mentor/stagiaires/${n}`, T.ahmed)).status === 200)
  check(`mariem ne peut pas ouvrir le stagiaire ${n} d'ahmed (403)`, (await call('GET', `/api/mentor/stagiaires/${n}`, T.mariem)).status === 403)
  check(`mariem ne peut pas lire la convention ${n} (403)`, (await call('GET', `/api/conventions/${n}`, T.mariem)).status === 403)
  check(`mariem ne peut pas lire les évaluations de ${n} (403)`, (await call('GET', `/api/conventions/${n}/evaluations`, T.mariem)).status === 403)
  check(`le RH peut lire les évaluations de ${n}`, (await call('GET', `/api/conventions/${n}/evaluations`, T.rh)).status === 200)
}
if (sm[0]) {
  const n = sm[0].numeroConvention
  check(`ahmed ne peut pas ouvrir le stagiaire ${n} de mariem (403)`, (await call('GET', `/api/mentor/stagiaires/${n}`, T.ahmed)).status === 403)
  const tache = sm[0].taches?.[0]
  if (tache) check("ahmed ne peut pas modifier l'avancement d'un stagiaire de mariem (403)", (await call('PATCH', `/api/mentor/avancements/${tache.id}`, T.ahmed, { statut: 'EN_COURS' })).status === 403)
}

console.log('\n— Cycle de vie : évaluation et tâche (nettoyées à la fin)')
const actif = sa.find(s => s.statutConvention === 'ACTIVE')
if (actif) {
  const body = { type: 'HEBDOMADAIRE', numeroSemaine: 59, noteTechnique: 4, noteAutonomie: 4, noteCommunication: 4, notePonctualite: 4, commentaire: 'Test automatique des rôles', pointsForts: '', axesAmelioration: '' }
  const c = await call('POST', `/api/mentor/stagiaires/${actif.numeroConvention}/evaluations`, T.ahmed, body)
  check('ahmed crée une évaluation pour son stagiaire (201)', c.status === 201 && c.body?.noteGlobale === 16, `${c.status} ${JSON.stringify(c.body)}`)
  check('même semaine : doublon refusé (409)', (await call('POST', `/api/mentor/stagiaires/${actif.numeroConvention}/evaluations`, T.ahmed, body)).status === 409)
  check("mariem ne peut pas évaluer le stagiaire d'ahmed (403)", (await call('POST', `/api/mentor/stagiaires/${actif.numeroConvention}/evaluations`, T.mariem, { ...body, numeroSemaine: 58 })).status === 403)
  check("mariem ne peut pas supprimer l'évaluation d'ahmed (403)", (await call('DELETE', `/api/mentor/evaluations/${c.body?.id}`, T.mariem)).status === 403)
  check("ahmed supprime son évaluation de test (204)", (await call('DELETE', `/api/mentor/evaluations/${c.body?.id}`, T.ahmed)).status === 204)
  const t = await call('POST', `/api/mentor/projets/${actif.idProjet}/taches`, T.ahmed, { libelle: 'Tâche de test rôles' })
  check('ahmed ajoute une tâche à son projet (201)', t.status === 201, JSON.stringify(t.body))
  check("mariem ne peut pas modifier la tâche d'ahmed (403)", (await call('PUT', `/api/mentor/taches/${t.body?.id}`, T.mariem, { libelle: 'Intrus' })).status === 403)
  check('ahmed supprime sa tâche de test (204)', (await call('DELETE', `/api/mentor/taches/${t.body?.id}`, T.ahmed)).status === 204)
} else console.log('(aucun stagiaire ACTIF pour ahmed : cycle évaluation/tâche ignoré)')

const ko = res.filter(x => !x).length
console.log(`\nRésultat : ${res.length - ko}/${res.length} contrôles réussis`)
process.exit(ko ? 1 : 0)

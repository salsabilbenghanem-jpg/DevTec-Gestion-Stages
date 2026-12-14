// Diagnostic de connexion : teste réellement chaque compte de démonstration contre ton back démarré.
//   cd scripts && node diagnostic-login.mjs          (API=http://localhost:8080 par défaut)
const API = process.env.API || 'http://localhost:8080'
const FRONT = process.env.FRONT || 'http://localhost:5173'
const PWD = process.env.DEMO_PWD || 'DevTec@2026'
const COMPTES = [['admin', 'ADMIN'], ['rh', 'RH'], ['ahmed', 'MENTOR'], ['mariem', 'MENTOR'], ['karim', 'MENTOR']]
const AIDE = {
  0: "Back injoignable : démarre-le (mvnw.cmd spring-boot:run) et attends « Started GestionStagesApplication ».",
  401: "Compte absent OU mot de passe différent de celui en base. Regarde dans la console du back le tableau « DIAGNOSTIC DES COMPTES » (devtec.seed doit valoir true).",
  403: "Compte désactivé (colonne actif = 0) OU compte d'un autre espace. Le message ci-dessus précise lequel.",
  400: "Données envoyées invalides (champ login ou mdp vide).",
  500: "Erreur interne du back : ouvre la console Spring Boot et lis la première ligne « Caused by ».",
}
async function post(url, body) {
  try {
    const r = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })
    let j = null; try { j = await r.json() } catch { /* vide */ }
    return { status: r.status, body: j }
  } catch (e) { return { status: 0, body: { message: e.cause?.code || e.message } } }
}
console.log(`API testée : ${API}\n`)
let ok = 0
const stats = await fetch(API + '/api/public/stats').then(r => r.status).catch(() => 0)
console.log(`1) Le back répond-il ?  GET /api/public/stats → ${stats === 200 ? '✓ 200' : '✗ ' + stats}`)
if (stats !== 200) { console.log('   ' + AIDE[stats === 0 ? 0 : 500]); process.exit(2) }
const viaFront = await fetch(FRONT + '/api/public/stats').then(r => r.status).catch(() => 0)
console.log(`2) Le front (proxy Vite) joint-il le back ?  ${FRONT}/api/public/stats → ${viaFront === 200 ? '✓ 200' : viaFront === 0 ? '(front non lancé : ignoré)' : '✗ ' + viaFront}\n`)
console.log('3) Connexion de chaque compte dans SON espace :')
for (const [login, espace] of COMPTES) {
  const r = await post(API + '/api/auth/login', { login, mdp: PWD, espace })
  const bon = r.status === 200 && r.body?.role === espace && r.body?.token
  if (bon) ok++
  console.log(`   ${bon ? '✓' : '✗'} ${login.padEnd(7)} ${espace.padEnd(7)} → HTTP ${r.status}${bon ? ` · rôle ${r.body.role} · jeton reçu` : ` · ${r.body?.message ?? ''}`}`)
  if (!bon) console.log(`        ↳ ${AIDE[r.status] ?? 'Réponse inattendue.'}`)
}
console.log(`\nRésultat : ${ok}/${COMPTES.length} comptes se connectent.`)
process.exit(ok === COMPTES.length ? 0 : 1)

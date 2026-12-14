import { Navigate, Route, Routes } from 'react-router-dom'
import { RequireRole, homeFor, useAuth } from './lib/auth'
import { AppLayout, PublicLayout } from './components/Layouts'
import Home from './pages/Home'
import Catalogue from './pages/Catalogue'
import ProjetPublic from './pages/ProjetPublic'
import Postuler from './pages/Postuler'
import Login from './pages/Login'
import Connexion from './pages/Connexion'
import Dashboard from './pages/app/Dashboard'
import Projets from './pages/app/Projets'
import ProjetForm from './pages/app/ProjetForm'
import ProjetDetail from './pages/app/ProjetDetail'
import ProjetFiche from './pages/app/ProjetFiche'
import Candidatures from './pages/app/Candidatures'
import CandidatureDetail from './pages/app/CandidatureDetail'
import Conventions from './pages/app/Conventions'
import ConventionView from './pages/app/ConventionView'
import Mentors from './pages/app/Mentors'
import Competences from './pages/app/Competences'
import Comptes from './pages/app/Comptes'
import MentorDashboard from './pages/mentor/MentorDashboard'
import MesStagiaires from './pages/mentor/MesStagiaires'
import StagiaireDetail from './pages/mentor/StagiaireDetail'
import MesProjets from './pages/mentor/MesProjets'
import Evaluations from './pages/mentor/Evaluations'
import Profil from './pages/app/Profil'
import type { Role } from './lib/types'

const RH: Role[] = ['RH', 'ADMIN']
const rh = (el: JSX.Element) => <RequireRole roles={RH}>{el}</RequireRole>

export default function App() {
  const { session } = useAuth()
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route path="/" element={<Home />} />
        <Route path="/catalogue" element={<Catalogue />} />
        <Route path="/catalogue/:id" element={<ProjetPublic />} />
        <Route path="/postuler/:id" element={<Postuler />} />
      </Route>
      <Route path="/connexion" element={session ? <Navigate to={homeFor(session.role)} replace /> : <Connexion />} />
      <Route path="/connexion/:espace" element={<Login />} />

      <Route path="/app" element={<RequireRole><AppLayout /></RequireRole>}>
        <Route index element={rh(<Dashboard />)} />
        <Route path="projets" element={rh(<Projets />)} />
        <Route path="projets/:id" element={rh(<ProjetDetail />)} />
        <Route path="projets/:id/modifier" element={rh(<ProjetForm />)} />
        <Route path="projets/:id/fiche" element={rh(<ProjetFiche />)} />
        <Route path="candidatures" element={rh(<Candidatures />)} />
        <Route path="candidatures/:id" element={rh(<CandidatureDetail />)} />
        <Route path="conventions" element={rh(<Conventions />)} />
        <Route path="conventions/:numero" element={<ConventionView />} />
        <Route path="mentors" element={rh(<Mentors />)} />
        <Route path="competences" element={rh(<Competences />)} />
        <Route path="comptes" element={<RequireRole roles={['ADMIN']}><Comptes /></RequireRole>} />
        <Route path="mentor" element={<RequireRole roles={['MENTOR']}><MentorDashboard /></RequireRole>} />
        <Route path="mentor/stagiaires" element={<RequireRole roles={['MENTOR']}><MesStagiaires /></RequireRole>} />
        <Route path="mentor/stagiaires/:numero" element={<RequireRole roles={['MENTOR']}><StagiaireDetail /></RequireRole>} />
        <Route path="mentor/projets" element={<RequireRole roles={['MENTOR']}><MesProjets /></RequireRole>} />
        <Route path="mentor/projets/nouveau" element={<RequireRole roles={['MENTOR']}><ProjetForm mentorMode /></RequireRole>} />
        <Route path="mentor/evaluations" element={<RequireRole roles={['MENTOR']}><Evaluations /></RequireRole>} />
        <Route path="profil" element={<Profil />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

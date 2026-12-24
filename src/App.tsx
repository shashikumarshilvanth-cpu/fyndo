import { Route, Routes } from 'react-router-dom'
import { SiteLayout } from './components/SiteLayout'
import Home from './pages/Home'
import Browse from './pages/Browse'
import ReportForm from './pages/ReportForm'
import ItemDetail from './pages/ItemDetail'
import AuthPages from './pages/AuthPages'
import HowItWorks from './pages/HowItWorks'
import Dashboard from './pages/Dashboard'
import LegalPage from './pages/LegalPage'
import NotFound from './pages/NotFound'
import Matches from './pages/Matches'

export default function App() {
  return <Routes><Route element={<SiteLayout />}>
    <Route index element={<Home />} />
    <Route path="browse" element={<Browse />} />
    <Route path="report/:type" element={<ReportForm />} />
    <Route path="items/:id" element={<ItemDetail />} />
    <Route path="how-it-works" element={<HowItWorks />} />
    <Route path="login" element={<AuthPages />} />
    <Route path="register" element={<AuthPages />} />
    <Route path="forgot-password" element={<AuthPages />} />
    <Route path="profile-setup" element={<AuthPages />} />
    <Route path="dashboard" element={<Dashboard />} />
    <Route path="matches" element={<Matches />} />
    <Route path="privacy" element={<LegalPage />} />
    <Route path="terms" element={<LegalPage />} />
    <Route path="safety" element={<LegalPage />} />
    <Route path="*" element={<NotFound />} />
  </Route></Routes>
}

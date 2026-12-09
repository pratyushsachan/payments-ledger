import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { RequireAuth } from './auth/RequireAuth'
import Navbar from './components/Navbar'
import PageTransition from './components/PageTransition'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import AccountsPage from './pages/AccountsPage'
import TransferPage from './pages/TransferPage'
import TransfersPage from './pages/TransfersPage'
import TransferDetailPage from './pages/TransferDetailPage'
import ReconciliationPage from './pages/ReconciliationPage'

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Navbar />
        <Routes>
          <Route path="/" element={<Navigate to="/accounts" replace />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/accounts" element={<RequireAuth><PageTransition><AccountsPage /></PageTransition></RequireAuth>} />
          <Route path="/transfer" element={<RequireAuth><PageTransition><TransferPage /></PageTransition></RequireAuth>} />
          <Route path="/transfers" element={<RequireAuth><PageTransition><TransfersPage /></PageTransition></RequireAuth>} />
          <Route path="/transfers/:id" element={<RequireAuth><PageTransition><TransferDetailPage /></PageTransition></RequireAuth>} />
          <Route path="/reconciliation" element={<RequireAuth><PageTransition><ReconciliationPage /></PageTransition></RequireAuth>} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
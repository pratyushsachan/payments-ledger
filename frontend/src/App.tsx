import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { RequireAuth } from './auth/RequireAuth'
import Navbar from './components/Navbar'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import AccountsPage from './pages/AccountsPage'
import TransferPage from './pages/TransferPage'
import TransfersPage from './pages/TransfersPage'
import TransferDetailPage from './pages/TransferDetailPage'
//import ReconciliationPage from './pages/ReconciliationPage'
import ReconciliationPage from './pages/ReconciliationPage'
<Route path="/reconciliation" element={<RequireAuth><ReconciliationPage /></RequireAuth>} />
export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Navbar />
        <Routes>
          <Route path="/" element={<Navigate to="/accounts" replace />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/accounts" element={<RequireAuth><AccountsPage /></RequireAuth>} />
          <Route path="/transfer" element={<RequireAuth><TransferPage /></RequireAuth>} />
          <Route path="/transfers" element={<RequireAuth><TransfersPage /></RequireAuth>} />
          <Route path="/transfers/:id" element={<RequireAuth><TransferDetailPage /></RequireAuth>} />
          <Route path="/reconciliation" element={<RequireAuth><ReconciliationPage /></RequireAuth>} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
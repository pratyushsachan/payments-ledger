import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export default function Navbar() {
  const { username, logout } = useAuth()
  const nav = useNavigate()
  const loc = useLocation()

  function onLogout() {
    logout()
    nav('/login', { replace: true })
  }

  const link = (to: string, label: string) => {
    const active = loc.pathname === to || (to !== '/accounts' && loc.pathname.startsWith(to))
    return (
      <Link to={to} className={active ? 'nav-item-active' : 'nav-item'}>
        {label}
      </Link>
    )
  }

  return (
    <nav className="sticky top-0 z-50 bg-slate-950/80 backdrop-blur-md border-b border-slate-800">
      <div className="max-w-5xl mx-auto px-6 h-14 flex items-center gap-4">
        <Link to="/accounts" className="flex items-center gap-2 group">
          <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-emerald-500 to-teal-500 flex items-center justify-center text-white font-bold text-sm shadow-lg shadow-emerald-500/30 transition-transform duration-300 group-hover:scale-110">
            L
          </div>
          <span className="font-semibold text-slate-100 tracking-tight">Ledger</span>
        </Link>

        <div className="flex-1" />

        {username && (
          <>
            <div className="flex items-center gap-1">
              {link('/accounts', 'Accounts')}
              {link('/transfer', 'Transfer')}
              {link('/transfers', 'History')}
              {link('/reconciliation', 'Reconciliation')}
            </div>
            <div className="flex items-center gap-3 pl-4 border-l border-slate-800">
              <div className="w-7 h-7 rounded-full bg-gradient-to-br from-slate-700 to-slate-800 flex items-center justify-center text-xs font-medium text-slate-300">
                {username[0].toUpperCase()}
              </div>
              <button onClick={onLogout} className="btn-ghost">Sign out</button>
            </div>
          </>
        )}
      </div>
    </nav>
  )
}
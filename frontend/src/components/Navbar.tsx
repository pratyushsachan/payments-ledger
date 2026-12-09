import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { motion } from 'framer-motion'
import { Wallet, ArrowLeftRight, History, Sparkles, LogOut } from 'lucide-react'

const links = [
  { to: '/accounts', label: 'Accounts', icon: Wallet },
  { to: '/transfer', label: 'Transfer', icon: ArrowLeftRight },
  { to: '/transfers', label: 'History', icon: History },
  { to: '/reconciliation', label: 'Reconciliation', icon: Sparkles },
]

export default function Navbar() {
  const { username, logout } = useAuth()
  const nav = useNavigate()
  const loc = useLocation()

  function onLogout() {
    logout()
    nav('/login', { replace: true })
  }

  return (
    <nav className="sticky top-0 z-50 border-b border-slate-800/50 backdrop-blur-2xl bg-[#07070d]/70">
      <div className="max-w-6xl mx-auto px-6 h-16 flex items-center gap-6">
        <Link to="/accounts" className="flex items-center gap-2.5 group">
          <motion.div
            whileHover={{ scale: 1.1, rotate: 8 }}
            transition={{ type: 'spring', stiffness: 400 }}
            className="w-9 h-9 rounded-xl bg-gradient-to-br from-emerald-500 via-emerald-400 to-purple-500
                       flex items-center justify-center shadow-lg shadow-emerald-500/40"
          >
            <Wallet className="w-5 h-5 text-white" />
          </motion.div>
          <span className="font-bold text-lg tracking-tight gradient-text">Ledger</span>
        </Link>

        <div className="flex-1" />

        {username && (
          <>
            <div className="hidden md:flex items-center gap-1">
              {links.map((link) => {
                const active = loc.pathname === link.to || (link.to !== '/accounts' && loc.pathname.startsWith(link.to))
                const Icon = link.icon
                return (
                  <Link key={link.to} to={link.to} className={active ? 'nav-item-active' : 'nav-item'}>
                    <span className="flex items-center gap-2">
                      <Icon className="w-4 h-4" />
                      {link.label}
                    </span>
                  </Link>
                )
              })}
            </div>

            <div className="flex items-center gap-3 pl-4 border-l border-slate-800/60">
              <motion.div
                whileHover={{ scale: 1.1 }}
                className="w-8 h-8 rounded-full bg-gradient-to-br from-emerald-500/30 to-purple-500/30
                           border border-emerald-500/40 flex items-center justify-center
                           text-xs font-semibold text-emerald-300"
              >
                {username[0].toUpperCase()}
              </motion.div>
              <motion.button
                whileHover={{ scale: 1.05 }}
                whileTap={{ scale: 0.95 }}
                onClick={onLogout}
                className="text-sm text-slate-400 hover:text-red-400 transition-colors flex items-center gap-1.5"
              >
                <LogOut className="w-4 h-4" />
                <span className="hidden sm:inline">Sign out</span>
              </motion.button>
            </div>
          </>
        )}
      </div>
    </nav>
  )
}
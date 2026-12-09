import { useEffect, useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { Plus, Wallet, TrendingUp, Copy, Check } from 'lucide-react'
import { createAccount, listAccounts } from '../api/accounts'
import type { Account } from '../api/accounts'
import AnimatedNumber from '../components/AnimatedNumber'
import ActivityFeed from '../components/ActivityFeed'

export default function AccountsPage() {
  const [accounts, setAccounts] = useState<Account[]>([])
  const [error, setError] = useState<string | null>(null)
  const [currency, setCurrency] = useState('INR')
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)
  const [copiedId, setCopiedId] = useState<string | null>(null)

  async function refresh() {
    try { setAccounts(await listAccounts()) }
    catch (err: any) { setError(err.response?.data?.message ?? 'failed to load accounts') }
    finally { setLoading(false) }
  }

  useEffect(() => { refresh() }, [])

  async function onCreate() {
    setBusy(true); setError(null)
    try { await createAccount(currency); await refresh() }
    catch (err: any) { setError(err.response?.data?.message ?? 'failed to create account') }
    finally { setBusy(false) }
  }

  function copy(id: string) {
    navigator.clipboard.writeText(id)
    setCopiedId(id)
    setTimeout(() => setCopiedId(null), 1200)
  }

  const total = accounts.reduce((s, a) => s + a.balanceMinor, 0)

  return (
    <div className="max-w-6xl mx-auto px-6 py-10 space-y-10 grid-bg">
      {/* Hero */}
      <motion.div
        initial={{ opacity: 0, y: -12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
        className="relative"
      >
        <div className="absolute -inset-x-6 -inset-y-8 bg-gradient-to-b from-purple-500/5 via-transparent to-transparent rounded-3xl blur-2xl pointer-events-none" />
        <div className="relative flex flex-wrap items-end justify-between gap-6">
          <div>
            <p className="text-xs font-semibold tracking-widest text-emerald-400 uppercase mb-2">
              Total balance
            </p>
            <h1 className="text-6xl font-bold tracking-tighter money gradient-text">
              <AnimatedNumber value={total / 100} decimals={2} />
            </h1>
            <p className="text-sm text-slate-500 mt-3 flex items-center gap-4">
              <span className="flex items-center gap-1.5">
                <Wallet className="w-3.5 h-3.5" />
                {accounts.length} {accounts.length === 1 ? 'account' : 'accounts'}
              </span>
              <span className="flex items-center gap-1.5">
                <TrendingUp className="w-3.5 h-3.5" />
                All currencies combined
              </span>
            </p>
          </div>

          <div className="flex items-center gap-2">
            <input
              className="input w-24 text-center uppercase font-mono"
              value={currency}
              onChange={(e) => setCurrency(e.target.value.toUpperCase())}
              maxLength={3}
            />
            <motion.button
              whileHover={{ scale: 1.03 }}
              whileTap={{ scale: 0.97 }}
              onClick={onCreate}
              disabled={busy}
              className="btn-primary !w-auto !py-3 !px-5"
            >
              <span className="flex items-center gap-2">
                <Plus className="w-4 h-4" />
                {busy ? 'Creating…' : 'New account'}
              </span>
            </motion.button>
          </div>
        </div>
      </motion.div>

      <AnimatePresence>
        {error && (
          <motion.div
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            className="pill pill-red"
          >
            {error}
          </motion.div>
        )}
      </AnimatePresence>

      {/* Main grid: accounts + activity */}
      <div className="grid lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-4">
          {loading ? (
            <div className="grid gap-4 sm:grid-cols-2">
              {[1, 2, 3, 4].map((i) => (
                <div key={i} className="card p-6 space-y-4">
                  <div className="h-4 w-16 rounded shimmer" />
                  <div className="h-10 w-40 rounded shimmer" />
                </div>
              ))}
            </div>
          ) : accounts.length === 0 ? (
            <div className="card p-16 text-center">
              <p className="text-slate-400">No accounts yet. Create one above to get started.</p>
            </div>
          ) : (
            <div className="grid gap-4 sm:grid-cols-2">
              {accounts.map((a, i) => (
                <motion.div
                  key={a.id}
                  initial={{ opacity: 0, y: 20 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: i * 0.07, duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
                  className="card card-hover p-6 space-y-5 group cursor-default relative overflow-hidden"
                >
                  {/* purple/green corner glow */}
                  <div className="absolute -top-12 -right-12 w-32 h-32 rounded-full
                                  bg-gradient-to-br from-emerald-500/20 to-purple-500/20
                                  blur-2xl opacity-0 group-hover:opacity-100 transition-opacity duration-500" />

                  <div className="relative flex items-center justify-between">
                    <span className="pill pill-purple font-mono">{a.currency}</span>
                    <span className="text-[10px] text-slate-600 font-mono">
                      v{a.version}
                    </span>
                  </div>

                  <div className="relative">
                    <div className="text-3xl font-bold money text-white">
                      <AnimatedNumber value={a.balanceMinor / 100} decimals={2} />
                    </div>
                    <div className="text-[10px] text-slate-500 mt-1 uppercase tracking-wider">
                      Available balance
                    </div>
                  </div>

                  <div className="relative flex items-center gap-2 pt-3 border-t border-slate-800/60">
                    <span className="text-[10px] text-slate-600 font-mono truncate flex-1">
                      {a.id}
                    </span>
                    <button
                      onClick={() => copy(a.id)}
                      className="opacity-0 group-hover:opacity-100 transition-opacity p-1 hover:bg-slate-800/60 rounded"
                      title="Copy account id"
                    >
                      {copiedId === a.id
                        ? <Check className="w-3 h-3 text-emerald-400" />
                        : <Copy className="w-3 h-3 text-slate-500" />}
                    </button>
                  </div>
                </motion.div>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-1">
          <ActivityFeed limit={8} />
        </div>
      </div>
    </div>
  )
}
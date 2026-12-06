import { useEffect, useState } from 'react'
import { createAccount, listAccounts } from '../api/accounts'
import type { Account } from '../api/accounts'

export default function AccountsPage() {
  const [accounts, setAccounts] = useState<Account[]>([])
  const [error, setError] = useState<string | null>(null)
  const [currency, setCurrency] = useState('INR')
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)

  async function refresh() {
    try {
      setAccounts(await listAccounts())
    } catch (err: any) {
      setError(err.response?.data?.message ?? 'failed to load accounts')
    } finally { setLoading(false) }
  }

  useEffect(() => { refresh() }, [])

  async function onCreate() {
    setBusy(true); setError(null)
    try {
      await createAccount(currency)
      await refresh()
    } catch (err: any) {
      setError(err.response?.data?.message ?? 'failed to create account')
    } finally { setBusy(false) }
  }

  const total = accounts.reduce((s, a) => s + a.balanceMinor, 0)

  return (
    <div className="max-w-5xl mx-auto px-6 py-10 space-y-8 animate-fade-in">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-semibold tracking-tight">Accounts</h1>
          <p className="text-slate-400 text-sm mt-1">
            {accounts.length} {accounts.length === 1 ? 'account' : 'accounts'} · Total {(total / 100).toFixed(2)}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <input className="input w-24 text-center uppercase" value={currency}
            onChange={(e) => setCurrency(e.target.value.toUpperCase())} maxLength={3} />
          <button onClick={onCreate} disabled={busy}
            className="px-5 py-2.5 rounded-lg bg-gradient-to-r from-emerald-500 to-teal-500 text-white font-medium
                       transition-all duration-200 hover:from-emerald-400 hover:to-teal-400
                       hover:shadow-lg hover:shadow-emerald-500/25 active:scale-[0.98] disabled:opacity-50">
            {busy ? 'Creating…' : '+ New account'}
          </button>
        </div>
      </div>

      {error && (
        <div className="bg-red-500/10 border border-red-500/30 text-red-400 text-sm rounded-lg px-4 py-2.5 animate-fade-in">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="card p-6 space-y-3">
              <div className="h-4 w-16 bg-slate-800 rounded animate-pulse-soft" />
              <div className="h-8 w-32 bg-slate-800 rounded animate-pulse-soft" />
            </div>
          ))}
        </div>
      ) : accounts.length === 0 ? (
        <div className="card p-12 text-center space-y-3">
          <div className="w-14 h-14 mx-auto rounded-2xl bg-slate-800 flex items-center justify-center text-2xl">💳</div>
          <p className="text-slate-400">No accounts yet. Create your first one above.</p>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {accounts.map((a, i) => (
            <div key={a.id} className="card p-6 space-y-4 animate-scale-in"
              style={{ animationDelay: `${i * 60}ms` }}>
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium tracking-widest text-emerald-400 uppercase">{a.currency}</span>
                <span className="text-xs text-slate-500">v{a.version}</span>
              </div>
              <div className="text-3xl font-semibold tabular-nums tracking-tight">
                {(a.balanceMinor / 100).toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </div>
              <div className="text-[11px] text-slate-600 font-mono truncate pt-2 border-t border-slate-800">
                {a.id}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { listTransfers } from '../api/transfers'
import type { Transfer } from '../api/transfers'

export default function TransfersPage() {
  const [transfers, setTransfers] = useState<Transfer[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    listTransfers()
      .then(setTransfers)
      .catch((err) => setError(err.response?.data?.message ?? 'failed to load transfers'))
      .finally(() => setLoading(false))
  }, [])

  return (
    <div className="max-w-5xl mx-auto px-6 py-10 space-y-6 animate-fade-in">
      <div>
        <h1 className="text-3xl font-semibold tracking-tight">Transfers</h1>
        <p className="text-slate-400 text-sm mt-1">All money movements, newest first</p>
      </div>

      {error && (
        <div className="bg-red-500/10 border border-red-500/30 text-red-400 text-sm rounded-lg px-4 py-2.5">
          {error}
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map(i => (
            <div key={i} className="card p-5">
              <div className="h-4 w-1/2 bg-slate-800 rounded animate-pulse-soft" />
            </div>
          ))}
        </div>
      ) : transfers.length === 0 ? (
        <div className="card p-12 text-center space-y-3">
          <div className="text-3xl">💸</div>
          <p className="text-slate-400">No transfers yet.</p>
          <Link to="/transfer" className="inline-block text-emerald-400 hover:text-emerald-300 transition-colors underline-offset-4 hover:underline">
            Make your first transfer →
          </Link>
        </div>
      ) : (
        <div className="space-y-2">
          {transfers.map((t) => (
            <Link key={t.id} to={`/transfers/${t.id}`}
              className="card p-5 flex items-center justify-between hover:border-emerald-500/30 transition-all group">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className={`text-xs font-medium px-2 py-0.5 rounded ${
                    t.status === 'COMPLETED' ? 'bg-emerald-500/10 text-emerald-400' :
                    t.status === 'FAILED' ? 'bg-red-500/10 text-red-400' :
                    'bg-slate-700 text-slate-300'
                  }`}>{t.status}</span>
                  <span className="text-xs text-slate-500">{t.currency}</span>
                </div>
                <div className="font-mono text-xs text-slate-500">
                  {t.fromAccountId.slice(0, 8)} → {t.toAccountId.slice(0, 8)}
                </div>
              </div>
              <div className="text-right">
                <div className="text-lg font-semibold tabular-nums">{(t.amountMinor / 100).toFixed(2)}</div>
                <div className="text-xs text-slate-500 group-hover:text-slate-400 transition-colors">
                  {new Date(t.createdAt).toLocaleString()}
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
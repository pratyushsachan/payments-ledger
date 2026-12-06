import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getTransfer } from '../api/transfers'
import type { Transfer } from '../api/transfers'
import { listLedgerForAccount } from '../api/ledger'
import type { LedgerEntry } from '../api/ledger'

export default function TransferDetailPage() {
  const { id } = useParams<{ id: string }>()
  const [transfer, setTransfer] = useState<Transfer | null>(null)
  const [fromLedger, setFromLedger] = useState<LedgerEntry[]>([])
  const [toLedger, setToLedger] = useState<LedgerEntry[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!id) return
    getTransfer(id)
      .then(async (t) => {
        setTransfer(t)
        const [f, to] = await Promise.all([
          listLedgerForAccount(t.fromAccountId).catch(() => []),
          listLedgerForAccount(t.toAccountId).catch(() => []),
        ])
        setFromLedger(f.filter(e => e.transferId === t.id))
        setToLedger(to.filter(e => e.transferId === t.id))
      })
      .catch((err) => setError(err.response?.data?.message ?? 'failed to load'))
      .finally(() => setLoading(false))
  }, [id])

  if (loading) return <div className="max-w-3xl mx-auto px-6 py-10 text-slate-400">Loading…</div>
  if (error) return <div className="max-w-3xl mx-auto px-6 py-10 text-red-400">{error}</div>
  if (!transfer) return <div className="max-w-3xl mx-auto px-6 py-10 text-slate-400">Not found</div>

  const debitTotal = fromLedger.reduce((s, e) => s + e.amountMinor, 0)
  const creditTotal = toLedger.reduce((s, e) => s + e.amountMinor, 0)
  const balanced = debitTotal === creditTotal && debitTotal > 0

  return (
    <div className="max-w-3xl mx-auto px-6 py-10 space-y-6 animate-fade-in">
      <Link to="/transfers" className="text-sm text-slate-400 hover:text-slate-200 transition-colors">
        ← Back to transfers
      </Link>

      <div className="space-y-1">
        <h1 className="text-3xl font-semibold tracking-tight">Transfer detail</h1>
        <p className="text-slate-400 text-sm font-mono">{transfer.id}</p>
      </div>

      <div className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <span className={`text-xs font-medium px-2 py-0.5 rounded ${
            transfer.status === 'COMPLETED' ? 'bg-emerald-500/10 text-emerald-400' : 'bg-slate-700 text-slate-300'
          }`}>{transfer.status}</span>
          <span className="text-2xl font-semibold tabular-nums">{(transfer.amountMinor / 100).toFixed(2)} {transfer.currency}</span>
        </div>
        <div className="grid grid-cols-2 gap-4 text-sm">
          <div>
            <div className="text-xs text-slate-500 uppercase tracking-wider mb-1">From</div>
            <div className="font-mono text-xs break-all">{transfer.fromAccountId}</div>
          </div>
          <div>
            <div className="text-xs text-slate-500 uppercase tracking-wider mb-1">To</div>
            <div className="font-mono text-xs break-all">{transfer.toAccountId}</div>
          </div>
        </div>
        <div className="text-xs text-slate-500 pt-2 border-t border-slate-800">
          {new Date(transfer.createdAt).toLocaleString()}
        </div>
      </div>

      <div className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold">Ledger entries</h2>
          <span className={`text-xs font-medium px-2 py-0.5 rounded ${
            balanced ? 'bg-emerald-500/10 text-emerald-400' : 'bg-red-500/10 text-red-400'
          }`}>
            {balanced ? '✓ balanced' : '⚠ unbalanced'}
          </span>
        </div>

        <div className="space-y-2">
          {fromLedger.map(e => (
            <div key={e.id} className="flex items-center justify-between bg-red-500/5 border border-red-500/20 rounded-lg px-4 py-3">
              <span className="text-red-400 font-medium">DEBIT</span>
              <span className="tabular-nums">−{(e.amountMinor / 100).toFixed(2)}</span>
            </div>
          ))}
          {toLedger.map(e => (
            <div key={e.id} className="flex items-center justify-between bg-emerald-500/5 border border-emerald-500/20 rounded-lg px-4 py-3">
              <span className="text-emerald-400 font-medium">CREDIT</span>
              <span className="tabular-nums">+{(e.amountMinor / 100).toFixed(2)}</span>
            </div>
          ))}
        </div>

        <div className="flex items-center justify-between pt-3 border-t border-slate-800 text-sm">
          <span className="text-slate-400">Net (DEBIT − CREDIT)</span>
          <span className={`tabular-nums font-semibold ${balanced ? 'text-emerald-400' : 'text-red-400'}`}>
            {((debitTotal - creditTotal) / 100).toFixed(2)}
          </span>
        </div>
      </div>
    </div>
  )
}
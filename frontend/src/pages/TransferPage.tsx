import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { listAccounts } from '../api/accounts'
import type { Account } from '../api/accounts'
import { createTransfer } from '../api/transfers'
import { clearKey, getOrCreateKey } from '../lib/idempotency'

const FORM_ID = 'transfer-form'

export default function TransferPage() {
  const [accounts, setAccounts] = useState<Account[]>([])
  const [fromId, setFromId] = useState('')
  const [toId, setToId] = useState('')
  const [amount, setAmount] = useState('0.01')
  const [key, setKey] = useState(getOrCreateKey(FORM_ID))
  const [error, setError] = useState<string | null>(null)
  const [result, setResult] = useState<any>(null)
  const [busy, setBusy] = useState(false)
  const nav = useNavigate()

  useEffect(() => {
    listAccounts().then((a) => {
      setAccounts(a)
      if (a.length >= 2) { setFromId(a[0].id); setToId(a[1].id) }
    }).catch(() => {})
  }, [])

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null); setResult(null); setBusy(true)
    try {
      const amountMinor = Math.round(parseFloat(amount) * 100)
      const t = await createTransfer({ fromAccountId: fromId, toAccountId: toId, amountMinor }, key)
      setResult(t)
      clearKey(FORM_ID)
      setKey(getOrCreateKey(FORM_ID)) // new key for the next transfer
      setTimeout(() => nav('/transfers'), 1200)
    } catch (err: any) {
      const status = err.response?.status
      const msg = err.response?.data?.message ?? 'transfer failed'
      setError(`${status ?? 'network'}: ${msg}`)
    } finally { setBusy(false) }
  }

  function regenerateKey() {
    clearKey(FORM_ID)
    setKey(getOrCreateKey(FORM_ID))
    setError(null)
    setResult(null)
  }

  const sameCurrency = accounts.find(a => a.id === fromId)?.currency === accounts.find(a => a.id === toId)?.currency

  return (
    <div className="max-w-2xl mx-auto px-6 py-10 space-y-6 animate-fade-in">
      <div>
        <h1 className="text-3xl font-semibold tracking-tight">New transfer</h1>
        <p className="text-slate-400 text-sm mt-1">Send money between your accounts</p>
      </div>

      <form onSubmit={onSubmit} className="card p-8 space-y-5">
        {error && (
          <div className="bg-red-500/10 border border-red-500/30 text-red-400 text-sm rounded-lg px-4 py-2.5 animate-fade-in">
            {error}
          </div>
        )}
        {result && (
          <div className="bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 text-sm rounded-lg px-4 py-2.5 animate-fade-in">
            ✓ Transfer completed — {result.id.slice(0, 8)}…
          </div>
        )}

        <div>
          <label className="block text-sm text-slate-400 mb-1.5">From</label>
          <select className="input" value={fromId} onChange={(e) => setFromId(e.target.value)} required>
            <option value="">Select account</option>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>{a.currency} · {(a.balanceMinor / 100).toFixed(2)} · {a.id.slice(0, 8)}</option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-sm text-slate-400 mb-1.5">To</label>
          <select className="input" value={toId} onChange={(e) => setToId(e.target.value)} required>
            <option value="">Select account</option>
            {accounts.filter(a => a.id !== fromId).map((a) => (
              <option key={a.id} value={a.id}>{a.currency} · {a.id.slice(0, 8)}</option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-sm text-slate-400 mb-1.5">Amount</label>
          <input className="input text-lg tabular-nums" type="number" min="0.01" step="0.01"
            value={amount} onChange={(e) => setAmount(e.target.value)} required />
        </div>

        {!sameCurrency && fromId && toId && (
          <div className="bg-amber-500/10 border border-amber-500/30 text-amber-400 text-sm rounded-lg px-4 py-2.5">
            ⚠ Source and destination currencies differ — transfer will be rejected
          </div>
        )}

        <div className="bg-slate-800/40 border border-slate-700 rounded-lg p-4 space-y-2">
          <div className="text-xs text-slate-400 uppercase tracking-wider">Idempotency-Key</div>
          <div className="font-mono text-xs text-emerald-400 break-all">{key}</div>
          <p className="text-xs text-slate-500">
            Same key on retry = one transfer. Fresh key = new transfer.
          </p>
          <button type="button" onClick={regenerateKey}
            className="text-xs text-slate-400 hover:text-slate-200 transition-colors underline-offset-2 hover:underline">
            Regenerate key
          </button>
        </div>

        <button disabled={busy || !sameCurrency} className="btn-primary">
          {busy ? (
            <span className="flex items-center justify-center gap-2">
              <span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
              Processing…
            </span>
          ) : 'Send'}
        </button>
      </form>
    </div>
  )
}
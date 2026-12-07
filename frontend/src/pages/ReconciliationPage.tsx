import { useEffect, useState } from 'react'
import { listReconciliationIssues, explainIssue } from '../api/assistant'
import type { ReconciliationIssue } from '../api/assistant'

export default function ReconciliationPage() {
  const [issues, setIssues] = useState<ReconciliationIssue[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [explanations, setExplanations] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState<Record<string, boolean>>({})

  useEffect(() => {
    listReconciliationIssues()
      .then(setIssues)
      .catch((err) => setError(err.response?.data?.message ?? 'failed to load issues'))
      .finally(() => setLoading(false))
  }, [])

  async function explain(id: string) {
    setBusy((b) => ({ ...b, [id]: true }))
    try {
      const text = await explainIssue(id)
      setExplanations((e) => ({ ...e, [id]: text }))
    } catch {
      setExplanations((e) => ({ ...e, [id]: 'Failed to generate explanation.' }))
    } finally {
      setBusy((b) => ({ ...b, [id]: false }))
    }
  }

  return (
    <div className="max-w-5xl mx-auto px-6 py-10 space-y-6 animate-fade-in">
      <div>
        <h1 className="text-3xl font-semibold tracking-tight">Reconciliation</h1>
        <p className="text-slate-400 text-sm mt-1">Mismatches between our ledger and the PSP</p>
      </div>

      {error && (
        <div className="bg-red-500/10 border border-red-500/30 text-red-400 text-sm rounded-lg px-4 py-2.5">
          {error}
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => <div key={i} className="card p-5"><div className="h-4 w-1/2 bg-slate-800 rounded animate-pulse-soft" /></div>)}
        </div>
      ) : issues.length === 0 ? (
        <div className="card p-12 text-center space-y-3">
          <div className="text-3xl">✓</div>
          <p className="text-slate-400">No reconciliation issues. Everything is in sync.</p>
        </div>
      ) : (
        <div className="space-y-3">
          {issues.map((i) => (
            <div key={i.id} className="card p-5 space-y-3">
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1">
                  <span className="text-xs font-medium px-2 py-0.5 rounded bg-amber-500/10 text-amber-400 uppercase">{i.kind}</span>
                  <div className="text-sm text-slate-300">{i.detail}</div>
                  <div className="text-xs text-slate-500 font-mono">{i.pspRef ?? '—'}</div>
                </div>
                <button onClick={() => explain(i.id)} disabled={!!busy[i.id]}
                  className="shrink-0 px-4 py-2 rounded-lg text-sm bg-gradient-to-r from-violet-500 to-fuchsia-500 text-white transition-all duration-200 hover:from-violet-400 hover:to-fuchsia-400 hover:shadow-lg hover:shadow-violet-500/25 active:scale-[0.98] disabled:opacity-50">
                  {busy[i.id] ? (
                    <span className="flex items-center gap-2">
                      <span className="w-3 h-3 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                      Explaining…
                    </span>
                  ) : explanations[i.id] ? 'Re-explain' : '✦ Explain'}
                </button>
              </div>
              {explanations[i.id] && (
                <div className="bg-violet-500/10 border border-violet-500/20 rounded-lg px-4 py-3 text-sm text-violet-200 animate-fade-in">
                  {explanations[i.id]}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
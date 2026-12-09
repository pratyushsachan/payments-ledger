import { useEffect, useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { ArrowRight, ArrowLeft } from 'lucide-react'
import { listTransfers } from '../api/transfers'
import type { Transfer } from '../api/transfers'

export default function ActivityFeed({ limit = 6 }: { limit?: number }) {
  const [transfers, setTransfers] = useState<Transfer[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let cancelled = false
    const load = () =>
      listTransfers()
        .then((t) => { if (!cancelled) { setTransfers(t.slice(0, limit)); setLoading(false) } })
        .catch(() => setLoading(false))

    load()
    const id = setInterval(load, 15_000) // refresh every 15s
    return () => { cancelled = true; clearInterval(id) }
  }, [limit])

  return (
    <div className="card p-5">
      <div className="flex items-center gap-2 mb-4">
        <span className="relative flex w-2 h-2">
          <span className="absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75 animate-ping" />
          <span className="relative inline-flex rounded-full h-2 w-2 bg-emerald-400" />
        </span>
        <h3 className="text-sm font-semibold text-slate-200">Live activity</h3>
      </div>

      {loading ? (
        <div className="space-y-2">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-10 rounded-lg shimmer" />
          ))}
        </div>
      ) : transfers.length === 0 ? (
        <p className="text-xs text-slate-500 py-4">No activity yet.</p>
      ) : (
        <div className="space-y-1.5 max-h-80 overflow-y-auto pr-1">
          <AnimatePresence initial={false}>
            {transfers.map((t, i) => (
              <motion.div
                key={t.id}
                initial={{ opacity: 0, x: -10 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: i * 0.04 }}
                className="flex items-center gap-3 py-2 group"
              >
                <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-emerald-500/20 to-purple-500/20
                                border border-slate-700/50 flex items-center justify-center flex-shrink-0">
                  {t.status === 'COMPLETED' ? (
                    <ArrowRight className="w-4 h-4 text-emerald-400" />
                  ) : (
                    <ArrowLeft className="w-4 h-4 text-red-400" />
                  )}
                </div>
                <div className="flex-1 min-w-0">
                  <div className="text-xs text-slate-300 truncate font-mono">
                    {t.fromAccountId.slice(0, 6)} → {t.toAccountId.slice(0, 6)}
                  </div>
                  <div className="text-[10px] text-slate-600">
                    {new Date(t.createdAt).toLocaleTimeString()}
                  </div>
                </div>
                <div className="text-xs font-mono font-semibold text-emerald-400 tabular-nums">
                  {(t.amountMinor / 100).toFixed(2)}
                </div>
              </motion.div>
            ))}
          </AnimatePresence>
        </div>
      )}
    </div>
  )
}
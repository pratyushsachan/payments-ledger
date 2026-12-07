import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { register } from '../api/auth'
import { useAuth } from '../auth/AuthContext'

export default function RegisterPage() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const { setSession } = useAuth()
  const nav = useNavigate()

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null); setBusy(true)
    try {
      const r = await register(username, password)
      setSession(r.token, r.username, r.role)
      nav('/accounts', { replace: true })
    } catch (err: any) {
      setError(err.response?.data?.message ?? 'registration failed')
    } finally { setBusy(false) }
  }

  return (
    <div className="min-h-[calc(100vh-3.5rem)] flex items-center justify-center px-6">
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top,rgba(16,185,129,0.15),transparent_50%)] pointer-events-none" />
      <form onSubmit={onSubmit}
        className="card w-full max-w-md p-8 space-y-5 animate-slide-up">
        <div className="text-center space-y-1">
          <h1 className="text-2xl font-semibold tracking-tight">Create your account</h1>
          <p className="text-sm text-slate-400">Start moving money in seconds</p>
        </div>

        {error && (
          <div className="bg-red-500/10 border border-red-500/30 text-red-400 text-sm rounded-lg px-4 py-2.5 animate-fade-in">
            {error}
          </div>
        )}

        <div className="space-y-3">
          <input className="input" placeholder="Username (min 3)"
            value={username} onChange={(e) => setUsername(e.target.value)} autoFocus />
          <input className="input" type="password" placeholder="Password (min 8)"
            value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>

        <button disabled={busy} className="btn-primary">
          {busy ? (
            <span className="flex items-center justify-center gap-2">
              <span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
              Creating…
            </span>
          ) : 'Create account'}
        </button>

        <p className="text-center text-sm text-slate-500">
          Already have an account?{' '}
          <Link to="/login" className="text-emerald-400 hover:text-emerald-300 transition-colors underline-offset-4 hover:underline">
            Sign in
          </Link>
        </p>
      </form>
    </div>
  )
}
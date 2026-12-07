import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'

type Auth = {
  token: string | null
  username: string | null
  setSession: (token: string, username: string, role: string) => void
  logout: () => void
}

const AuthContext = createContext<Auth | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(localStorage.getItem('token'))
  const [username, setUsername] = useState<string | null>(localStorage.getItem('username'))

  function setSession(t: string, u: string, _r: string) {
    localStorage.setItem('token', t)
    localStorage.setItem('username', u)
    setToken(t); setUsername(u)
  }

  function logout() {
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    setToken(null); setUsername(null)
  }

  return (
    <AuthContext.Provider value={{ token, username, setSession, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth outside AuthProvider')
  return ctx
}
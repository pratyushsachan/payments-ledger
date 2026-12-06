import { api } from './client'

export type AuthResponse = { token: string; username: string; role: string }

export async function login(username: string, password: string) {
  const r = await api.post<AuthResponse>('/auth/login', { username, password })
  return r.data
}

export async function register(username: string, password: string) {
  const r = await api.post<AuthResponse>('/auth/register', { username, password })
  return r.data
}
import { apiFetch, responseError } from './http'

export interface AuthUser {
  id: number
  username: string
  displayName: string
}

async function authRequest(url: string, body?: object): Promise<AuthUser> {
  const response = await apiFetch(url, body ? {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  } : {})
  if (!response.ok) throw await responseError(response, '认证失败')
  return response.json() as Promise<AuthUser>
}

export function fetchCurrentUser(): Promise<AuthUser> {
  return authRequest('/api/auth/me')
}

export function login(username: string, password: string): Promise<AuthUser> {
  return authRequest('/api/auth/login', { username, password })
}

export function register(username: string, password: string, displayName: string): Promise<AuthUser> {
  return authRequest('/api/auth/register', { username, password, displayName })
}

export async function logout(): Promise<void> {
  const response = await apiFetch('/api/auth/logout', { method: 'POST' })
  if (!response.ok) throw await responseError(response, '退出失败')
}

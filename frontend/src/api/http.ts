function cookieValue(name: string): string | undefined {
  return document.cookie.split('; ').find(item => item.startsWith(`${name}=`))?.split('=').slice(1).join('=')
}

export async function apiFetch(input: RequestInfo | URL, init: RequestInit = {}): Promise<Response> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    const csrf = cookieValue('XSRF-TOKEN')
    if (csrf) headers.set('X-XSRF-TOKEN', decodeURIComponent(csrf))
  }
  return fetch(input, { ...init, headers, credentials: 'include' })
}

export async function responseError(response: Response, fallback: string): Promise<Error> {
  try {
    const body = await response.json() as { error?: string }
    return new Error(body.error || fallback)
  } catch {
    return new Error(fallback)
  }
}

import { apiFetch, responseError } from './http'

export type GuideStatus = 'DRAFT' | 'PUBLISHED' | 'OFFLINE'
export interface GuideItem { id:number; authorId:number; title:string; summary:string; destination:string; days:number; tags:string[]; coverUrl?:string; status:GuideStatus; viewCount:number; favoriteCount:number; createdAt:string; updatedAt:string; publishedAt?:string; favorited:boolean; owner:boolean }
export interface GuideDetail extends GuideItem { content:string }
export interface GuidePage { items:GuideItem[]; total:number; page:number; size:number; totalPages:number }
export interface GuideInput { title:string; summary:string; content:string; destination:string; days:number; tags:string; coverUrl:string; status:'DRAFT'|'PUBLISHED' }

async function json<T>(url:string, init:RequestInit = {}, fallback='攻略请求失败'):Promise<T> {
  const response = await apiFetch(url, init)
  if (!response.ok) throw await responseError(response, fallback)
  return response.status === 204 ? undefined as T : await response.json() as T
}
export function searchGuides(params:Record<string,string|number|undefined>) { const query=new URLSearchParams(); Object.entries(params).forEach(([k,v])=>{if(v!==undefined&&v!=='')query.set(k,String(v))}); return json<GuidePage>(`/api/guides/search?${query}`) }
export function getGuide(id:number) { return json<GuideDetail>(`/api/guides/${id}`) }
export function saveGuide(input:GuideInput,id?:number) { return json<GuideDetail>(id?`/api/guides/${id}`:'/api/guides',{method:id?'PUT':'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(input)}) }
export function publishGuide(id:number) { return json<GuideDetail>(`/api/guides/${id}/publish`,{method:'POST'}) }
export function getMyGuides(page=1) { return json<GuidePage>(`/api/guides/mine?page=${page}&size=20`) }
export function getFavoriteGuides(page=1) { return json<GuidePage>(`/api/guides/favorites?page=${page}&size=20`) }
export function setGuideFavorite(id:number,value:boolean) { return json<void>(`/api/guides/${id}/favorite`,{method:value?'POST':'DELETE'}) }

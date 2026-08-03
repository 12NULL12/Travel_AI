import { apiFetch, responseError } from "./http";

export type ProfileCategory = "FACT" | "PREFERENCE" | "BEHAVIOR" | "CONSTRAINT";
export type ProfileSourceType = "MANUAL" | "CONVERSATION";
export type ProfileStatus = "ACTIVE" | "SUPERSEDED";

export interface ProfileMemory {
  id: string;
  category: ProfileCategory;
  key: string;
  value: string;
  keywords: string[];
  confidence: number;
  sourceType: ProfileSourceType;
  sourceId: string;
  evidence: string;
  status: ProfileStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ProfileMemorySaveRequest {
  category: ProfileCategory;
  key: string;
  value: string;
  keywords: string[];
  confidence: number;
  evidence: string;
}

export interface ProfileMemoryPageResult {
  items: ProfileMemory[];
  total: number;
  page: number;
  size: number;
}

export interface ProfileMemorySearchItem {
  memory: ProfileMemory;
  fusedScore: number;
}

export interface ProfileExtractionResult {
  accepted: number;
  rejected: number;
  items: ProfileMemory[];
}

export interface ProfileMemoryListParams {
  category?: ProfileCategory;
  key?: string;
  keyword?: string;
  page?: number;
  size?: number;
}

const baseUrl = "/api/profile/memories";

async function json<T>(url: string, init: RequestInit, fallback: string): Promise<T> {
  const response = await apiFetch(url, init);
  if (!response.ok) throw await responseError(response, fallback);
  return response.json() as Promise<T>;
}

export function fetchProfileMemories(params: ProfileMemoryListParams = {}) {
  const query = new URLSearchParams();
  if (params.category) query.set("category", params.category);
  if (params.key?.trim()) query.set("key", params.key.trim());
  if (params.keyword?.trim()) query.set("keyword", params.keyword.trim());
  query.set("page", String(params.page ?? 1));
  query.set("size", String(params.size ?? 20));
  return json<ProfileMemoryPageResult>(`${baseUrl}?${query}`, {}, "用户画像加载失败");
}

export function searchProfileMemories(q: string, size = 10) {
  const query = new URLSearchParams({ q, size: String(size) });
  return json<ProfileMemorySearchItem[]>(`${baseUrl}/search?${query}`, {}, "画像混合检索失败");
}

export function createProfileMemory(request: ProfileMemorySaveRequest) {
  return json<ProfileMemory>(baseUrl, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(request),
  }, "画像新增失败");
}

export function updateProfileMemory(id: string, request: ProfileMemorySaveRequest) {
  return json<ProfileMemory>(`${baseUrl}/${encodeURIComponent(id)}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(request),
  }, "画像修改失败");
}

export async function deleteProfileMemory(id: string): Promise<void> {
  const response = await apiFetch(`${baseUrl}/${encodeURIComponent(id)}`, { method: "DELETE" });
  if (!response.ok) throw await responseError(response, "画像删除失败");
}

export function extractProfileMemories(sessionId: string) {
  return json<ProfileExtractionResult>(`${baseUrl}/extract/${encodeURIComponent(sessionId)}`, {
    method: "POST",
  }, "对话画像提取失败");
}

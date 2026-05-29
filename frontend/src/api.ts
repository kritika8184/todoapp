const API_BASE = import.meta.env.VITE_API_URL ?? '';

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'IN_REVIEW' | 'DONE' | 'BLOCKED';

export interface Task {
  id: string;
  title: string;
  description?: string;
  status: TaskStatus;
  priority: string;
  assigneeId: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

function authHeaders(): HeadersInit {
  const token = localStorage.getItem('accessToken');
  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

export async function login(email: string, password: string): Promise<TokenResponse> {
  const res = await fetch(`${API_BASE}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  if (!res.ok) {
    const err = await res.json();
    throw new Error(err.message ?? 'Login failed');
  }
  return res.json();
}

export async function listMyTasks(userId: string): Promise<Task[]> {
  const res = await fetch(`${API_BASE}/api/v1/tasks?assignee=${userId}&limit=100`, {
    headers: authHeaders(),
  });
  if (!res.ok) throw new Error('Failed to load tasks');
  const data = await res.json();
  return data.content;
}

export async function transitionTask(id: string, status: TaskStatus): Promise<Task> {
  const res = await fetch(`${API_BASE}/api/v1/tasks/${id}/status`, {
    method: 'PATCH',
    headers: authHeaders(),
    body: JSON.stringify({ status }),
  });
  if (!res.ok) {
    const err = await res.json();
    throw new Error(err.message ?? 'Transition failed');
  }
  return res.json();
}

export function parseUserIdFromToken(token: string): string | null {
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    return payload.sub ?? null;
  } catch {
    return null;
  }
}

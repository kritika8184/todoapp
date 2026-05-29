import { useEffect, useState } from 'react';
import {
  listMyTasks,
  login,
  parseUserIdFromToken,
  Task,
  TaskStatus,
  transitionTask,
} from './api';

const COLUMNS: TaskStatus[] = ['TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE', 'BLOCKED'];

const NEXT: Partial<Record<TaskStatus, TaskStatus>> = {
  TODO: 'IN_PROGRESS',
  IN_PROGRESS: 'IN_REVIEW',
  IN_REVIEW: 'DONE',
  BLOCKED: 'TODO',
};

export default function App() {
  const [email, setEmail] = useState('member@acme.com');
  const [password, setPassword] = useState('Password123!');
  const [userId, setUserId] = useState<string | null>(null);
  const [tasks, setTasks] = useState<Task[]>([]);
  const [error, setError] = useState<string | null>(null);

  const loadTasks = async (uid: string) => {
    const data = await listMyTasks(uid);
    setTasks(data);
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      const tokens = await login(email, password);
      localStorage.setItem('accessToken', tokens.accessToken);
      localStorage.setItem('refreshToken', tokens.refreshToken);
      const uid = parseUserIdFromToken(tokens.accessToken);
      if (!uid) throw new Error('Invalid token');
      setUserId(uid);
      await loadTasks(uid);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed');
    }
  };

  const advance = async (task: Task) => {
    const next = NEXT[task.status];
    if (!next) return;
    try {
      await transitionTask(task.id, next);
      if (userId) await loadTasks(userId);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Update failed');
    }
  };

  useEffect(() => {
    const token = localStorage.getItem('accessToken');
    if (token) {
      const uid = parseUserIdFromToken(token);
      if (uid) {
        setUserId(uid);
        loadTasks(uid).catch(() => localStorage.clear());
      }
    }
  }, []);

  if (!userId) {
    return (
      <div className="login">
        <h1>Task Board</h1>
        <form onSubmit={handleLogin}>
          <input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email" />
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Password"
          />
          <button type="submit">Sign in</button>
        </form>
        {error && <p className="error">{error}</p>}
        <p className="hint">Demo: member@acme.com / Password123!</p>
      </div>
    );
  }

  return (
    <div className="board">
      <header>
        <h1>My Tasks</h1>
        <button onClick={() => { localStorage.clear(); setUserId(null); }}>Logout</button>
      </header>
      {error && <p className="error">{error}</p>}
      <div className="columns">
        {COLUMNS.map((col) => (
          <section key={col} className="column">
            <h2>{col.replace('_', ' ')}</h2>
            {tasks
              .filter((t) => t.status === col)
              .map((task) => (
                <article key={task.id} className="card">
                  <h3>{task.title}</h3>
                  <p>{task.priority}</p>
                  {NEXT[task.status] && (
                    <button onClick={() => advance(task)}>Advance →</button>
                  )}
                </article>
              ))}
          </section>
        ))}
      </div>
    </div>
  );
}

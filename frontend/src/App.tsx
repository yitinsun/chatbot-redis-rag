import { useEffect, useRef, useState, type FormEvent } from 'react';
import {
  Send,
  Bot,
  User,
  Database,
  Sparkles,
  PlusCircle,
  CheckCircle2,
  Loader2,
  X,
} from 'lucide-react';

interface Message {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: string;
}

const API_BASE = 'http://localhost:8080/api';

const HERO_IMAGE_URL =
  'https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=2072&q=80';

const BACKEND_UNREACHABLE =
  'Unable to reach the Spring AI backend at `http://localhost:8080`. Please ensure Spring Boot and Redis are running.';

function localTime() {
  return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

export default function App() {
  const [messages, setMessages] = useState<Message[]>([
    {
      id: 'welcome',
      role: 'assistant',
      content:
        'Hello! I am your Spring AI + Redis Vector RAG Assistant. Ask me anything about your indexed knowledge base, or add new knowledge using the "Feed Redis" button above.',
      timestamp: localTime(),
    },
  ]);
  const [input, setInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [showIngest, setShowIngest] = useState(false);
  const [docTitle, setDocTitle] = useState('');
  const [docContent, setDocContent] = useState('');
  const [ingestStatus, setIngestStatus] = useState<string | null>(null);
  const [isIngesting, setIsIngesting] = useState(false);
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isLoading]);

  const sendMessage = async (e: FormEvent) => {
    e.preventDefault();
    if (!input.trim() || isLoading) return;

    const userMsg: Message = {
      id: crypto.randomUUID(),
      role: 'user',
      content: input.trim(),
      timestamp: localTime(),
    };

    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setIsLoading(true);

    try {
      const res = await fetch(`${API_BASE}/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ message: userMsg.content }),
      });

      if (!res.ok) throw new Error('Failed to fetch AI response');
      const data = (await res.json()) as { reply: string };

      setMessages((prev) => [
        ...prev,
        {
          id: crypto.randomUUID(),
          role: 'assistant',
          content: data.reply,
          timestamp: localTime(),
        },
      ]);
    } catch {
      setMessages((prev) => [
        ...prev,
        {
          id: crypto.randomUUID(),
          role: 'assistant',
          content: BACKEND_UNREACHABLE,
          timestamp: localTime(),
        },
      ]);
    } finally {
      setIsLoading(false);
    }
  };

  const handleIngest = async (e: FormEvent) => {
    e.preventDefault();
    if (!docContent.trim() || isIngesting) return;

    setIsIngesting(true);
    setIngestStatus(null);

    try {
      const res = await fetch(`${API_BASE}/documents/ingest`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title: docTitle, content: docContent }),
      });

      if (!res.ok) throw new Error('Ingestion failed');
      const data = (await res.json()) as { chunks: number; source: string };
      setIngestStatus(`Indexed ${data.chunks} vector chunk(s) into Redis under "${data.source}".`);
      setDocTitle('');
      setDocContent('');
    } catch {
      setIngestStatus('Error indexing document into Redis Vector Store.');
    } finally {
      setIsIngesting(false);
    }
  };

  const ingestFailed = ingestStatus?.startsWith('Error') ?? false;

  return (
    <div
      className="min-h-screen w-full bg-cover bg-center bg-fixed flex items-center justify-center p-4 md:p-8 relative"
      style={{ backgroundImage: `url(${HERO_IMAGE_URL})` }}
    >
      <div className="absolute inset-0 bg-slate-950/70 backdrop-blur-[2px]" />

      <div className="relative z-10 w-full max-w-4xl h-[88vh] flex flex-col rounded-3xl overflow-hidden border border-white/15 bg-slate-900/75 backdrop-blur-xl shadow-2xl">
        <header className="relative px-6 py-4 border-b border-white/10 flex items-center justify-between bg-gradient-to-r from-indigo-950/90 via-slate-900/90 to-cyan-950/90">
          <div className="flex items-center gap-3.5">
            <div className="h-11 w-11 rounded-2xl bg-gradient-to-br from-cyan-400 to-indigo-600 flex items-center justify-center shadow-lg shadow-cyan-500/20">
              <Sparkles className="w-6 h-6 text-white" />
            </div>
            <div>
              <h1 className="text-lg font-semibold text-white tracking-tight flex items-center gap-2">
                Spring AI RAG Assistant
                <span className="text-[11px] font-medium px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-300 border border-emerald-400/30">
                  Redis Vector Connected
                </span>
              </h1>
              <p className="text-xs text-slate-300">
                Retrieval-Augmented Generation • Spring Boot + Redis Stack
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              setShowIngest(!showIngest);
              setIngestStatus(null);
            }}
            className="flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-medium bg-white/10 hover:bg-white/20 text-white border border-white/15 transition cursor-pointer"
          >
            <Database className="w-4 h-4 text-cyan-300" />
            Feed Redis Knowledge
          </button>
        </header>

        {showIngest && (
          <div className="p-5 bg-slate-950/90 border-b border-cyan-500/30 animate-fadeIn">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-sm font-semibold text-cyan-300 flex items-center gap-2">
                <PlusCircle className="w-4 h-4" />
                Add Real-Time Data to Redis Vector Store
              </h2>
              <button
                type="button"
                onClick={() => setShowIngest(false)}
                className="text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <form onSubmit={handleIngest} className="space-y-3">
              <input
                type="text"
                placeholder="Document title (e.g., Q4 Release Notes)"
                value={docTitle}
                onChange={(e) => setDocTitle(e.target.value)}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-900 border border-white/15 text-sm text-white placeholder-slate-400 focus:outline-none focus:border-cyan-400"
              />
              <textarea
                rows={3}
                placeholder="Paste facts, policies, or updates here to embed into Redis..."
                value={docContent}
                onChange={(e) => setDocContent(e.target.value)}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-900 border border-white/15 text-sm text-white placeholder-slate-400 focus:outline-none focus:border-cyan-400"
              />
              <div className="flex items-center justify-between">
                {ingestStatus ? (
                  <span
                    className={`text-xs flex items-center gap-1.5 ${ingestFailed ? 'text-rose-300' : 'text-emerald-300'}`}
                  >
                    {ingestFailed ? <X className="w-4 h-4" /> : <CheckCircle2 className="w-4 h-4" />}
                    {ingestStatus}
                  </span>
                ) : (
                  <span className="text-xs text-slate-400">
                    Chunks are embedded automatically via Spring AI EmbeddingModel.
                  </span>
                )}
                <button
                  type="submit"
                  disabled={isIngesting || !docContent.trim()}
                  className="px-4 py-2 rounded-xl text-xs font-semibold bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-slate-950 transition cursor-pointer"
                >
                  {isIngesting ? 'Embedding...' : 'Store in Redis'}
                </button>
              </div>
            </form>
          </div>
        )}

        <main className="flex-1 overflow-y-auto p-6 space-y-5">
          {messages.map((msg) => {
            const isUser = msg.role === 'user';
            return (
              <div
                key={msg.id}
                className={`flex items-start gap-3.5 ${isUser ? 'flex-row-reverse' : ''}`}
              >
                <div
                  className={`h-9 w-9 rounded-xl flex items-center justify-center shrink-0 ${
                    isUser
                      ? 'bg-indigo-600 text-white'
                      : 'bg-slate-800 border border-cyan-500/30 text-cyan-300'
                  }`}
                >
                  {isUser ? <User className="w-5 h-5" /> : <Bot className="w-5 h-5" />}
                </div>

                <div
                  className={`max-w-[78%] rounded-2xl px-4 py-3 text-sm leading-relaxed shadow-md ${
                    isUser
                      ? 'bg-gradient-to-br from-indigo-600 to-blue-600 text-white rounded-tr-sm'
                      : 'bg-slate-800/90 text-slate-100 border border-white/10 rounded-tl-sm'
                  }`}
                >
                  <p className="whitespace-pre-wrap">{msg.content}</p>
                  <span
                    className={`block text-[10px] mt-1.5 ${
                      isUser ? 'text-indigo-200 text-right' : 'text-slate-400'
                    }`}
                  >
                    {msg.timestamp}
                  </span>
                </div>
              </div>
            );
          })}

          {isLoading && (
            <div className="flex items-center gap-3 text-cyan-300 text-xs">
              <div className="h-9 w-9 rounded-xl bg-slate-800 border border-cyan-500/30 flex items-center justify-center">
                <Loader2 className="w-4 h-4 animate-spin" />
              </div>
              <span className="bg-slate-800/80 border border-white/10 px-4 py-2.5 rounded-2xl text-slate-300">
                Retrieving vector context from Redis & generating response...
              </span>
            </div>
          )}
          <div ref={bottomRef} />
        </main>

        <form
          onSubmit={sendMessage}
          className="p-4 bg-slate-950/80 border-t border-white/10 flex items-center gap-3"
        >
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask a question grounded in your Redis Vector knowledge base..."
            className="flex-1 bg-slate-900/90 text-white placeholder-slate-400 text-sm px-4 py-3.5 rounded-2xl border border-white/15 focus:outline-none focus:border-cyan-400 transition"
          />
          <button
            type="submit"
            disabled={isLoading || !input.trim()}
            className="h-12 px-5 rounded-2xl bg-gradient-to-r from-cyan-500 to-indigo-600 hover:from-cyan-400 hover:to-indigo-500 disabled:opacity-40 text-white font-medium text-sm flex items-center gap-2 shadow-lg shadow-indigo-500/25 transition cursor-pointer"
          >
            <span>Send</span>
            <Send className="w-4 h-4" />
          </button>
        </form>
      </div>
    </div>
  );
}

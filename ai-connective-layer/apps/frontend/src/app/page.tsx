'use client';

export const dynamic = 'force-dynamic'; // 🔥 Forces Next.js to render dynamically at request time
import { useEffect, useState } from 'react';

interface SystemMetrics {
  totalVectorChunksProcessed: number;
  connectedModels: string[];
  outboundWebhookActive: boolean;
}

interface FeedItem {
  id: number;
  text: string;
  timestamp: string;
  repoName?: string; // Expose repoName inside your items frame
}

interface SummaryData {
  totalRepos: number;
  repositories: Array<{ name: string; chunkCount: number }>;
}

export default function Dashboard() {
  const [metrics, setMetrics] = useState<SystemMetrics | null>(null);
  const [feed, setFeed] = useState<FeedItem[]>([]);
  const [summaryData, setSummaryData] = useState<SummaryData>({ totalRepos: 0, repositories: [] });
  const [loading, setLoading] = useState(true);
  const [selectedRepo, setSelectedRepo] = useState<string>('all');

  useEffect(() => {
    async function fetchInitialHistory() {
      try {
        // 1. Grab primary data metrics stream
        const res = await fetch('http://localhost:8080/api/intelligence/dashboard/stream');
        const data = await res.json();
        setMetrics(data.metrics);
        setFeed(data.feed);

        // 2. Grab multi-repo summary analytics
        const sres = await fetch('http://localhost:8080/api/intelligence/dashboard/summary');
        if (sres.ok) {
          const sdata = await sres.json();
          setSummaryData(sdata);
        }
      } catch (e) {
        console.error("Failed to compile dashboard streams on mount:", e);
      }
      setLoading(false);
    }
    fetchInitialHistory();

    const eventSource = new EventSource('http://localhost:8080/api/stream/alerts');

    eventSource.addEventListener('ALERT_UPDATE', (event) => {
      const newAlert = JSON.parse((event as MessageEvent).data);
      setFeed((prevFeed) => [newAlert, ...prevFeed]);
      
      setMetrics((prevMetrics) => prevMetrics ? {
        ...prevMetrics,
        totalVectorChunksProcessed: prevMetrics.totalVectorChunksProcessed + 1
      } : null);
    });

    return () => {
      eventSource.close();
    };
  }, []);

  if (loading) {
    return <div className="flex h-screen items-center justify-center bg-slate-950 text-emerald-400 font-mono">Loading Neural Stack Viewports...</div>;
  }

  // Map and cleanly filter raw items down by repository tags
  const filteredChunks = feed
    .map((item: any) => ({
      id: item.id,
      // 🚀 Check both camelCase and snake_case formats coming from the backend JSON array serialization
      repoName: item.repoName || item.repo_name || 'unknown', 
      timestamp: item.timestamp,
      text: item.text
    }))
    .filter((c) => selectedRepo === 'all' ? true : c.repoName === selectedRepo);

  return (
    <div className="min-h-screen bg-slate-950 p-6 font-mono text-white select-none">
      
      {/* 1. HEADER SECTION */}
      <header className="flex justify-between items-center mb-8 border-b border-slate-900 pb-4">
        <div>
          <h1 className="text-2xl font-bold text-emerald-400 tracking-tight">🧠 COGNITIVE REPO CONNECT CONTROL PANEL</h1>
          <p className="text-sm text-slate-400 mt-1">Autonomous Event Monitoring Subsystem Layer</p>
        </div>
        <div className="bg-emerald-950 text-emerald-400 px-3 py-1.5 rounded-full border border-emerald-800 text-xs font-bold animate-pulse">
          ● LIVE CONNECTION ACTIVE
        </div>
      </header>

      {/* 2. GLOBAL METRICS GRID ROW */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
        <div className="bg-slate-900 p-6 rounded-lg border border-slate-800 shadow-xl">
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Processed Storage Footprint</h3>
          <p className="text-4xl font-bold mt-2 text-emerald-400">
            {metrics?.totalVectorChunksProcessed || 0} <span className="text-sm font-normal text-slate-500">chunks</span>
          </p>
        </div>
        
        <div className="bg-slate-900 p-6 rounded-lg border border-slate-800 shadow-xl">
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Active Managed Repositories</h3>
          <p className="text-4xl font-bold mt-2 text-emerald-400">
            {summaryData.totalRepos} <span className="text-sm font-normal text-slate-500">repos</span>
          </p>
        </div>

        <div className="bg-slate-900 p-6 rounded-lg border border-slate-800 shadow-xl">
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Active LLM Model Contexts</h3>
          <div className="flex gap-2 mt-4">
            {/* 🔥 Fixed safety check block using short-circuit guard */}
            {metrics?.connectedModels && metrics.connectedModels.length > 0 ? (
              metrics.connectedModels.map((model) => (
                <span key={model} className="bg-slate-950 px-2.5 py-1 rounded border border-slate-800 text-xs text-slate-400">
                  {model}
                </span>
              ))
            ) : (
              <span className="text-xs text-slate-500">Initializing model contexts...</span>
            )}
          </div>
        </div>
      </div>

      {/* 3. MIDDLE TAB FILTERS */}
      <div className="flex gap-2 mb-6 overflow-x-auto pb-2 border-b border-slate-900">
        <button 
          onClick={() => setSelectedRepo('all')} 
          className={`px-4 py-2 rounded text-xs font-bold transition-all ${selectedRepo === 'all' ? 'bg-emerald-500 text-slate-950 shadow-lg shadow-emerald-500/20' : 'bg-slate-900 text-slate-400 hover:bg-slate-850'}`}
        >
          All Repositories
        </button>
        {summaryData.repositories.map((repo) => (
          <button 
            key={repo.name}
            onClick={() => setSelectedRepo(repo.name)} 
            className={`px-4 py-2 rounded text-xs font-bold transition-all ${selectedRepo === repo.name ? 'bg-emerald-500 text-slate-950 shadow-lg shadow-emerald-500/20' : 'bg-slate-900 text-slate-400 hover:bg-slate-850'}`}
          >
            📂 {repo.name} ({repo.chunkCount})
          </button>
        ))}
      </div>

      {/* 4. LOWER CONTENT: LIVE INGESTED CONTEXT CHUNKS CARD CONTAINER */}
      <div className="bg-slate-900 p-6 rounded-lg border border-slate-800 shadow-2xl">
        <h2 className="text-lg font-bold text-emerald-400 mb-4 flex items-center gap-2">
          📥 LIVE INGESTED CONTEXT CHUNKS 
          <span className="text-xs font-normal text-slate-500">({filteredChunks.length} showing)</span>
        </h2>
        
        <div className="space-y-4">
          {filteredChunks.length === 0 ? (
            <div className="text-center py-12 border border-dashed border-slate-800 rounded text-sm text-slate-500">
              No context slices cached under repository path channel "{selectedRepo}".
            </div>
          ) : (
            filteredChunks.map((chunk) => (
              <div key={chunk.id} className="bg-slate-950 p-4 rounded border border-slate-850 hover:border-slate-700 transition-colors">
                <div className="flex justify-between items-center text-xs text-slate-500 mb-2">
                  <div className="flex items-center gap-2">
                    <span className="text-slate-400 font-bold">CHUNK ID: #{chunk.id}</span>
                    <span className="bg-slate-900 px-2 py-0.5 rounded text-emerald-400 border border-slate-800 text-[10px] font-bold uppercase">
                      {chunk.repoName}
                    </span>
                  </div>
                  <span>{chunk.timestamp}</span>
                </div>
                <p className="text-sm text-slate-300 leading-relaxed font-sans">{chunk.text}</p>
              </div>
            ))
          )}
        </div>
      </div>

    </div>
  );
}
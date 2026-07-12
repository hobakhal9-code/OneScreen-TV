import React, { useState, useMemo, useEffect } from 'react';

// === Mock Data & Configuration ===
const CATEGORIES = ['All', 'Movies', 'News', 'Sports', 'Documentary', 'Kids', 'Music'];

const TIME_SLOTS = [
  { id: 1, label: '08:00 AM', timeInMin: 480 },
  { id: 2, label: '08:30 AM', timeInMin: 510 },
  { id: 3, label: '09:00 AM', timeInMin: 540 },
  { id: 4, label: '09:30 AM', timeInMin: 570 },
  { id: 5, label: '10:00 AM', timeInMin: 600 },
  { id: 6, label: '10:30 AM', timeInMin: 630 },
  { id: 7, label: '11:00 AM', timeInMin: 660 },
  { id: 8, label: '11:30 AM', timeInMin: 690 },
  { id: 9, label: '12:00 PM', timeInMin: 720 },
  { id: 10, label: '12:30 PM', timeInMin: 750 },
  { id: 11, label: '01:00 PM', timeInMin: 780 },
  { id: 12, label: '01:30 PM', timeInMin: 810 },
  { id: 13, label: '02:00 PM', timeInMin: 840 },
];

const START_TIME_MIN = 480; // 08:00 AM
const END_TIME_MIN = 840;   // 02:00 PM
const TOTAL_DURATION_MIN = END_TIME_MIN - START_TIME_MIN; // 360 minutes

// 1 minute corresponds to 6 pixels in our grid layout
const PIXELS_PER_MINUTE = 6; 
const SLOT_WIDTH_PX = 30 * PIXELS_PER_MINUTE; // 180px per 30-min slot

const CHANNELS_DATA = [
  {
    id: 'hbo',
    name: 'HBO HD',
    number: 101,
    category: 'Movies',
    logo: '🎬',
    quality: '4K Ultra',
    isPremium: true,
    programs: [
      { id: 'h1', title: 'The Dark Knight Rises', desc: 'Batman returns to save Gotham City from Bane.', startMin: 480, endMin: 630 }, // 08:00 - 10:30
      { id: 'h2', title: 'Dune: Part Two', desc: 'Paul Atreides unites with Chani and the Fremen.', startMin: 630, endMin: 780 }, // 10:30 - 01:00
      { id: 'h3', title: 'Interstellar', desc: 'A team of explorers travel through a wormhole.', startMin: 780, endMin: 840 }, // 01:00 - 02:00
    ]
  },
  {
    id: 'cnn',
    name: 'CNN International',
    number: 204,
    category: 'News',
    logo: '📰',
    quality: 'HD',
    isPremium: false,
    programs: [
      { id: 'c1', title: 'Global Newsroom', desc: 'Live breaking news from around the globe.', startMin: 480, endMin: 540 }, // 08:00 - 09:00
      { id: 'c2', title: 'State of the Union', desc: 'Deep-dive political interviews and analysis.', startMin: 540, endMin: 600 }, // 09:00 - 10:00
      { id: 'c3', title: 'Amanpour & Co.', desc: 'Global affairs interview program led by Christiane Amanpour.', startMin: 600, endMin: 690 }, // 10:00 - 11:30
      { id: 'c4', title: 'CNN Business Review', desc: 'Market insights and financial headlines.', startMin: 690, endMin: 750 }, // 11:30 - 12:30
      { id: 'c5', title: 'Global Newsroom Live', desc: 'Late-afternoon international coverage.', startMin: 750, endMin: 840 }, // 12:30 - 02:00
    ]
  },
  {
    id: 'espn',
    name: 'ESPN Sports',
    number: 301,
    category: 'Sports',
    logo: '⚽',
    quality: 'HD 60fps',
    isPremium: true,
    programs: [
      { id: 'e1', title: 'Premier League Live', desc: 'Chelsea vs Arsenal Live match coverage.', startMin: 480, endMin: 600 }, // 08:00 - 10:00
      { id: 'e2', title: 'SportsCenter', desc: 'Daily sports updates, news, and highlights.', startMin: 600, endMin: 660 }, // 10:00 - 11:00
      { id: 'e3', title: 'F1: Monaco Grand Prix', desc: 'Main race coverage of the prestigious Monaco GP.', startMin: 660, endMin: 780 }, // 11:00 - 01:00
      { id: 'e4', title: 'NBA Today', desc: 'Expert panels and match analysis.', startMin: 780, endMin: 840 }, // 01:00 - 02:00
    ]
  },
  {
    id: 'discovery',
    name: 'Discovery Channel',
    number: 405,
    category: 'Documentary',
    logo: '🌍',
    quality: 'HD',
    isPremium: false,
    programs: [
      { id: 'd1', title: 'How It\'s Made', desc: 'Revealing the processes behind everyday items.', startMin: 480, endMin: 510 }, // 08:00 - 08:30
      { id: 'd2', title: 'Deadliest Catch', desc: 'Brave crab fishers navigating wild waters.', startMin: 510, endMin: 600 }, // 08:30 - 10:00
      { id: 'd3', title: 'MythBusters', desc: 'Testing popular myths with science and engineering.', startMin: 600, endMin: 690 }, // 10:00 - 11:30
      { id: 'd4', title: 'Planet Earth Special', desc: 'Exquisite look into natural wonders.', startMin: 690, endMin: 840 }, // 11:30 - 02:00
    ]
  },
  {
    id: 'disney',
    name: 'Disney Channel',
    number: 502,
    category: 'Kids',
    logo: '🏰',
    quality: 'SD',
    isPremium: false,
    programs: [
      { id: 'k1', title: 'Mickey Mouse Clubhouse', desc: 'Fun educational adventures for kids.', startMin: 480, endMin: 540 }, // 08:00 - 09:00
      { id: 'k2', title: 'Gravity Falls', desc: 'Mabel and Dipper investigate weird anomalies.', startMin: 540, endMin: 630 }, // 09:00 - 10:30
      { id: 'k3', title: 'Phineas and Ferb', desc: 'Two stepbrothers make the most of summer vacay.', startMin: 630, endMin: 720 }, // 10:30 - 12:00
      { id: 'k4', title: 'The Owl House', desc: 'Luz stumbles into an ancient fantasy realm.', startMin: 720, endMin: 840 }, // 12:00 - 02:00
    ]
  },
  {
    id: 'mtv',
    name: 'MTV Live',
    number: 608,
    category: 'Music',
    logo: '🎵',
    quality: 'HD',
    isPremium: true,
    programs: [
      { id: 'm1', title: 'Morning Music Hits', desc: 'Upbeat pop tunes to kickstart your day.', startMin: 480, endMin: 570 }, // 08:00 - 09:30
      { id: 'm2', title: 'Top 10 Rock Classics', desc: 'Unforgettable heavy riffs of the 90s.', startMin: 570, endMin: 630 }, // 09:30 - 10:30
      { id: 'm3', title: 'Unplugged Session', desc: 'Intimate acoustic sessions with modern stars.', startMin: 630, endMin: 750 }, // 10:30 - 12:30
      { id: 'm4', title: 'Club MTV', desc: 'Electro and dance beats to move your body.', startMin: 750, endMin: 840 }, // 12:30 - 02:00
    ]
  },
  {
    id: 'natgeo',
    name: 'Nat Geo Wild',
    number: 409,
    category: 'Documentary',
    logo: '🐆',
    quality: '4K Ultra',
    isPremium: false,
    programs: [
      { id: 'n1', title: 'Savage Kingdom', desc: 'Predators fighting for territory in Africa.', startMin: 480, endMin: 570 }, // 08:00 - 09:30
      { id: 'n2', title: 'Ocean Giants', desc: 'Understanding the communication of humpback whales.', startMin: 570, endMin: 660 }, // 09:30 - 11:00
      { id: 'n3', title: 'Secrets of the Zoo', desc: 'A behind-the-scenes look at veterinary care.', startMin: 660, endMin: 750 }, // 11:00 - 12:30
      { id: 'n4', title: 'Prehistoric Predators', desc: 'The engineering mechanics of prehistoric beasts.', startMin: 750, endMin: 840 }, // 12:30 - 02:00
    ]
  }
];

export default function ChannelGuideGrid() {
  // === States ===
  const [selectedCategory, setSelectedCategory] = useState('All');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedProgram, setSelectedProgram] = useState(null);
  const [selectedChannel, setSelectedChannel] = useState(null);
  const [currentTimeMin, setCurrentTimeMin] = useState(615); // Default to 10:15 AM for presentation
  const [bookmarkedIds, setBookmarkedIds] = useState(new Set());
  const [recordingIds, setRecordingIds] = useState(new Set());

  // Simulation of running clock (8:00 AM to 2:00 PM loop)
  useEffect(() => {
    const timer = setInterval(() => {
      setCurrentTimeMin((prev) => {
        if (prev >= END_TIME_MIN) return START_TIME_MIN;
        return prev + 1;
      });
    }, 4000); // 4 seconds speeds up time slightly for visualization
    return () => clearInterval(timer);
  }, []);

  // Format current minutes to standard human time
  const currentTimeString = useMemo(() => {
    const hours24 = Math.floor(currentTimeMin / 60);
    const mins = currentTimeMin % 60;
    const ampm = hours24 >= 12 ? 'PM' : 'AM';
    const hours12 = hours24 % 12 === 0 ? 12 : hours24 % 12;
    const paddedMins = mins.toString().padStart(2, '0');
    return `${hours12}:${paddedMins} ${ampm}`;
  }, [currentTimeMin]);

  // Filter channels based on Search and Category
  const filteredChannels = useMemo(() => {
    return CHANNELS_DATA.filter((channel) => {
      const matchesCategory = selectedCategory === 'All' || channel.category === selectedCategory;
      const matchesSearch = channel.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
        channel.programs.some((prog) => prog.title.toLowerCase().includes(searchQuery.toLowerCase()));
      return matchesCategory && matchesSearch;
    });
  }, [selectedCategory, searchQuery]);

  // Bookmarking handler
  const toggleBookmark = (id) => {
    setBookmarkedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  // Recording handler
  const toggleRecording = (id) => {
    setRecordingIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  return (
    <div className="w-full min-h-screen bg-[#0C0C0F] text-[#E6E1E5] font-sans antialiased selection:bg-[#381E72] selection:text-[#D0BCFF]">
      
      {/* 1. Header & Live Clock Banner */}
      <header className="border-b border-[#2D2A31] bg-[#16151A] px-4 py-5 md:px-8 shadow-md">
        <div className="max-w-7xl mx-auto flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-3xl">📺</span>
              <h1 className="text-2xl font-black tracking-tight bg-gradient-to-r from-[#D0BCFF] to-[#8C75FF] bg-clip-text text-transparent">
                OneScreen TV Scheduler
              </h1>
              <span className="bg-[#381E72] text-[#D0BCFF] text-xs font-semibold px-2 py-0.5 rounded-full border border-[#49454F]">
                Web EPG Grid v2.1
              </span>
            </div>
            <p className="text-xs text-[#938F99] mt-1 ml-1">
              Responsive Live Channel Guide, Schedule Planner and Virtual DVR Controller.
            </p>
          </div>

          {/* Simulated Time Engine Indicator */}
          <div className="flex items-center gap-4 bg-[#1C1B1F] border border-[#49454F] px-4 py-2 rounded-xl self-start md:self-auto">
            <div className="relative flex h-3 w-3">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#EF4444] opacity-75"></span>
              <span className="relative inline-flex rounded-full h-3 w-3 bg-[#EF4444]"></span>
            </div>
            <div className="text-right">
              <div className="text-xs text-[#938F99] uppercase font-bold tracking-wider">Simulated Live Time</div>
              <div className="text-lg font-mono font-bold text-white tracking-widest">{currentTimeString}</div>
            </div>
          </div>
        </div>
      </header>

      {/* Main Container */}
      <main className="max-w-7xl mx-auto px-4 py-6 md:px-8 space-y-6">
        
        {/* 2. Control & Search Bar */}
        <section className="bg-[#16151A] border border-[#2D2A31] rounded-2xl p-4 md:p-6 shadow-sm space-y-4">
          <div className="flex flex-col lg:flex-row gap-4 items-stretch lg:items-center justify-between">
            {/* Search Input */}
            <div className="relative flex-1">
              <span className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-[#938F99]">
                🔍
              </span>
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search channels, schedules, movie titles, news..."
                className="w-full bg-[#1C1B1F] border border-[#49454F] rounded-xl pl-10 pr-4 py-3 text-sm text-white placeholder-[#938F99] focus:outline-none focus:ring-2 focus:ring-[#8C75FF] focus:border-transparent transition-all"
              />
              {searchQuery && (
                <button
                  onClick={() => setSearchQuery('')}
                  className="absolute inset-y-0 right-0 pr-3 flex items-center text-[#938F99] hover:text-white"
                >
                  ✕
                </button>
              )}
            </div>

            {/* Simulated DVR Storage quick info */}
            <div className="flex items-center gap-3 bg-[#1C1B1F] px-4 py-2 rounded-xl border border-[#2D2A31] text-xs">
              <span className="text-[#D0BCFF]">💽</span>
              <div>
                <span className="text-[#938F99]">DVR Cloud Storage: </span>
                <span className="font-bold text-white">42.5 GB / 100 GB</span>
              </div>
              <div className="w-16 bg-[#2D2A31] h-1.5 rounded-full overflow-hidden">
                <div className="bg-[#8C75FF] h-full" style={{ width: '42.5%' }}></div>
              </div>
            </div>
          </div>

          {/* Category Quick Chips */}
          <div className="flex flex-wrap gap-2 items-center">
            <span className="text-xs font-bold text-[#938F99] uppercase tracking-wider mr-2">Filter Category:</span>
            {CATEGORIES.map((cat) => {
              const isSelected = selectedCategory === cat;
              return (
                <button
                  key={cat}
                  onClick={() => setSelectedCategory(cat)}
                  className={`px-4 py-1.5 rounded-lg text-xs font-semibold transition-all ${
                    isSelected
                      ? 'bg-[#8C75FF] text-white shadow-md transform scale-105'
                      : 'bg-[#1C1B1F] text-[#E6E1E5] hover:bg-[#2D2A31] border border-[#49454F]'
                  }`}
                >
                  {cat}
                </button>
              );
            })}
          </div>
        </section>

        {/* 3. The Interactive Channel Guide Grid Component */}
        <section className="bg-[#16151A] border border-[#2D2A31] rounded-2xl overflow-hidden shadow-2xl">
          
          {/* Legend Details */}
          <div className="flex flex-wrap items-center justify-between gap-3 bg-[#1C1B1F] px-4 py-3 text-xs border-b border-[#2D2A31] text-[#938F99]">
            <div className="flex items-center gap-4">
              <div className="flex items-center gap-1.5">
                <span className="inline-block w-2.5 h-2.5 rounded-full bg-[#EF4444]"></span>
                <span>Live Broadcast</span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="inline-block w-2.5 h-2.5 rounded-full bg-[#381E72]"></span>
                <span>Upcoming Program</span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="inline-block w-2.5 h-2.5 rounded bg-gradient-to-r from-red-600 to-red-600"></span>
                <span>Red Line: Playhead Marker</span>
              </div>
            </div>
            <div className="font-mono text-[11px]">
              Showing {filteredChannels.length} out of {CHANNELS_DATA.length} Channels
            </div>
          </div>

          {/* EPG Scroll container */}
          <div className="relative w-full overflow-x-auto overflow-y-hidden custom-scrollbar">
            
            {/* The absolute container with calculated width to host both header times and EPG body */}
            <div className="min-w-max flex flex-col relative" style={{ width: `${180 + TOTAL_DURATION_MIN * PIXELS_PER_MINUTE}px` }}>
              
              {/* === Grid Header: Time Slots Row === */}
              <div className="flex border-b border-[#2D2A31] bg-[#131216] select-none h-12 items-center">
                
                {/* Fixed Top Left corner block above the Channel column */}
                <div className="sticky left-0 z-20 w-[180px] bg-[#131216] text-[#938F99] border-r border-[#2D2A31] h-full flex items-center justify-center font-bold text-xs uppercase tracking-wider shadow-md">
                  Channels
                </div>

                {/* Horizontal Time ticks */}
                <div className="flex relative h-full items-center">
                  {TIME_SLOTS.map((slot) => {
                    const leftOffset = (slot.timeInMin - START_TIME_MIN) * PIXELS_PER_MINUTE;
                    return (
                      <div
                        key={slot.id}
                        className="absolute text-xs font-mono font-bold text-[#938F99] border-l border-[#2D2A31] pl-2 h-1/2 flex items-center"
                        style={{
                          left: `${leftOffset}px`,
                          width: `${SLOT_WIDTH_PX}px`,
                        }}
                      >
                        {slot.label}
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* === Grid Body: Channels and Programs === */}
              <div className="flex flex-col divide-y divide-[#2D2A31] relative">
                
                {/* --- Red Live Playhead Marker Line --- */}
                {currentTimeMin >= START_TIME_MIN && currentTimeMin <= END_TIME_MIN && (
                  <div
                    className="absolute top-0 bottom-0 z-10 w-[2px] bg-[#EF4444] pointer-events-none transition-all duration-1000 ease-linear shadow-[0_0_8px_#EF4444]"
                    style={{
                      left: `${180 + (currentTimeMin - START_TIME_MIN) * PIXELS_PER_MINUTE}px`,
                    }}
                  >
                    <div className="absolute top-0 -left-[5px] w-3 h-3 bg-[#EF4444] rounded-full shadow-[0_0_6px_#EF4444]"></div>
                  </div>
                )}

                {/* --- Channel rows --- */}
                {filteredChannels.length > 0 ? (
                  filteredChannels.map((channel) => (
                    <div key={channel.id} className="flex hover:bg-[#1E1D24] transition-colors group h-20 items-center">
                      
                      {/* Fixed sticky channel tag cell */}
                      <div className="sticky left-0 z-20 w-[180px] bg-[#16151A] border-r border-[#2D2A31] h-full p-3 flex items-center justify-between shadow-lg group-hover:bg-[#1C1B22] transition-colors">
                        <div className="flex items-center gap-2.5 overflow-hidden">
                          {/* Channel Logo Emoji block */}
                          <div className="flex-shrink-0 w-10 h-10 rounded-full bg-[#1C1B1F] flex items-center justify-center text-xl border border-[#2D2A31] shadow-inner">
                            {channel.logo}
                          </div>
                          
                          <div className="overflow-hidden">
                            <div className="font-bold text-sm text-white truncate group-hover:text-[#D0BCFF] transition-colors">
                              {channel.name}
                            </div>
                            <div className="flex items-center gap-1.5 mt-0.5">
                              <span className="text-[10px] bg-[#2D2A31] text-[#938F99] px-1 py-0.2 rounded font-mono">
                                CH {channel.number}
                              </span>
                              {channel.isPremium && (
                                <span className="text-[9px] bg-[#EF4444]/25 text-[#FF8B8B] font-extrabold px-1 rounded uppercase tracking-wide">
                                  PREM
                                </span>
                              )}
                            </div>
                          </div>
                        </div>
                        
                        <div className="text-[10px] text-[#938F99] uppercase font-bold pr-1">
                          {channel.quality}
                        </div>
                      </div>

                      {/* Programs scrollable timeline wrapper for this channel */}
                      <div className="flex relative h-full w-full">
                        {channel.programs.map((program) => {
                          const leftOffset = (program.startMin - START_TIME_MIN) * PIXELS_PER_MINUTE;
                          const width = (program.endMin - program.startMin) * PIXELS_PER_MINUTE;
                          
                          // Determine live status based on simulated current time
                          const isLive = currentTimeMin >= program.startMin && currentTimeMin < program.endMin;
                          const isBookmarked = bookmarkedIds.has(program.id);
                          const isRecording = recordingIds.has(program.id);

                          return (
                            <div
                              key={program.id}
                              onClick={() => {
                                setSelectedProgram(program);
                                setSelectedChannel(channel);
                              }}
                              className={`absolute h-[calc(100%-12px)] my-1.5 rounded-xl border p-2.5 cursor-pointer flex flex-col justify-between transition-all select-none overflow-hidden hover:shadow-[0_4px_12px_rgba(0,0,0,0.5)] ${
                                isLive
                                  ? 'bg-[#EF4444]/10 border-[#EF4444] hover:bg-[#EF4444]/20'
                                  : 'bg-[#1C1B1F] border-[#49454F] hover:bg-[#2D2A31] hover:border-[#8C75FF]'
                              }`}
                              style={{
                                left: `${leftOffset}px`,
                                width: `${width - 6}px`, // Slight subtraction for horizontal margins
                              }}
                            >
                              <div className="overflow-hidden">
                                <div className="flex items-center justify-between gap-1">
                                  {/* Live dot or normal tag */}
                                  <div className="flex items-center gap-1 overflow-hidden">
                                    {isLive ? (
                                      <span className="flex-shrink-0 flex h-2 w-2 relative">
                                        <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#EF4444] opacity-75"></span>
                                        <span className="relative inline-flex rounded-full h-2 w-2 bg-[#EF4444]"></span>
                                      </span>
                                    ) : (
                                      <span className="w-1.5 h-1.5 rounded-full bg-[#938F99]"></span>
                                    )}
                                    <span className={`text-[10px] font-bold uppercase tracking-wider truncate ${
                                      isLive ? 'text-[#FF8B8B]' : 'text-[#938F99]'
                                    }`}>
                                      {isLive ? 'Live Stream' : 'Upcoming'}
                                    </span>
                                  </div>

                                  {/* Bookmark / Record indicators */}
                                  <div className="flex items-center gap-1 flex-shrink-0">
                                    {isRecording && <span className="text-red-500 text-xs animate-pulse">🔴 REC</span>}
                                    {isBookmarked && <span className="text-[#D0BCFF] text-xs">🔔</span>}
                                  </div>
                                </div>

                                <h4 className="font-extrabold text-sm text-white truncate mt-1 group-hover:text-[#D0BCFF] transition-colors">
                                  {program.title}
                                </h4>
                              </div>

                              <div className="flex items-center justify-between gap-2 mt-1">
                                {/* Time ranges */}
                                <span className="text-[10px] font-mono text-[#938F99] truncate">
                                  {formatMinutesToTime(program.startMin)} - {formatMinutesToTime(program.endMin)}
                                </span>

                                {/* Mini visual progress bar if Live */}
                                {isLive && (
                                  <div className="w-12 bg-[#2D2A31] h-1 rounded-full overflow-hidden flex-shrink-0">
                                    <div
                                      className="bg-[#EF4444] h-full"
                                      style={{
                                        width: `${((currentTimeMin - program.startMin) / (program.endMin - program.startMin)) * 100}%`,
                                      }}
                                    ></div>
                                  </div>
                                )}
                              </div>
                            </div>
                          );
                        })}
                      </div>

                    </div>
                  ))
                ) : (
                  <div className="flex flex-col items-center justify-center py-16 px-4 text-[#938F99]">
                    <span className="text-4xl mb-2">🔍</span>
                    <h3 className="font-bold text-lg text-white">No Schedules Found</h3>
                    <p className="text-xs mt-1 text-center max-w-sm">
                      We couldn't find any channels or programs matching your filters. Try clearing your search query or choosing another category.
                    </p>
                  </div>
                )}
              </div>

            </div>
          </div>
        </section>
      </main>

      {/* 4. Details Inspect Modal Sheet */}
      {selectedProgram && selectedChannel && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm transition-opacity">
          
          <div className="w-full max-w-lg bg-[#1C1B1F] border border-[#49454F] rounded-3xl overflow-hidden shadow-2xl transform transition-transform scale-100">
            
            {/* Modal Header */}
            <div className="bg-gradient-to-r from-[#16151A] to-[#201F25] px-6 py-5 border-b border-[#2D2A31] flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-full bg-[#0C0C0F] border border-[#49454F] flex items-center justify-center text-xl">
                  {selectedChannel.logo}
                </div>
                <div>
                  <h3 className="font-bold text-white text-base leading-tight">
                    {selectedChannel.name}
                  </h3>
                  <p className="text-xs text-[#938F99]">
                    Channel {selectedChannel.number} • {selectedChannel.category}
                  </p>
                </div>
              </div>

              <button
                onClick={() => {
                  setSelectedProgram(null);
                  setSelectedChannel(null);
                }}
                className="w-8 h-8 rounded-full bg-[#1C1B1F] border border-[#2D2A31] hover:bg-[#2D2A31] hover:text-white transition-colors flex items-center justify-center text-[#938F99]"
              >
                ✕
              </button>
            </div>

            {/* Modal Body */}
            <div className="p-6 space-y-5">
              
              {/* Program details banner */}
              <div>
                <div className="flex items-center gap-2 mb-1.5">
                  {/* Broadcast Badge */}
                  {currentTimeMin >= selectedProgram.startMin && currentTimeMin < selectedProgram.endMin ? (
                    <span className="bg-[#EF4444]/20 border border-[#EF4444] text-[#FF8B8B] text-[10px] font-extrabold px-2 py-0.5 rounded uppercase tracking-wider">
                      LIVE NOW
                    </span>
                  ) : (
                    <span className="bg-[#381E72] text-[#D0BCFF] text-[10px] font-extrabold px-2 py-0.5 rounded uppercase tracking-wider">
                      UPCOMING
                    </span>
                  )}

                  <span className="text-xs font-mono text-[#938F99]">
                    🕒 {formatMinutesToTime(selectedProgram.startMin)} - {formatMinutesToTime(selectedProgram.endMin)}
                    {' '}({(selectedProgram.endMin - selectedProgram.startMin)} min)
                  </span>
                </div>

                <h2 className="text-xl font-extrabold text-white leading-snug">
                  {selectedProgram.title}
                </h2>
              </div>

              {/* Description */}
              <div className="bg-[#131216] border border-[#2D2A31] rounded-2xl p-4">
                <p className="text-sm text-[#E6E1E5] leading-relaxed">
                  {selectedProgram.desc}
                </p>
              </div>

              {/* Live Program Progress bar indicator */}
              {currentTimeMin >= selectedProgram.startMin && currentTimeMin < selectedProgram.endMin && (
                <div className="space-y-1.5">
                  <div className="flex items-center justify-between text-xs font-mono text-[#938F99]">
                    <span>Elapsed: {currentTimeMin - selectedProgram.startMin}m</span>
                    <span>Remaining: {selectedProgram.endMin - currentTimeMin}m</span>
                  </div>
                  <div className="w-full bg-[#2D2A31] h-2 rounded-full overflow-hidden">
                    <div
                      className="bg-gradient-to-r from-[#EF4444] to-[#FF8B8B] h-full"
                      style={{
                        width: `${((currentTimeMin - selectedProgram.startMin) / (selectedProgram.endMin - selectedProgram.startMin)) * 100}%`,
                      }}
                    ></div>
                  </div>
                </div>
              )}

              {/* Actions Grid */}
              <div className="grid grid-cols-2 gap-3 pt-2">
                {/* 1. Watch Button (Enabled for Live only) */}
                <button
                  disabled={!(currentTimeMin >= selectedProgram.startMin && currentTimeMin < selectedProgram.endMin)}
                  onClick={() => alert(`Tuning stream for ${selectedProgram.title}... Enjoy viewing!`)}
                  className={`flex items-center justify-center gap-2 py-3 rounded-xl text-xs font-bold transition-all ${
                    currentTimeMin >= selectedProgram.startMin && currentTimeMin < selectedProgram.endMin
                      ? 'bg-emerald-600 text-white hover:bg-emerald-500 shadow-md transform hover:-translate-y-0.5'
                      : 'bg-zinc-800 text-zinc-500 cursor-not-allowed border border-zinc-700'
                  }`}
                >
                  <span>▶️</span>
                  <span>{currentTimeMin >= selectedProgram.startMin && currentTimeMin < selectedProgram.endMin ? 'Play Live Stream' : 'Live Only'}</span>
                </button>

                {/* 2. Bookmark / Reminder toggle */}
                <button
                  onClick={() => toggleBookmark(selectedProgram.id)}
                  className={`flex items-center justify-center gap-2 py-3 rounded-xl text-xs font-bold transition-all border ${
                    bookmarkedIds.has(selectedProgram.id)
                      ? 'bg-[#381E72]/40 border-[#8C75FF] text-[#D0BCFF]'
                      : 'bg-[#1C1B1F] border-[#49454F] text-white hover:bg-[#2D2A31]'
                  }`}
                >
                  <span>{bookmarkedIds.has(selectedProgram.id) ? '🔔 Active' : '🔕 Set Reminder'}</span>
                </button>

                {/* 3. Cloud DVR Recording Toggle */}
                <button
                  onClick={() => toggleRecording(selectedProgram.id)}
                  className={`col-span-2 flex items-center justify-center gap-2 py-3 rounded-xl text-xs font-bold transition-all border ${
                    recordingIds.has(selectedProgram.id)
                      ? 'bg-red-500/20 border-red-500 text-red-400 hover:bg-red-500/30'
                      : 'bg-[#1C1B1F] border-[#49454F] text-white hover:bg-[#2D2A31]'
                  }`}
                >
                  <span className="text-red-500">🔴</span>
                  <span>{recordingIds.has(selectedProgram.id) ? 'Recording Scheduled (Cancel DVR)' : 'Record on Cloud DVR'}</span>
                </button>
              </div>

            </div>
          </div>
        </div>
      )}

      {/* Footer details */}
      <footer className="max-w-7xl mx-auto px-4 py-8 md:px-8 border-t border-[#2D2A31] text-[#938F99] text-xs flex flex-col sm:flex-row items-center justify-between gap-4">
        <div>
          <p>© 2026 OneScreen TV systems, Inc. All rights reserved.</p>
          <p className="mt-1 text-[11px] text-[#49454F]">Built with React 18, Tailwind CSS, responsive sticky coordinates and high performance flex layouts.</p>
        </div>
        <div className="flex gap-4">
          <a href="#privacy" className="hover:text-white transition-colors">Privacy Policy</a>
          <a href="#terms" className="hover:text-white transition-colors">DVR Terms of Use</a>
          <a href="#help" className="hover:text-white transition-colors">Support Helpline</a>
        </div>
      </footer>

    </div>
  );
}

// === Helper Functions ===

// Formats minutes past midnight to human readable time: e.g. 480 -> 08:00 AM
function formatMinutesToTime(totalMin) {
  const hours24 = Math.floor(totalMin / 60);
  const mins = totalMin % 60;
  const ampm = hours24 >= 12 ? 'PM' : 'AM';
  const hours12 = hours24 % 12 === 0 ? 12 : hours24 % 12;
  const paddedMins = mins.toString().padStart(2, '0');
  const paddedHours = hours12.toString().padStart(2, '0');
  return `${paddedHours}:${paddedMins} ${ampm}`;
}

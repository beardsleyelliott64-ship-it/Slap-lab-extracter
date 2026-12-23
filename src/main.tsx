import React, { useMemo, useRef, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { ChevronDown, ChevronRight, Folder, FolderPlus, File, FileArchive, FileImage, FileText, Upload, Trash2, ArrowUp, Search, Package, CheckCircle2, X } from 'lucide-react';
import './style.css';

type Entry = { name: string; kind: 'folder' | 'file'; date: string; size?: number };
const seed: Entry[] = [
  {name:'$recycle_bin$',kind:'folder',date:'2026-07-04 14:56'}, {name:'.mixplorer',kind:'folder',date:'2026-10-23 14:55'},
  {name:'.recycle',kind:'folder',date:'2026-09-30 16:41'}, {name:'Alarms',kind:'folder',date:'2026-12-12 14:56'},
  {name:'Android',kind:'folder',date:'2026-09-08 02:55'}, {name:'AppManager',kind:'folder',date:'2026-11-25 21:22'},
  {name:'Audiobooks',kind:'folder',date:'2026-12-09 20:25'}, {name:'DCIM',kind:'folder',date:'2026-12-09 20:25'},
  {name:'Documents',kind:'folder',date:'2026-12-09 20:25'}, {name:'Download',kind:'folder',date:'2026-12-09 20:25'},
  {name:'Movies',kind:'folder',date:'2026-12-09 20:25'}, {name:'Music',kind:'folder',date:'2026-12-09 20:25'}
];
const games=['Select installed game','Phantom APK Extractor (com.phantom.apkextractor)','Animal Company','Gorilla Tag','Bonelab','Beat Saber'];
function App(){
 const [tab,setTab]=useState<'PATCHER'|'FILES'>('PATCHER'); const [game,setGame]=useState(games[1]);
 const [mod,setMod]=useState<File|null>(null); const [path,setPath]=useState('/sdcard/'); const [entries,setEntries]=useState<Entry[]>(seed);
 const [filter,setFilter]=useState(''); const [selected,setSelected]=useState<string[]>([]); const [logs,setLogs]=useState<string[]>(['[*] ready','[*] loaded 76 games','[*] checking root...']);
 const [toast,setToast]=useState(''); const [folderName,setFolderName]=useState(''); const [creating,setCreating]=useState(false);
 const uploadRef=useRef<HTMLInputElement>(null); const soRef=useRef<HTMLInputElement>(null);
 const shown=useMemo(()=>entries.filter(e=>e.name.toLowerCase().includes(filter.toLowerCase())),[entries,filter]);
 const notify=(s:string)=>{setToast(s);window.setTimeout(()=>setToast(''),2300)};
 const addFiles=(list:FileList|null)=>{if(!list?.length)return;const fresh=Array.from(list).map(f=>({name:f.name,kind:'file' as const,date:new Date().toISOString().slice(0,16).replace('T',' '),size:f.size}));setEntries(v=>[...v,...fresh]);notify(`${fresh.length} item(s) added to this local view`)};
 const makeFolder=()=>{if(!folderName.trim())return;setEntries(v=>[...v,{name:folderName.trim(),kind:'folder',date:new Date().toISOString().slice(0,16).replace('T',' ')}]);setFolderName('');setCreating(false)};
 const shortcut=(p:string)=>{setPath(p);setFilter('');setSelected([]);};
 const runPatch=()=>{if(!mod){notify('Choose a compatible .so file first');return}setLogs(v=>[...v,'[*] selected '+mod.name,'[*] patch engine is not connected in this build']);notify('Patch engine not connected yet')};
 return <div className="vrRoot"><section className="panel">
  <header className="header"><div className="brandMark"><Package size={23}/></div><strong>QUEST PATCHER</strong><span className="buildTag">PHANTOM</span></header>
  <nav className="tabs"><button className={tab==='PATCHER'?'active':''} onClick={()=>setTab('PATCHER')}>PATCHER</button><button className={tab==='FILES'?'active':''} onClick={()=>setTab('FILES')}>FILES</button></nav>
  {tab==='PATCHER'?<main className="patchView">
   <label className="label">TARGET GAME</label><div className="gameSelect"><select value={game} onChange={e=>setGame(e.target.value)}>{games.map(g=><option key={g}>{g}</option>)}</select><ChevronDown size={17}/></div>
   <button className="modSelect" onClick={()=>soRef.current?.click()}>{mod?mod.name.toUpperCase():'NO MENU SELECTED — TAP TO PICK .SO'}</button><input ref={soRef} hidden type="file" accept=".so" onChange={e=>setMod(e.target.files?.[0]||null)}/>
   <button className="primary" onClick={runPatch}>PATCH SELECTED APP</button>
   <label className="label logLabel">LOG</label><div className="logBox">{logs.map((l,i)=><div key={i} className={l.startsWith('[+]')?'success':''}>{l}</div>)}</div>
  </main>:<main className="filesView">
   <div className="currentPath"><span>{path}</span></div>
   <div className="pathControls"><button onClick={()=>shortcut('/')}><ArrowUp size={13}/> UP</button><input value={path} onChange={e=>setPath(e.target.value)} onKeyDown={e=>e.key==='Enter'&&notify('Path updated in local view')} /><button onClick={()=>notify('Path opened in local view')}>GO</button></div>
   <div className="shortcuts">{['SDCARD','DOWNLOAD','ANDROID/DATA','GAME MODS','LOCAL/TMP','ROOT /'].map((x,i)=><button key={x} onClick={()=>shortcut(['/sdcard/','/sdcard/Download/','/sdcard/Android/data/','/sdcard/Game Mods/','/data/local/tmp/','/'][i])}>{x}</button>)}</div>
   <div className="filterRow"><input value={filter} onChange={e=>setFilter(e.target.value)} placeholder="Filter this folder"/><button onClick={()=>setCreating(true)}><FolderPlus size={14}/> + FOLDER</button></div>
   {creating&&<div className="createRow"><input autoFocus value={folderName} onChange={e=>setFolderName(e.target.value)} onKeyDown={e=>e.key==='Enter'&&makeFolder()} placeholder="Folder name"/><button onClick={makeFolder}>CREATE</button><button onClick={()=>setCreating(false)}><X size={14}/></button></div>}
   <div className="actionRow"><button className="light" onClick={()=>uploadRef.current?.click()}><Upload size={14}/> UPLOAD</button><button onClick={()=>{if(!selected.length){notify('Select items first');return}setEntries(v=>v.filter(x=>!selected.includes(x.name)));setSelected([])}}><Trash2 size={14}/> DELETE</button></div>
   <input ref={uploadRef} hidden type="file" multiple onChange={e=>addFiles(e.target.files)}/>
   <div className="listBox">{shown.map(e=><button key={e.name} className={'fileEntry '+(selected.includes(e.name)?'selected':'')} onClick={()=>e.kind==='folder'?shortcut(path.replace(/\/$/,'')+'/'+e.name+'/'):setSelected(v=>v.includes(e.name)?v.filter(x=>x!==e.name):[...v,e.name])}>
    <span className="folderIcon">{e.kind==='folder'?<Folder size={25} fill="currentColor"/>:e.name.endsWith('.apk')||e.name.endsWith('.qmod')?<FileArchive size={22}/>:e.name.match(/\.(png|jpg|webp)$/i)?<FileImage size={22}/>:e.name.endsWith('.txt')?<FileText size={22}/>:<File size={22}/>}</span><span className="entryText"><b>{e.name}</b><small>{e.date}</small></span><ChevronRight size={17} className="chevron"/>
   </button>)}{!shown.length&&<div className="empty">No files in this folder</div>}</div>
   <div className="itemCount">[+] {shown.length} items</div>
  </main>}
 </section>{toast&&<div className="toast"><CheckCircle2 size={16}/>{toast}</div>}</div>
}
createRoot(document.getElementById('root')!).render(<App/>);

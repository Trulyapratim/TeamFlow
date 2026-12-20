import React, {useState} from 'react';

export function Avatar({name}) {
  return <span className="avatar" aria-hidden="true">{name.split(' ').map(n=>n[0]).join('').slice(0,2)}</span>;
}

export function Overview({data}) {
  const {employees, projects} = data;
  const open = projects.filter(p=>p.status !== 'COMPLETED');
  const places = open.reduce((total,p)=>total+p.maxTeamSize-p.members.length,0);
  const staffed = new Set(open.flatMap(p=>p.members));
  const stats = [
    ['Employees',employees.length,'employees'],
    ['Active projects',open.filter(p=>p.status==='ACTIVE').length,'projects?status=ACTIVE'],
    ['Open places',places,'projects?status=open'],
    ['Unassigned',employees.length-staffed.size,'employees?status=open']
  ];
  return <>
    <div className="heading"><div><h1>Team overview</h1><p>Staffing across active and planned projects</p></div>
      <div className="actions"><a className="action" href="#employees?status=new">Add employee</a>
      <a className="action primary" href="#allocations">Allocate employees</a></div></div>
    <div className="stats">{stats.map(([label,value,path])=>
      <a className="panel" key={label} href={'#'+path}><small>{label} ↗</small><strong>{value}</strong></a>)}</div>
    <div className="allocation">
      <section className="panel inset"><div className="review-title"><h2>Project capacity</h2><a className="detail" href="#projects">All projects →</a></div>
        {!open.length && <p>No active or planned projects.</p>}
        {open.map(p=><a className="capacity" key={p.projectId} href={'#assignments?projectId='+p.projectId}>
          <div className="review-title"><strong>{p.projectName}</strong><span>{p.members.length} / {p.maxTeamSize}</span></div>
          <progress aria-label={p.projectName} max={p.maxTeamSize} value={p.members.length}/>
          <small>{p.status==='ACTIVE'?'Active':'Planned'} · {p.members.length===p.maxTeamSize?'Fully staffed':(p.maxTeamSize-p.members.length)+' open'}</small>
        </a>)}</section>
      <section className="panel inset"><div className="review-title"><h2>Team coverage</h2><a className="detail" href="#assignments">Assignments →</a></div>
        {!employees.length && <p>No employees yet.</p>}
        {employees.map(e=><a key={e.id} className="person" href={'#assignments?id='+e.id}>
          <Avatar name={e.name}/><div><strong>{e.name}</strong>
          <small>{open.filter(p=>p.members.includes(e.id)).map(p=>p.projectName).join(', ') || 'Unassigned'}</small></div><span className="mode">→</span></a>)}</section>
    </div>
  </>;
}

export function AdminMenu({username,changePassword,endSession,logout}) {
  const [view,setView] = useState('');
  const [error,setError] = useState('');
  const dialog = React.useRef(null);
  const menu = React.useRef(null);
  React.useEffect(()=>{
    function closeOutside(event) {
      if (!menu.current.contains(event.target)) menu.current.open=false;
    }
    document.addEventListener('pointerdown',closeOutside);
    return ()=>document.removeEventListener('pointerdown',closeOutside);
  },[]);
  function show(next) {
    menu.current.open=false;
    setView(next);
    setError('');
    if (!dialog.current.open) dialog.current.showModal();
  }
  async function save(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    if(values.get('new')!==values.get('repeat')) return setError('New passwords do not match.');
    try { await changePassword(values.get('current'),values.get('new')); endSession(); }
    catch(problem) { setError(problem.message); }
  }
  return <div className="mode">
    <details ref={menu} className="account" onBlur={e=>{if(e.relatedTarget && !e.currentTarget.contains(e.relatedTarget)) e.currentTarget.open=false;}}
      onKeyDown={e=>{if(e.key==='Escape') e.currentTarget.open=false;}}>
      <summary><Avatar name="TeamFlow Admin"/><span>Administrator<small>{username}</small></span>⌄</summary>
      <div className="panel"><button onClick={()=>show('My profile')}>My profile</button>
        <button onClick={()=>show('Change password')}>Change password</button><button onClick={logout}>Sign out</button></div>
    </details>
    <dialog ref={dialog} className="panel inset" aria-label={view} onClose={()=>setView('')}>
      <div className="review-title"><h2>{view}</h2><button aria-label="Close" onClick={()=>dialog.current.close()}>×</button></div>
      {view==='My profile' ? <div className="stack spaced"><strong>TeamFlow Administrator</strong>{username}
        <button onClick={()=>show('Change password')}>Change password</button></div> :
        view && <form className="stack spaced" onSubmit={save}>
          <small>You’ll sign in again after saving.</small>
          {['Current password','New password','Confirm new password'].map((label,i)=><label key={label} className="field">{label}
            <input type="password" name={['current','new','repeat'][i]} required minLength={i?12:1} placeholder={i?'At least 12 characters':''}/></label>)}
          {error && <p className="error" role="alert">{error}</p>}<button className="primary">Save and sign out</button>
        </form>}
    </dialog>
  </div>;
}

import {Overview, AdminMenu, Avatar} from './Overview.jsx';
import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { allocation, createDemoApi} from './demo.js';
import './styles.css';

const demoApi = createDemoApi();
const sections = { dashboard: 'Dashboard', projects: 'Projects', employees: 'Employees', allocations: 'Allocate employees', assignments: 'Manage assignments', accounts: 'Accounts' };
const statuses = ['PLANNED', 'ACTIVE', 'COMPLETED'];
const titleCase = text => text[0].toUpperCase() + text.slice(1).toLowerCase();
const number = new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 });
const fields = {
  projects: [
    ['projectName', 'Project name', 'text'], ['clientName', 'Client', 'text', { required: false }],
    ['startDate', 'Start date', 'date'], ['budget', 'Budget', 'number', { step: .01, min: 0, max: 999999999999.99 }],
    ['maxTeamSize', 'Team limit', 'number', { step: 1, min: 1, max: 2147483647 }], ['status', 'Status', 'select']
  ],
  employees: [
    ['name', 'Name', 'text'], ['email', 'Email', 'email'], ['designation', 'Designation', 'text'],
    ['salary', 'Salary', 'number', { step: .01, min: 0, max: 9999999999.99 }]
  ]
};

function route() {
  const [page, query] = location.hash.slice(1).split('?');
  return { page: Object.hasOwn(sections, page) ? page : 'dashboard', status: new URLSearchParams(query).get('status') };
}

function App() {
  const [{ page, status }, setRoute] = useState(route);
  const [user, setUser] = useState(null);
  const api = demoApi.request;
  function logout() { demoApi.logout(); setUser(null); location.hash = ''; }
  useEffect(() => {
    const update = () => setRoute(route());
    addEventListener('hashchange', update);
    return () => removeEventListener('hashchange', update);
  }, []);
  useEffect(() => { document.title = `${!user?'Sign in':user.admin?sections[page]:'My workspace'} | TeamFlow`; }, [page,user]);

  if (!user) return <SignIn enter={identity=>{
    if(identity.admin) location.hash='dashboard';
    setUser(identity);
  }}/>;
  if (!user.admin) return <Employee user={user} logout={logout}/>;

  return <>
    <header className="topbar"><div className="shell bar">
      <a className="brand" href="#dashboard"><span className="mark" aria-hidden="true"><i/><i/><i/><i/></span>TeamFlow</a>
      <nav aria-label="Workspace">{Object.entries(sections).map(([key, label]) =>
        <a key={key} href={`#${key}`} aria-current={page === key ? 'page' : undefined}>{label}</a>
      )}</nav>
      <AdminMenu api={demoApi} logout={logout}/>
    </div></header>
    <main className="shell">
      {page === 'dashboard' ? <Overview data={demoApi.snapshot()}/> : page === 'accounts' ? <Accounts/> : page === 'assignments' ? <Assignments key={location.hash}/> :
       page === 'allocations' ? <Allocations api={api}/> :
       <Directory key={page + status} api={api} page={page} status={status}/>}
    </main>
  </>;
}

function Heading({ title, description, children }) {
  return <div className="heading"><div><h1>{title}</h1><p>{description}</p></div>{children}</div>;
}

function Badge({ value }) {
  return <span className="badge" data-value={value}>{titleCase(value)}</span>;
}

function Feedback({ error, notice }) {
  return <>
    {error && <p className="feedback error" role="alert">{error}</p>}
    {notice && <p className="feedback" role="status">{notice}</p>}
  </>;
}

function Directory({ api, page, status }) {
  const projects = page === 'projects';
  const label = projects ? 'project' : 'employee';
  const nameKey = projects ? 'projectName' : 'name';
  const idKey = projects ? 'projectId' : 'id';
  const path = page;
  const [records, setRecords] = useState(null);
  const [search, setSearch] = useState('');
  const [editor, setEditor] = useState(status==='new'?{}:null);
  const [removal, setRemoval] = useState(null);
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    let current = true;
    api(path).then(result => { if (current) setRecords(result); })
      .catch(problem => { if (current) setError(problem.message); });
    return () => { current = false; };
  }, [api, path, revision]);

  function openForm(record, deleting = false) {
    setError('');
    setNotice('');
    setEditor(deleting ? null : record);
    setRemoval(deleting ? record : null);
  }

  async function apply(method, record, data) {
    setBusy(true);
    setError('');
    setNotice('');
    const id = record[idKey];
    try {
      const saved = await api(id == null ? path : `${path}/${id}`, method, data);
      setRecords(previous => {
        if (method === 'POST') return [...previous, saved];
        if (method === 'PUT') return previous.map(item => item[idKey] === id ? saved : item);
        return previous.filter(item => item[idKey] !== id);
      });
      setRevision(v => v + 1);
      setEditor(null);
      setRemoval(null);
      setNotice(`${titleCase(label)} ${{ POST: 'added', PUT: 'updated', DELETE: 'deleted' }[method]}.`);
    } catch (problem) {
      setError(problem.message);
    } finally {
      setBusy(false);
    }
  }

  const filter = projects && statuses.includes(status) ? status : null;
  const [index, setIndex] = useState(0);
  const [order, setOrder] = useState('asc');
  const [available, setAvailable] = useState(status==='open');
  const teams = demoApi.snapshot().projects;
  const matches = (records ?? []).filter(record => {
    const data = projects ? [record.projectName, record.clientName] : [record.name, record.email, record.designation];
    if (available && (projects ? record.status === 'COMPLETED' || (record.members?.length ?? 0) >= record.maxTeamSize
      : teams.some(p => p.status!=='COMPLETED' && p.members.includes(record.id)))) return false;
    return (!filter || record.status === filter)
      && data.some(value => value?.toLowerCase().includes(search.trim().toLowerCase()));
  });
  matches.sort((a,b) => a[nameKey].localeCompare(b[nameKey]) * (order === 'asc' ? 1 : -1));
  const current = Math.min(index, Math.max(0, Math.ceil(matches.length / 5) - 1));
  const visible = matches.slice(current * 5, current * 5 + 5);
  const columns = projects ? ['Project', 'Status', 'Start date', 'Budget', 'Team size'] : ['Employee', 'Designation', 'Salary'];

  return <>
    <Heading title={sections[page]} description={projects ? 'Manage project details, budgets, and team limits.' : 'Manage your employee directory and staffing details.'}>
      <button className="primary" disabled={busy || !records} onClick={() => openForm({})}>Add {label}</button>
    </Heading>
    <Feedback error={error} notice={notice}/>
    {editor && <Editor key={editor[idKey] ?? 'new'} label={label} record={editor} fields={fields[page]}
      isNew={editor[idKey] == null} busy={busy} cancel={() => setEditor(null)}
      save={data => apply(editor[idKey] == null ? 'POST' : 'PUT', editor, data)}/>}
    {removal && <section className="panel inset editor">
      <h2>Delete {removal[nameKey]}?</h2><p>Associated project assignments will also be removed.</p>
      <div className="actions spaced"><button disabled={busy} onClick={() => setRemoval(null)}>Cancel</button>
        <button className="error" disabled={busy} onClick={() => apply('DELETE', removal)}>Delete {label}</button></div>
    </section>}
    {projects && records && <div className="summary">
      <span><strong>{records.length}</strong> Total projects</span>
      <span><strong>{records.filter(item => item.status === 'ACTIVE').length}</strong> Active</span>
      <span><strong>{records.filter(item => item.status === 'PLANNED').length}</strong> Planned</span>
    </div>}
    <section className="panel" aria-label={`${sections[page]} directory`}>
      <div className="toolbar">
        {projects ? <div className="filters" aria-label="Project status">
          {[null, ...statuses].map(value => <a href={value ? `#projects?status=${value}` : '#projects'} key={value ?? 'all'}
            aria-current={filter === value ? 'true' : undefined}>{value ? titleCase(value) : 'All projects'}</a>)}
        </div> : <span className="muted">{records ? `${records.length} employees` : 'Employee directory'}</span>}
        <label><input type="checkbox" checked={available} onChange={e=>{setAvailable(e.target.checked);setIndex(0);}}/> {projects ? 'Has space' : 'Unassigned'}</label>
        <select aria-label="Sort by name" value={order} onChange={e=>setOrder(e.target.value)}><option value="asc">A–Z</option><option value="desc">Z–A</option></select>
        <input type="search" aria-label={`Search ${page}`} placeholder={`Search ${page}…`} value={search} onChange={event => { setIndex(0); setSearch(event.target.value); }}/>
      </div>
      {!records ? <div className="inset">{error
        ? <button onClick={() => { setError(''); setRevision(value => value + 1); }}>Retry</button>
        : <p role="status">Loading {page}…</p>}</div>
        : !visible.length ? <div className="inset">{search || filter || available ? `No ${page} match these filters.` : `No ${page} yet. Add a ${label} to get started.`}</div>
        : <div className="table-scroll"><table>
          <thead><tr>{[...columns, 'Actions'].map(column => <th key={column} scope="col">{column}</th>)}</tr></thead>
          <tbody>{visible.map(record => <tr key={record[idKey]}>
            {projects ? <>
              <td>{record.projectName}<small>{record.clientName || 'No client'}</small></td>
              <td><Badge value={record.status}/></td><td>{record.startDate}</td>
              <td>{number.format(record.budget)}</td><td>{record.members?.length ?? 0} / {record.maxTeamSize}
                <progress value={record.members?.length ?? 0} max={record.maxTeamSize}/></td>
            </> : <>
              <td><div className="identity"><Avatar name={record.name}/><div>{record.name}<small>{record.email}</small></div></div></td><td>{record.designation}</td><td>{number.format(record.salary)}</td>
            </>}
            <td><div className="actions">
              <a className="detail" href={`#assignments?${idKey}=${record[idKey]}`}>{projects ? 'Team' : 'Projects'}</a>
              <button disabled={busy} aria-label={`Edit ${record[nameKey]}`} onClick={() => openForm(record)}>Edit</button>
              <button disabled={busy} className="remove" aria-label={`Delete ${record[nameKey]}`} onClick={() => openForm(record, true)}>Delete</button>
            </div></td>
          </tr>)}</tbody>
        </table></div>}
      {matches.length > 5 && <div className="toolbar"><button disabled={!current} onClick={()=>setIndex(current-1)}>Previous</button>
        Page {current+1} of {Math.ceil(matches.length/5)}<button disabled={(current+1)*5>=matches.length} onClick={()=>setIndex(current+1)}>Next</button></div>}
    </section>
  </>;
}

function Editor({ label, record, fields, isNew, busy, cancel, save }) {
  function submit(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    save(Object.fromEntries(fields.map(([key, , type]) => {
      const value = values.get(key).trim();
      return [key, type === 'number' ? Number(value) : value];
    })));
  }

  return <form className="panel inset editor" onSubmit={submit} aria-labelledby="editor-title">
    <h2 id="editor-title">{isNew ? 'Add' : 'Edit'} {label}</h2>
    <fieldset disabled={busy} className="form-grid">{fields.map(([key, name, type, options], index) =>
      <label className="field" key={key}>{name}
        {type === 'select'
          ? <select name={key} defaultValue={record[key] ?? 'PLANNED'}>{statuses.map(status =>
            <option key={status} value={status}>{titleCase(status)}</option>)}</select>
          : <input name={key} type={type} defaultValue={record[key] ?? ''} autoFocus={index === 0}
            required pattern={type === 'text' && options?.required !== false ? '.*\\S.*' : undefined} {...options}/>}
      </label>)}</fieldset>
    <div className="actions"><button className="primary" disabled={busy} type="submit">{busy ? 'Saving…' : 'Save changes'}</button>
      <button type="button" disabled={busy} onClick={cancel}>Cancel</button></div>
  </form>;
}

function Allocations({ api }) {
  const [data, setData] = useState(null);
  const [employee, setEmployee] = useState('');
  const [selected, setSelected] = useState([]);
  const [hasDraft, setHasDraft] = useState(false);
  const [review, setReview] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    let current = true;
    const savedDraft = api(allocation + '/draft').catch(problem => {
      if (problem.status === 404) return null;
      throw problem;
    });
    Promise.all([api('employees'), api('projects'), savedDraft]).then(async ([employees, projects, draft]) => {
      if (!current) return;
      if (draft) {
        setEmployee(String(draft.employeeId));
        setSelected(draft.projectIds);
        setHasDraft(true);
        try {
          const savedReview = await api(allocation + '/draft/review');
          if (current) setReview(savedReview);
        } catch (problem) {
          if (current) setError(problem.message);
        }
      }
      if (current) setData({ employees, projects });
    }).catch(problem => { if (current) setError(problem.message); });
    return () => { current = false; };
  }, [api, revision]);

  function resetReview() {
    setReview(null);
    setError('');
    setNotice('');
  }

  async function run(action) {
    setBusy(true);
    resetReview();
    try {
      if (action === 'review') {
        await api(allocation + '/draft', 'POST', { employeeId: Number(employee), projectIds: selected });
        setHasDraft(true);
        setReview(await api(allocation + '/draft/review'));
        return;
      }
      if (action === 'clear') {
        await api(allocation + '/draft', 'DELETE');
        setNotice('Draft cleared.');
      } else {
        const result = await api(allocation + '/confirm', 'POST');
        setNotice(`${result.employeeName} assigned to ${result.assignedProjects.map(project => project.projectName).join(', ')}.`);
      }
      setEmployee('');
      setSelected([]);
      setRevision(v=>v+1);
      setHasDraft(false);
    } catch (problem) {
      setError(problem.message);
    } finally {
      setBusy(false);
    }
  }

  const employeeAvailable = data?.employees.some(item => String(item.id) === employee);
  const missingProjects = selected.some(id => !data?.projects.some(project => project.projectId === id));
  const valid = employeeAvailable && selected.length > 0 && !missingProjects;

  return <>
    <Heading title="Allocate employees" description="Choose an employee, review project capacity, and confirm assignments."/>
    <Feedback error={error} notice={notice}/>
    {!data ? <div className="panel inset">{error
      ? <button onClick={() => { setError(''); setRevision(value => value + 1); }}>Retry</button>
      : <p role="status">Loading allocation options…</p>}</div>
      : <div className="allocation">
        <form className="panel inset" onSubmit={event => { event.preventDefault(); if (valid && !busy) run('review'); }}>
          <h2>1. Select employee and projects</h2>
          <label className="field spaced">Employee
            <select value={employee} disabled={busy} onChange={event => { setEmployee(event.target.value); setSelected([]); resetReview(); }}>
              <option value="">Choose an employee</option>
              {employee && !employeeAvailable && <option value={employee}>Unavailable employee</option>}
              {data.employees.map(item => <option key={item.id} value={item.id}>{item.name} ({item.email})</option>)}
            </select>
          </label>
          {!data.employees.length && <p>Add an employee before creating a draft.</p>}
          <fieldset disabled={busy}>
            <legend>Projects</legend>
            {data.projects.map(project => <label className="choice" key={project.projectId}>
              <input type="checkbox" disabled={!selected.includes(project.projectId) && (project.status==='COMPLETED' || project.members.includes(Number(employee)) || project.members.length>=project.maxTeamSize)} checked={selected.includes(project.projectId)} onChange={event => {
                setSelected(event.target.checked ? [...selected, project.projectId] : selected.filter(id => id !== project.projectId));
                resetReview();
              }}/>
              <span>{project.projectName}<small>{project.status==='COMPLETED'?'Closed':project.members.includes(Number(employee))?'Already assigned':project.members.length>=project.maxTeamSize?'Fully staffed':(project.maxTeamSize-project.members.length)+' open'}</small></span><Badge value={project.status}/>
            </label>)}
            {!data.projects.length && <p>Add a project before creating a draft.</p>}
            {missingProjects && <p className="error">A saved project is unavailable. Clear this draft to start over.</p>}
          </fieldset>
          <div className="actions">
            <button className="primary" disabled={busy || !valid}>Save and review</button>
            {hasDraft && <button type="button" disabled={busy} onClick={() => run('clear')}>Clear draft</button>}
          </div>
        </form>
        <section className="panel inset" aria-labelledby="review-heading" aria-busy={busy}>
          <h2 id="review-heading">2. Review allocation</h2>
          {review ? <>
            <p>Assignments for {review.employee.name}</p>
            <ul className="review-list">{review.projects.map(project => <li className="review-item" key={project.projectId}>
              <div className="review-title"><h3>{project.projectName}</h3><Badge value={project.eligible ? 'ELIGIBLE' : 'BLOCKED'}/></div>
              <small>{project.currentTeamSize} of {project.maxTeamSize} assigned, {Math.max(0, project.remainingCapacity)} places left</small>
              {project.blockingReasons.map(reason => <small className="error" key={reason}>{reason}</small>)}
            </li>)}</ul>
            {(review.blockingReasons ?? []).map(reason => <p className="error" key={reason}>{reason}</p>)}
            <button className="primary" disabled={busy || !review.canConfirm} onClick={() => run('confirm')}>Confirm assignments</button>
          </> : <p role="status">{busy ? 'Updating the allocation…' : 'Select projects, then save your draft to check eligibility before confirming.'}</p>}
        </section>
      </div>}
  </>;
}

createRoot(document.getElementById('root')).render(<App/>);

function SignIn({ enter }) {
  const [email, setEmail] = useState('admin@example.com');
  const [password, setPassword] = useState('demo');
  const [error, setError] = useState('');
  function submit(event) {
    event.preventDefault();
    try { enter(demoApi.login(email.trim().toLowerCase(), password)); }
    catch (problem) { setError(problem.message); }
  }
  return <main className="welcome">
    <section className="cover">
      <div className="brand"><span className="mark"><i/><i/><i/><i/></span>TeamFlow</div>
      <div><h1>People and projects,<br/>in one place.</h1>
        <p>Find open spots, build teams and see who’s working where.</p></div>
      <svg viewBox="0 0 440 176" aria-hidden="true">
        <g fill="none" stroke="#78ad92" strokeWidth="2">
          <path d="M42 32 H120 C180 32 168 142 236 142 H400 M42 142 H114 C180 142 163 32 230 32 H400 M42 87 H400"/>
        </g>
        {['MC','JL','SR'].map((name,i)=><g key={name} transform={`translate(42 ${32+i*55})`}>
          <circle r="22" fill={['#d1ef9b','#ffce96','#c6d9ff'][i]}/>
          <text textAnchor="middle" y="5" fill="#173d31" fontWeight="700" fontSize="14">{name}</text>
          <rect x={220-i*10} y="-16" width={145-i*27} height="32" rx="9" fill={['#ffce96','#c6d9ff','#d1ef9b'][i]}/>
        </g>)}
      </svg>
    </section>
    <form onSubmit={submit} className="access">
      <small>LOCAL DEMO</small><h2>Sign in to TeamFlow</h2>
      <div className="roles">{['admin','maya'].map(role=><button type="button" key={role}
        aria-pressed={email===role+'@example.com'} onClick={()=>{setEmail(role+'@example.com');setPassword('demo');setError('');}}>
        {role==='admin'?'Administrator':'Employee'}</button>)}</div>
      <label className="field">Email<input required type="email" autoComplete="off" value={email} onChange={e=>setEmail(e.target.value)}/></label>
      <label className="field">Password<input required type="password" autoComplete="off" value={password} onChange={e=>setPassword(e.target.value)}/></label>
      <Feedback error={error}/><button className="primary">Sign in →</button>
      <small>Use sample credentials only. Refreshing resets all changes.</small>
    </form>
  </main>;
}

function Employee({ user, logout }) {
  const { employees, projects } = demoApi.snapshot();
  const employee = employees.find(e=>e.id===user.id);
  const mine = projects.filter(p=>p.members.includes(user.id));
  const [change,setChange] = useState(user.temporary);
  const [error,setError] = useState('');
  function submit(event) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    try { demoApi.change(user.id,data.get('current'),data.get('next')); logout(); }
    catch (problem) { setError(problem.message); }
  }
  return <><header className="topbar"><div className="shell bar"><span className="brand"><span className="mark"><i/><i/><i/><i/></span>TeamFlow</span><span className="muted">Employee workspace</span><button className="mode" onClick={logout}>Sign out</button></div></header>
  <main className="shell">
    <Heading title={change?'Change password':employee.name} description={change?'Use a fictional password. You’ll sign in again after saving.':employee.designation}>
      <Avatar name={employee.name}/></Heading>
    {change ? <form className="panel inset stack" onSubmit={submit}>
      <label className="field">Current password<input name="current" type="password" required/></label>
      <label className="field">New password<input name="next" type="password" required minLength="12" placeholder="At least 12 characters"/></label>
      <Feedback error={error}/><button className="primary">Save and sign out</button>
      {!user.temporary && <button type="button" onClick={()=>setChange(false)}>Cancel</button>}
    </form> : <div className="allocation">
      <section className="panel inset stack"><h2>My profile</h2><div><small>Email</small>{employee.email}</div>
        <div><small>Salary</small>{number.format(employee.salary)}</div><button onClick={()=>setChange(true)}>Change password</button></section>
      <section className="panel inset stack"><h2>My projects ({mine.length})</h2>
        {!mine.length && <p>No projects assigned yet.</p>}
        {mine.map(p=><div className="review-item" key={p.projectId}><div className="review-title"><strong>{p.projectName}</strong><Badge value={p.status}/></div>
          <p>{p.clientName} · Start date {p.startDate}</p></div>)}</section>
    </div>}
  </main></>;
}

function Accounts() {
  const [records, setRecords] = useState(demoApi.snapshot().employees);
  return <><Heading title="Accounts" description="Control employee sign-in access. New users change their password at first sign-in."/>
    <section className="panel inset">{!records.length && <p>Add an employee first.</p>}
    {records.map(e=><form key={e.id} className="review-item review-title" onSubmit={event=>{
      event.preventDefault();
      demoApi.toggle(e.id,new FormData(event.currentTarget).get('password'));
      setRecords(demoApi.snapshot().employees);
    }}><div className="identity"><Avatar name={e.name}/><div><strong>{e.name}</strong><small>{e.email}</small></div></div>
      <div className="actions">{e.enabled==null ? <input name="password" type="password" aria-label="Temporary demo password" required minLength="12" placeholder="Temporary password"/> :
        <Badge value={e.enabled?'ACTIVE':'BLOCKED'}/>}
      <button>{e.enabled==null?'Create login':e.enabled?'Disable':'Enable'}</button></div></form>)}</section></>;
}

function Assignments() {
  const query = new URLSearchParams(location.hash.split('?')[1]);
  const [data,setData] = useState(demoApi.snapshot);
  const [employee,setEmployee] = useState(query.get('id') || '');
  const [project,setProject] = useState(query.get('projectId') || '');
  const [search,setSearch] = useState('');
  const [status,setStatus] = useState('');
  const rows = data.projects.filter(p=>(!project || p.projectId===Number(project)) && (!status || status===p.status))
    .flatMap(p=>data.employees.filter(e=>p.members.includes(e.id) && (!employee || e.id===Number(employee)))
      .map(e=>({p,e}))).filter(({p,e})=>[p.projectName,e.name].some(s=>s.toLowerCase().includes(search.trim().toLowerCase())));
  return <><Heading title="Manage assignments" description="Inspect project teams and individual workloads."><a className="detail" href="#allocations">New allocation →</a></Heading>
    <section className="panel"><div className="toolbar">
      <input type="search" placeholder="Search assignments" aria-label="Search assignments" value={search} onChange={e=>setSearch(e.target.value)}/>
      <select aria-label="Employee" value={employee} onChange={e=>setEmployee(e.target.value)}><option value="">All employees</option>
        {data.employees.map(e=><option key={e.id} value={e.id}>{e.name}</option>)}</select>
      <select aria-label="Project" value={project} onChange={e=>setProject(e.target.value)}><option value="">All projects</option>
        {data.projects.map(p=><option key={p.projectId} value={p.projectId}>{p.projectName}</option>)}</select>
      <select aria-label="Status" value={status} onChange={e=>setStatus(e.target.value)}><option value="">All statuses</option>
        {statuses.map(s=><option key={s} value={s}>{titleCase(s)}</option>)}</select>
    </div>
    {!rows.length && <p className="inset">No matching assignments.</p>}
    {rows.map(({p,e})=><div key={p.projectId+'-'+e.id} className="assignmentRow">
      <div className="identity"><Avatar name={e.name}/><strong>{e.name}</strong></div><span>{p.projectName}</span>
      <div className="actions"><Badge value={p.status}/><button onClick={()=>{
        if(window.confirm(`Remove ${e.name} from ${p.projectName}?`)){
          demoApi.remove(p.projectId,e.id);
          setData(demoApi.snapshot());
        }
      }}>Unassign</button></div></div>)}</section></>;
}

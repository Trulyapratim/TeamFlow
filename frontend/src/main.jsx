import {Overview, AdminMenu, Avatar} from './Overview.jsx';
import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';
import { allocation, request as api, login, logout as signOut, getCurrentUser,
  createLogin, changePassword, staffing, projectsWithMembers, accounts, profile } from './apiClient.js';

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

function Load({ fetchData, children }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [revision, retry] = useState(0);
  useEffect(() => {
    let active = true;
    fetchData().then(value => { if (active) setData(value); })
      .catch(problem => { if (active) setError(problem.message); });
    return () => { active = false; };
  }, [fetchData, revision]);
  if (error) return <><Feedback error={error}/><button onClick={()=>{
    setError('');
    retry(n=>n+1);
  }}>Retry</button></>;
  return data ? children(data, setData) : <p role="status">Loading…</p>;
}

function App() {
  const [{ page, status }, setRoute] = useState(route);
  const [user, setUser] = useState(undefined);
  const [error, setError] = useState('');
  function endSession() {
    setUser(null);
    setError('');
    location.hash = '';
  }
  async function logout() {
    try { await signOut(); endSession(); }
    catch (problem) { if (problem.status !== 401) setError(problem.message); }
  }
  useEffect(() => {
    addEventListener('session-ended', endSession);
    getCurrentUser().then(setUser).catch(problem => {
      if (problem.status !== 401) setError(problem.message);
      setUser(null);
    });
    return () => removeEventListener('session-ended', endSession);
  }, []);
  useEffect(() => {
    const update = () => setRoute(route());
    addEventListener('hashchange', update);
    return () => removeEventListener('hashchange', update);
  }, []);
  useEffect(() => { document.title = `${!user?'Sign in':user.role==='ADMIN'?sections[page]:'My workspace'} | TeamFlow`; }, [page,user]);

  if (user === undefined) return <p role="status">Checking session…</p>;
  if (!user) return <SignIn initialError={error} enter={identity=>{
    setError('');
    location.hash = 'dashboard';
    setUser(identity);
  }}/>;
  if (user.role === 'EMPLOYEE' || user.passwordChangeRequired) {
    const props = {user, logout, endSession, sessionError: error};
    if (user.passwordChangeRequired) return <Employee {...props} employee={{name:user.username}}/>;
    return <Load fetchData={profile}>{data => <Employee {...props} {...data}/>}</Load>;
  }

  return <>
    <header className="topbar"><div className="shell bar">
      <a className="brand" href="#dashboard"><span className="mark" aria-hidden="true"><i/><i/><i/><i/></span>TeamFlow</a>
      <nav aria-label="Workspace">{Object.entries(sections).map(([key, label]) =>
        <a key={key} href={`#${key}`} aria-current={page === key ? 'page' : undefined}>{label}</a>
      )}</nav>
      <AdminMenu username={user.username} changePassword={changePassword} endSession={endSession} logout={logout}/>
    </div></header>
    <main className="shell">
      <Feedback error={error}/>
      {page === 'dashboard' ? <Load fetchData={staffing}>{data => <Overview data={data}/>}</Load> :
       page === 'accounts' ? <Load key={location.hash} fetchData={accounts}>{(records,setRecords) =>
         <Accounts records={records} setRecords={setRecords}/>}</Load> :
       page === 'assignments' ? <Load key={location.hash} fetchData={staffing}>{(data,setData) =>
         <Assignments data={data} setData={setData}/>}</Load> :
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

  const [teams, setTeams] = useState([]);
  useEffect(() => {
    let current = true;
    const load = projects ? api(path).then(projects => ({projects})) : staffing();
    load.then(result => {
      if (current) {
        setRecords(result[path]);
        setTeams(result.projects);
      }
    })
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

  const matches = (records ?? []).filter(record => {
    const data = projects ? [record.projectName, record.clientName] : [record.name, record.email, record.designation];
    if (available && (projects ? record.status === 'COMPLETED' || (record.assignedEmployeeCount) >= record.maxTeamSize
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
              <td>{number.format(record.budget)}</td><td>{record.assignedEmployeeCount} / {record.maxTeamSize}
                <progress value={record.assignedEmployeeCount} max={record.maxTeamSize}/></td>
            </> : <>
              <td><div className="identity"><Avatar name={record.name}/><div>{record.name}<small>{record.email}</small></div></div></td><td>{record.designation}</td><td>{number.format(record.salary)}</td>
            </>}
            <td><div className="actions">
              <a className="detail" href={`#assignments?${idKey}=${record[idKey]}`}>{projects ? 'Team' : 'Projects'}</a>
              {!projects && <a className="detail" href={`#accounts?id=${record.id}`}>Login</a>}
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
    Promise.all([api('employees'), projectsWithMembers(), savedDraft]).then(async ([employees, projects, draft]) => {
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

function SignIn({ enter, initialError }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(initialError);
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();

    setError('');
    setBusy(true);
    try {
      enter(await login(username.trim(), password));
    } catch (problem) {
      setError(problem.message);
    } finally {
      setBusy(false);
    }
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
      <h2>Sign in to TeamFlow</h2>
      <label className="field">Username or email<input required autoComplete="username" value={username} onChange={e=>setUsername(e.target.value)}/></label>
      <label className="field">Password<input required type="password" autoComplete="current-password" value={password} onChange={e=>setPassword(e.target.value)}/></label>
      <Feedback error={error}/>

      <button className="primary" disabled={busy}>
        {busy ? 'Signing in…' : 'Sign in →'}
      </button>
    </form>
  </main>;
}

function Employee({ user, logout, endSession, sessionError, employee, mine }) {
  const [change,setChange] = useState(user.passwordChangeRequired);
  const [error,setError] = useState('');
  async function submit(event) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    try { await changePassword(data.get('current'),data.get('next')); endSession(); }
    catch (problem) { setError(problem.message); }
  }
  return <><header className="topbar"><div className="shell bar"><span className="brand"><span className="mark"><i/><i/><i/><i/></span>TeamFlow</span><span className="muted">Employee workspace</span><button className="mode" onClick={logout}>Sign out</button></div></header>
  <main className="shell">
    <Feedback error={sessionError}/>
    <Heading title={change?'Change password':employee.name} description={change?'You’ll sign in again after saving.':employee.designation}>
      <Avatar name={employee.name}/></Heading>
    {change ? <form className="panel inset stack" onSubmit={submit}>
      <label className="field">Current password<input name="current" type="password" required/></label>
      <label className="field">New password<input name="next" type="password" required minLength="12" placeholder="At least 12 characters"/></label>
      <Feedback error={error}/><button className="primary">Save and sign out</button>
      {!user.passwordChangeRequired && <button type="button" onClick={()=>setChange(false)}>Cancel</button>}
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

function Accounts({records, setRecords}) {
  const [error,setError] = useState('');
  const [busy,setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const id = new URLSearchParams(location.hash.split('?')[1]).get('id');
  const rows = id ? records.filter(e => String(e.id) === id) : records;
  async function update(event, employee) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const enabled = !employee.enabled;
      let accountId = employee.accountId;
      if (accountId == null) {
        const initialPassword = new FormData(event.currentTarget).get('password');
        const result = await createLogin(employee.id, initialPassword);
        accountId = result.accountId;
        setNotice(`Login created for ${employee.email}. The employee must change the temporary password at first sign-in.`);
      } else {
        await api(`admin/accounts/${accountId}/status`, 'PATCH', {enabled});
      }
      setRecords(rows => rows.map(e => e.id === employee.id ? {...e, accountId, enabled} : e));
    } catch (problem) { setError(problem.message); }
    finally { setBusy(false); }
  }
  return <><Heading title="Accounts" description="Control employee sign-in access. New users change their password at first sign-in."/>
    {id && <a className="detail" href="#accounts">View all accounts</a>}
    <Feedback error={error} notice={notice}/>
    <section className="panel inset">{!rows.length && <p>{id ? 'Employee not found.' : 'Add an employee first.'}</p>}
    {rows.map(e=><form key={e.id} className="review-item review-title" onSubmit={event=>update(event,e)}><div className="identity"><Avatar name={e.name}/><div><strong>{e.name}</strong><small>{e.email}</small></div></div>
      <div className="actions">{e.enabled==null ? <label className="field">Temporary password
        <input name="password" autoComplete="new-password" type="password" required minLength="12" placeholder="At least 12 characters"/>
      </label> :
        <Badge value={e.enabled?'ACTIVE':'BLOCKED'}/>}
      <button disabled={busy}>{e.enabled==null?'Create login':e.enabled?'Disable':'Enable'}</button></div></form>)}</section></>;
}

function Assignments({data,setData}) {
  const query = new URLSearchParams(location.hash.split('?')[1]);
  const [error,setError] = useState('');
  const [employee,setEmployee] = useState(query.get('id') || '');
  const [project,setProject] = useState(query.get('projectId') || '');
  const [search,setSearch] = useState('');
  const [status,setStatus] = useState('');
  const rows = data.projects.filter(p=>(!project || p.projectId===Number(project)) && (!status || status===p.status))
    .flatMap(p=>data.employees.filter(e=>p.members.includes(e.id) && (!employee || e.id===Number(employee)))
      .map(e=>({p,e}))).filter(({p,e})=>[p.projectName,e.name].some(s=>s.toLowerCase().includes(search.trim().toLowerCase())));
  return <><Heading title="Manage assignments" description="Inspect project teams and individual workloads."><a className="detail" href="#allocations">New allocation →</a></Heading>
    <Feedback error={error}/>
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
      <div className="actions"><Badge value={p.status}/><button onClick={async ()=>{
        if(window.confirm(`Remove ${e.name} from ${p.projectName}?`)){
          setError('');
          try {
            await api(`projects/${p.projectId}/employees/${e.id}`, 'DELETE');
            setData(prev => ({...prev, projects: prev.projects.map(item =>
              item.projectId === p.projectId ? {...item, members:item.members.filter(id=>id!==e.id)} : item)}));
          } catch (problem) { setError(problem.message); }
        }
      }}>Unassign</button></div></div>)}</section></>;
}

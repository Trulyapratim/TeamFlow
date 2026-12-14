export const allocation = 'allocations';

function failure(status, message) {
  return Object.assign(new Error(message), { status });
}

export function createDemoApi() {
  const employees = [
    { id: 1, name: 'Maya Chen', email: 'maya@example.com', designation: 'Product Designer', salary: 85000 },
    { id: 2, name: 'Jordan Lee', email: 'jordan@example.com', designation: 'Software Engineer', salary: 94000 },
    { id: 3, name: 'Sam Rivera', email: 'sam@example.com', designation: 'Delivery Lead', salary: 98000 }
  ];
  const projects = [
    { projectId: 1, projectName: 'Customer Portal', clientName: 'Northstar', startDate: '2026-09-14', budget: 68000, maxTeamSize: 4, status: 'ACTIVE' },
    { projectId: 2, projectName: 'Operations Dashboard', clientName: 'Hearth & Co.', startDate: '2026-10-05', budget: 42000, maxTeamSize: 3, status: 'ACTIVE' },
    { projectId: 3, projectName: 'Partner Onboarding', clientName: 'Fieldwork', startDate: '2027-01-11', budget: 32000, maxTeamSize: 2, status: 'PLANNED' },
    { projectId: 4, projectName: 'Research Library', clientName: 'Northstar', startDate: '2026-07-06', budget: 24000, maxTeamSize: 2, status: 'COMPLETED' }
  ];
  const assignments = new Map([[1, new Set([2])], [2, new Set([1])], [4, new Set([1, 3])]]);
  const nextId = { employees: 4, projects: 5 };
  let draft = null;

  function getReview() {
    if (!draft) throw failure(404, 'No allocation draft exists.');
    const employee = employees.find(item => item.id === draft.employeeId);
    if (!employee) throw failure(404, 'The draft employee is unavailable.');
    const reviewed = draft.projectIds.map(projectId => {
      const project = projects.find(item => item.projectId === projectId);
      if (!project) throw failure(404, 'A draft project is unavailable.');
      const members = assignments.get(projectId);
      const currentTeamSize = members?.size ?? 0;
      const remainingCapacity = project.maxTeamSize - currentTeamSize;
      const blockingReasons = [];
      if (project.status === 'COMPLETED') blockingReasons.push('Project is completed.');
      if (members?.has(employee.id)) blockingReasons.push('Employee is already assigned.');
      if (remainingCapacity <= 0) blockingReasons.push('Project has reached team capacity.');
      return { ...project, currentTeamSize, remainingCapacity, eligible: !blockingReasons.length, blockingReasons };
    });
    return { employee, projects: reviewed, canConfirm: reviewed.every(project => project.eligible) };
  }

  const accounts = new Map(employees.map(e => [e.id, { enabled: true, password: 'demo' }]));
  accounts.set('admin', {enabled:true,password:'demo'});
  function members(id) { return [...(assignments.get(id) ?? [])]; }
  function snapshot() {
    return structuredClone({
      employees: employees.map(e => ({ ...e, enabled: accounts.get(e.id)?.enabled })),
      projects: projects.map(p => ({ ...p, members: members(p.projectId) }))
    });
  }

  return {
    snapshot,
    login(email, password) {
      if (email === 'admin@example.com' && password === accounts.get('admin').password) return { admin: true };
      const employee = employees.find(e => e.email.toLowerCase() === email);
      const account = accounts.get(employee?.id);
      if (account?.enabled && password === account.password)
        return { id: employee.id, temporary: account.temporary };
      throw Error('Check your demo credentials or account status.');
    },
    change(id, current, password) {
      const account = accounts.get(id);
      if (account.password !== current || current === password) throw Error('Check the current password and choose a different one.');
      accounts.set(id, { enabled: true, password });
    },
    toggle(id, password) {
      const account = accounts.get(id);
      if (account) account.enabled = !account.enabled;
      else accounts.set(id, { enabled: true, password, temporary: true });
    },
    remove(project, employee) { assignments.get(project)?.delete(employee); },
    logout() { draft = null; },
    request
  };

  async function request(path, method = 'GET', data) {
    if (path === allocation + '/draft') {
      if (method === 'DELETE') { draft = null; return; }
      if (method === 'POST') draft = structuredClone(data);
      if (!draft) throw failure(404, 'No allocation draft exists.');
      return structuredClone(draft);
    }
    if (path === allocation + '/draft/review') return getReview();
    if (path === allocation + '/confirm') {
      const review = getReview();
      if (!review.canConfirm) throw failure(409, 'Resolve the allocation blockers before confirming.');
      for (const { projectId } of review.projects) {
        if (!assignments.has(projectId)) assignments.set(projectId, new Set());
        assignments.get(projectId).add(draft.employeeId);
      }
      draft = null;
      return { employeeName: review.employee.name, assignedProjects: review.projects };
    }

    const [resource, rawId] = path.split('/');
    const isEmployee = resource === 'employees';
    const records = isEmployee ? employees : projects;
    const idKey = isEmployee ? 'id' : 'projectId';
    const id = Number(rawId);
    if (method === 'GET') return snapshot()[resource];
    if (!isEmployee && data && data.maxTeamSize < members(id).length) throw Error('The team limit is below the current membership.');
    if (isEmployee && data?.email.toLowerCase() === 'admin@example.com') throw Error('This email belongs to the demo administrator.');
    if (isEmployee && data && employees.some(item => item.id !== id && item.email.toLowerCase() === data.email.toLowerCase())) {
      throw failure(409, 'An employee with this email already exists.');
    }
    if (method === 'POST') {
      const record = { ...data, [idKey]: nextId[resource]++ };
      records.push(record);
      return record;
    }
    const index = records.findIndex(item => item[idKey] === id);
    if (index < 0) throw failure(404, 'Record is unavailable.');
    if (method === 'PUT') {
      records[index] = { ...data, [idKey]: id };
      return records[index];
    }
    records.splice(index, 1);
    if (isEmployee) {
      accounts.delete(id);
      for (const members of assignments.values()) members.delete(id);
    } else {
      assignments.delete(id);
    }
  };
}
